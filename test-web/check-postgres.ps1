param([string]$ProjectRoot = (Split-Path $PSScriptRoot), [string]$ResultDirectory = $PSScriptRoot)
$ErrorActionPreference = 'Stop'
$psql = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
$checks = [System.Collections.Generic.List[object]]::new()
$companyId = [guid]::NewGuid().ToString()
$accountId = [guid]::NewGuid().ToString()
$userId = [guid]::NewGuid().ToString()
$jobId = [guid]::NewGuid().ToString()
$draftId = [guid]::NewGuid().ToString()
$tag = "integration-smoke-$companyId"

function Settings([string]$Path) {
    $values = @{}
    foreach ($line in Get-Content -LiteralPath $Path) {
        if ($line -match '^([A-Z_]+)=(.*)$') { $values[$Matches[1]] = $Matches[2].Trim() }
    }
    return $values
}
$org = Settings (Join-Path $ProjectRoot 'org-service\.env')
$rec = Settings (Join-Path $ProjectRoot 'rec-service\.env')
function Sql($Config, [string]$Query) {
    $oldPassword = $env:PGPASSWORD
    try {
        $env:PGPASSWORD = $Config.DB_PASSWORD
        $output = $Query | & $psql -X -w -q -t -A -v ON_ERROR_STOP=1 -h $Config.DB_HOST -p $Config.DB_PORT -U $Config.DB_USERNAME -d $Config.DB_NAME
        if ($LASTEXITCODE -ne 0) { throw "SQL check failed in $($Config.DB_NAME)" }
        return $output
    } finally { $env:PGPASSWORD = $oldPassword }
}
function Check([string]$Name, [bool]$Passed) {
    $checks.Add([pscustomobject]@{ check = $Name; passed = $Passed })
    if (-not $Passed) { throw "Check failed: $Name" }
}
function GetJson([string]$Url) {
    $response = Invoke-WebRequest -Uri $Url -SkipHttpErrorCheck -UseBasicParsing -TimeoutSec 15
    if ($response.StatusCode -ne 200) { throw "Unexpected HTTP $($response.StatusCode) from $Url" }
    return $response.Content | ConvertFrom-Json
}

try {
    Sql $org @"
BEGIN;
INSERT INTO company_page (account_id, company_id, slug, name, follow_enabled, messaging_enabled, status, verified_at, created_by_user_id, version, created_at, updated_at)
VALUES ('$accountId', '$companyId', '$tag', '$tag', true, true, 'VERIFIED', now(), '$userId', 0, now(), now());
COMMIT;
"@ | Out-Null
    Sql $rec @"
BEGIN;
INSERT INTO job (job_id, company_id, created_by_user_id, title, skills, status, reapply_policy, published_at, created_at, updated_at)
VALUES ('$jobId', '$companyId', '$userId', '$tag', ARRAY['PostgreSQL', 'Java'], 'PUBLISHED', 'NEVER', now(), now(), now()),
       ('$draftId', '$companyId', '$userId', '$tag-draft', '{}', 'DRAFT', 'NEVER', NULL, now(), now());
COMMIT;
"@ | Out-Null
    Check 'ORG health UP' ((GetJson 'http://127.0.0.1:8082/api/v1/health').status -eq 'UP')
    Check 'REC health UP' ((GetJson 'http://127.0.0.1:8083/api/v1/health').status -eq 'UP')
    $directCompany = GetJson "http://127.0.0.1:8082/api/v1/companies/$companyId"
    Check 'ORG reads company written to PostgreSQL' ($directCompany.companyId -eq $companyId -and $directCompany.name -eq $tag)
    $webCompany = GetJson "http://127.0.0.1:3000/api/services/org/companies/$companyId"
    Check 'Web proxy reads same ORG company' ($webCompany.companyId -eq $companyId -and $webCompany.verified -eq $true)
    $companyList = GetJson 'http://127.0.0.1:3000/api/services/org/companies?size=50'
    Check 'Web company listing contains PostgreSQL fixture' ($companyList.items.companyId -contains $companyId)
    $directJob = GetJson "http://127.0.0.1:8083/api/v1/jobs/$jobId"
    Check 'REC reads job written to PostgreSQL' ($directJob.jobId -eq $jobId -and $directJob.title -eq $tag)
    $webJob = GetJson "http://127.0.0.1:3000/api/services/rec/jobs/$jobId"
    Check 'Web proxy preserves REC company reference and skills' ($webJob.companyId -eq $companyId -and $webJob.skills -contains 'PostgreSQL')
    $jobList = GetJson 'http://127.0.0.1:3000/api/services/rec/jobs?size=50'
    Check 'Web job listing contains published fixture' ($jobList.items.jobId -contains $jobId)
    Check 'Web job listing excludes draft fixture' ($jobList.items.jobId -notcontains $draftId)
    $hidden = Invoke-WebRequest -Uri "http://127.0.0.1:3000/api/services/rec/jobs/$draftId" -SkipHttpErrorCheck -UseBasicParsing -TimeoutSec 15
    Check 'Draft detail is not public' ($hidden.StatusCode -eq 404)
    $managed = Invoke-WebRequest -Uri 'http://127.0.0.1:3000/api/services/org/companies/managed/list' -SkipHttpErrorCheck -UseBasicParsing -TimeoutSec 15
    Check 'Protected ORG endpoint requires authentication' ($managed.StatusCode -eq 401)
    $applications = Invoke-WebRequest -Uri 'http://127.0.0.1:3000/api/services/rec/applications/mine' -SkipHttpErrorCheck -UseBasicParsing -TimeoutSec 15
    Check 'Protected REC endpoint requires authentication' ($applications.StatusCode -eq 401)
} finally {
    # Remove only records created by this invocation; never truncate shared tables.
    Sql $rec "DELETE FROM job WHERE job_id IN ('$jobId', '$draftId') AND created_by_user_id = '$userId' AND title IN ('$tag', '$tag-draft');" | Out-Null
    Sql $org "DELETE FROM company_page WHERE account_id = '$accountId' AND company_id = '$companyId' AND slug = '$tag';" | Out-Null
    Check 'REC fixture cleanup' ((Sql $rec "SELECT count(*) FROM job WHERE job_id IN ('$jobId', '$draftId');").Trim() -eq '0')
    Check 'ORG fixture cleanup' ((Sql $org "SELECT count(*) FROM company_page WHERE company_id = '$companyId';").Trim() -eq '0')
    $checks | ConvertTo-Json -Depth 3 | Set-Content -LiteralPath (Join-Path $ResultDirectory 'database-results.json') -Encoding utf8
    $checks | Format-Table -AutoSize
}
