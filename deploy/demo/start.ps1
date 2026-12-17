$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$docker = Get-Command docker -ErrorAction SilentlyContinue
if (-not $docker) { throw 'Docker CLI was not found. Start or install Docker Desktop.' }
& $docker.Source info --format '{{.ServerVersion}}'
if ($LASTEXITCODE -ne 0) { throw 'Docker Engine is not responding. Open Docker Desktop and wait for it to start.' }

$runtime = Join-Path $PSScriptRoot '.runtime'
New-Item -Path $runtime -ItemType Directory -Force | Out-Null
$stateFile = Join-Path $runtime 'secrets.json'
$encoding = New-Object Text.UTF8Encoding($false)
function New-DemoSecret([int]$length = 24) {
    $bytes = New-Object byte[] $length
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    [Convert]::ToBase64String($bytes)
}
if (-not (Test-Path -LiteralPath $stateFile)) {
    $secrets = [ordered]@{
        DEMO_POSTGRES_PASSWORD = New-DemoSecret
        DEMO_IAM_DB_PASSWORD = New-DemoSecret
        DEMO_ORG_DB_PASSWORD = New-DemoSecret
        DEMO_REC_DB_PASSWORD = New-DemoSecret
        DEMO_MSG_DB_PASSWORD = New-DemoSecret
        DEMO_GOV_DB_PASSWORD = New-DemoSecret
        DEMO_KEYCLOAK_DB_PASSWORD = New-DemoSecret
        DEMO_KEYCLOAK_SECRET = New-DemoSecret 32
        DEMO_JWT_KEY = New-DemoSecret 48
        admin_password = New-DemoSecret 18
        candidate_password = New-DemoSecret 18
    }
    [IO.File]::WriteAllText($stateFile, ($secrets | ConvertTo-Json), $encoding)
}
$secrets = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
if (-not $secrets.DEMO_MSG_DB_PASSWORD) {
    $secrets | Add-Member -NotePropertyName DEMO_MSG_DB_PASSWORD -NotePropertyValue (New-DemoSecret) -Force
    [IO.File]::WriteAllText($stateFile, ($secrets | ConvertTo-Json), $encoding)
}
if (-not $secrets.DEMO_GOV_DB_PASSWORD) {
    $secrets | Add-Member -NotePropertyName DEMO_GOV_DB_PASSWORD -NotePropertyValue (New-DemoSecret)
    [IO.File]::WriteAllText($stateFile, ($secrets | ConvertTo-Json), $encoding)
}
$envFile = Join-Path $runtime 'compose.env'
$lines = $secrets.PSObject.Properties | Where-Object Name -like 'DEMO_*' | ForEach-Object { "$($_.Name)=$($_.Value)" }
[IO.File]::WriteAllLines($envFile, [string[]]$lines, $encoding)

$realm = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'realm-template.json') -Raw | ConvertFrom-Json
$smtpHost = $env:ARESA_SMTP_HOST
if ($smtpHost) {
    if (-not $env:ARESA_SMTP_FROM) { throw 'ARESA_SMTP_FROM is required when email delivery is configured.' }
    if ([bool]$env:ARESA_SMTP_USER -ne [bool]$env:ARESA_SMTP_PASSWORD) {
        throw 'Set both ARESA_SMTP_USER and ARESA_SMTP_PASSWORD for authenticated SMTP.'
    }
    $smtp = @{
        host = $smtpHost
        port = if ($env:ARESA_SMTP_PORT) { $env:ARESA_SMTP_PORT } else { '587' }
        from = $env:ARESA_SMTP_FROM
        fromDisplayName = 'Aresa'
        starttls = 'true'
    }
    if ($env:ARESA_SMTP_USER) {
        $smtp.auth = 'true'
        $smtp.user = $env:ARESA_SMTP_USER
        $smtp.password = $env:ARESA_SMTP_PASSWORD
    }
    $realm | Add-Member -NotePropertyName smtpServer -NotePropertyValue $smtp
    $realm | Add-Member -NotePropertyName resetPasswordAllowed -NotePropertyValue $true
    if ($env:ARESA_REQUIRE_VERIFIED_EMAIL -eq 'true') {
        $realm | Add-Member -NotePropertyName verifyEmail -NotePropertyValue $true
    }
}
$realm.clients[0] | Add-Member -NotePropertyName secret -NotePropertyValue $secrets.DEMO_KEYCLOAK_SECRET
$realm.users[0] | Add-Member -NotePropertyName credentials -NotePropertyValue @(@{type='password'; value=$secrets.admin_password; temporary=$false})
$realm.users[1] | Add-Member -NotePropertyName credentials -NotePropertyValue @(@{type='password'; value=$secrets.candidate_password; temporary=$false})
[IO.File]::WriteAllText((Join-Path $runtime 'realm.json'), ($realm | ConvertTo-Json -Depth 15), $encoding)
$accounts = Join-Path $runtime 'accounts.txt'
[IO.File]::WriteAllLines($accounts, [string[]]@("demo-admin = $($secrets.admin_password)", "demo-candidate = $($secrets.candidate_password)"), $encoding)

Push-Location $repo
try {
    & $docker.Source compose --env-file $envFile up -d --wait postgres
    if ($LASTEXITCODE -ne 0) { throw 'PostgreSQL was not ready for MSG setup.' }
    & $docker.Source compose --env-file $envFile exec -T postgres bash /docker-entrypoint-initdb.d/20-aresa-msg.sh
    if ($LASTEXITCODE -ne 0) { throw 'The MSG database could not be initialized.' }
    & $docker.Source compose --env-file $envFile exec -T -e "DEMO_GOV_DB_PASSWORD=$($secrets.DEMO_GOV_DB_PASSWORD)" postgres bash /docker-entrypoint-initdb.d/30-aresa-admin.sh
    if ($LASTEXITCODE -ne 0) { throw 'The GOV or ORG database could not be initialized.' }
    & $docker.Source compose --env-file $envFile up -d --build --wait --wait-timeout 300
    if ($LASTEXITCODE -ne 0) { throw 'The Compose demo did not finish starting. Check docker compose ps and logs.' }
    & $docker.Source compose --env-file $envFile ps
    $headers = @{'Host'='aresa.localhost:3080'}
    $gatewayHealth = Invoke-RestMethod -Uri 'http://127.0.0.1:3080/gateway-health' -Headers $headers -TimeoutSec 20
    if ("$gatewayHealth".Trim() -ne 'UP') { throw 'API Gateway did not report healthy.' }
    Write-Host 'Web: http://aresa.localhost:3080'
    Write-Host "Demo accounts: $accounts"
} finally { Pop-Location }
