param([string]$PostgresService)

$ErrorActionPreference = "Stop"

$Root = $PSScriptRoot
$LogDir = Join-Path $Root ".logs"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

$Java21 = "D:\Java\jdk-21\bin\java.exe"
if (-not (Test-Path $Java21)) { $Java21 = "java" }

$PythonExe = Join-Path $Root "job-search-service\.venv\Scripts\python.exe"
if (-not (Test-Path $PythonExe)) { $PythonExe = "python" }

$KeycloakBat = "D:\Tools\Aresa-Keycloak\keycloak-26.8.2\bin\kc.bat"
$MvnwFallback = Join-Path $Root "org-service\mvnw.cmd"
if (Test-Path "D:\Java\jdk-21\bin\java.exe") { $env:JAVA_HOME = "D:\Java\jdk-21" }

function Test-PortListening([int]$Port) {
    $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
    return $listeners.Port -contains $Port
}

function Start-BgProcess {
    param(
        [string]$Name,
        [int]$Port,
        [string]$WorkDir,
        [string]$FilePath,
        [string[]]$ArgumentList
    )
    if (Test-PortListening $Port) {
        Write-Host "[SKIP] $Name da chay san o cong $Port" -ForegroundColor Yellow
        return
    }
    $outLog = Join-Path $LogDir "$Name.out.log"
    $errLog = Join-Path $LogDir "$Name.err.log"
    Start-Process -FilePath $FilePath -ArgumentList $ArgumentList -WorkingDirectory $WorkDir `
        -WindowStyle Hidden -RedirectStandardOutput $outLog -RedirectStandardError $errLog | Out-Null
    Write-Host "[START] $Name (cong $Port)" -ForegroundColor Green
}

function Start-LocalPostgres {
    if ($pg.PGHOST -in @("localhost", "127.0.0.1", "::1") -and -not (Test-PortListening $pg.PGPORT)) {
        if (-not $PostgresService) {
            $installed = @(Get-Service -Name "postgresql*" -ErrorAction SilentlyContinue)
            if ($installed.Count -ne 1) {
                throw "Khong tu xac dinh duoc Windows service cua PostgreSQL. Dung -PostgresService <ten-service> hoac khoi dong PostgreSQL da cau hinh."
            }
            $PostgresService = $installed[0].Name
        }
        try {
            Start-Service -Name $PostgresService
        } catch {
            throw "Khong khoi dong duoc Windows service $PostgresService. Kiem tra quyen Start-Service hoac chay PowerShell voi quyen quan tri. $($_.Exception.Message)"
        }
    }

    $psqlCommand = Get-Command psql.exe -ErrorAction SilentlyContinue
    $psql = if ($psqlCommand) { $psqlCommand.Source } else { "$env:ProgramFiles\PostgreSQL\18\bin\psql.exe" }
    if (-not (Test-Path -LiteralPath $psql -PathType Leaf)) {
        throw "Khong tim thay psql.exe. Them thu muc bin cua PostgreSQL vao PATH."
    }

    $oldPassword, $oldTimeout = $env:PGPASSWORD, $env:PGCONNECT_TIMEOUT
    try {
        $env:PGPASSWORD = $pg.PGPASSWORD
        $env:PGCONNECT_TIMEOUT = "3"
        $deadline = (Get-Date).AddSeconds(30)
        do {
            $acceptsSql = & {
                # Windows PowerShell can turn native stderr into a terminating error.
                $ErrorActionPreference = "Continue"
                $result = & $psql -X -w -t -A -h $pg.PGHOST -p $pg.PGPORT -U $pg.PGUSER -d postgres -c "SELECT 1" 2>$null
                $LASTEXITCODE -eq 0 -and "$result".Trim() -eq "1"
            }
            if ($acceptsSql) {
                Write-Host "[READY] PostgreSQL ($($pg.PGHOST):$($pg.PGPORT))" -ForegroundColor Green
                return
            }
            Start-Sleep -Seconds 2
        } while ((Get-Date) -lt $deadline)
        throw "PostgreSQL khong chap nhan ket noi. Kiem tra Windows service va cau hinh trong $settingsPath."
    } finally {
        $env:PGPASSWORD, $env:PGCONNECT_TIMEOUT = $oldPassword, $oldTimeout
    }
}

Write-Host "=== KHOI DONG TOAN BO ARESA (LOCAL) ===" -ForegroundColor Cyan
$settingsPath = Join-Path $Root ".env.postgres.local"
if (-not (Test-Path -LiteralPath $settingsPath -PathType Leaf)) {
    throw "Thieu cau hinh PostgreSQL: $settingsPath"
}
$pg = @{ PGHOST = "127.0.0.1"; PGPORT = "5432" }
Get-Content -LiteralPath $settingsPath | ForEach-Object {
    if ($_ -match '^(PGHOST|PGPORT|PGUSER|PGPASSWORD)=(.*)$') { $pg[$matches[1]] = $matches[2].Trim() }
}
if (-not $pg.PGUSER) {
    throw "Thieu PGUSER trong $settingsPath."
}
Start-LocalPostgres

# 1. Keycloak (8180)
if (Test-Path $KeycloakBat) {
    Start-BgProcess -Name "keycloak" -Port 8180 -WorkDir (Split-Path $KeycloakBat) `
        -FilePath "cmd.exe" -ArgumentList @("/c", "`"$KeycloakBat`" start-dev --http-host 127.0.0.1 --http-port 8180 --hostname http://127.0.0.1:8180 --hostname-admin http://127.0.0.1:8180 --proxy-headers xforwarded --proxy-trusted-addresses 127.0.0.1")
} else {
    Write-Host "[WARN] Khong tim thay Keycloak tai $KeycloakBat" -ForegroundColor Red
}

# 2. Gateway and IAM
$Nginx = "D:\nginx\nginx-1.31.10"
$WebUrl = "http://127.0.0.1:3000"
if (Test-Path "$Nginx\nginx.exe") {
    if (-not (Test-PortListening 3080)) {
        Push-Location -LiteralPath $Nginx
        try {
            & .\nginx.exe -t
            if ($LASTEXITCODE -ne 0) { throw "Invalid gateway configuration" }
            Start-Process -FilePath "$Nginx\nginx.exe" -WorkingDirectory $Nginx -WindowStyle Hidden
        } finally { Pop-Location }
    }
    $WebUrl = "http://127.0.0.1:3080"
    $env:IAM_OIDC_CALLBACK_URI = "$WebUrl/api/v1/auth/google/callback"
    $env:IAM_REDIRECT_URIS = $env:IAM_OIDC_CALLBACK_URI
    $env:IAM_TRUSTED_ORIGINS = $WebUrl
    $env:IAM_FRONTEND_URL = "$WebUrl/"
    $env:IAM_FRONTEND_ERROR_URL = "$WebUrl/login"
    $env:MSG_WEBSOCKET_URL = "/messaging"
}
Start-BgProcess -Name "iam-service" -Port 8087 -WorkDir (Join-Path $Root "iam-service") `
    -FilePath $Java21 -ArgumentList @("-XX:UseAVX=2", "-Xms128m", "-Xmx384m", "-Dserver.address=127.0.0.1", "-jar", "build/libs/IAM_Service-0.0.1-SNAPSHOT.jar")

# 3. Cac Spring Boot services (.jar)
$jarServices = @(
    @{ Name = "pro-service"; Port = 8081; Dir = "pro-service"; Jar = "target/pro-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "org-service"; Port = 8082; Dir = "org-service"; Jar = "target/org-service-0.1.0.jar" },
    @{ Name = "rec-service"; Port = 8083; Dir = "rec-service"; Jar = "target/rec-service-0.1.0.jar" },
    @{ Name = "fe-service";  Port = 8084; Dir = "fe-service";  Jar = "target/fe-service-0.1.0.jar" },
    @{ Name = "msg-service"; Port = 8085; Dir = "msg-service"; Jar = "target/msg-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "not-service"; Port = 8088; Dir = "not-service"; Jar = "target/not-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "gov-service"; Port = 8089; Dir = "gov-service"; Jar = "target/gov-service-0.0.1-SNAPSHOT.jar" }
)

$oldUser, $oldPassword = $env:POSTGRES_USERNAME, $env:POSTGRES_PASSWORD
try {
foreach ($svc in $jarServices) {
    if ($svc.Name -eq 'gov-service') {
        $env:POSTGRES_USERNAME = $pg.PGUSER
        $env:POSTGRES_PASSWORD = $pg.PGPASSWORD
        $env:GOV_DATABASE_URL = "jdbc:postgresql://$($pg.PGHOST):$($pg.PGPORT)/aresa_gov"
    }
    $dir = Join-Path $Root $svc.Dir
    Start-BgProcess -Name $svc.Name -Port $svc.Port -WorkDir $dir -FilePath $Java21 `
        -ArgumentList @("-XX:UseAVX=2", "-Xmx384m", "-Dserver.address=127.0.0.1", "-Dserver.port=$($svc.Port)", "-jar", $svc.Jar)
}

# 4. MED & NET Service (8086, 8092) - chay qua mvnw voi gioi han RAM
$mavenArgs = @("-Dmaven.repo.local=$env:USERPROFILE/.m2/repository", "-Dmaven.test.skip=true", "-Dspring-boot.run.jvmArguments=-Xmx384m")
Start-BgProcess -Name "med-service" -Port 8086 -WorkDir (Join-Path $Root "med-service") -FilePath $MvnwFallback `
    -ArgumentList ($mavenArgs + @("-Dspring-boot.run.main-class=com.aresa.med.MedServiceApplication", "-Dspring-boot.run.arguments=--server.address=127.0.0.1", "spring-boot:run"))
Start-BgProcess -Name "net-service" -Port 8092 -WorkDir (Join-Path $Root "net-service") -FilePath $MvnwFallback `
    -ArgumentList ($mavenArgs + @("spring-boot:run"))
} finally {
    $env:POSTGRES_USERNAME = $oldUser
    $env:POSTGRES_PASSWORD = $oldPassword
}

# 5. Job Search Service (8080) - cap nhat chi muc truoc khi chay
if (-not (Test-PortListening 8080)) {
    $env:CATALOG_SOURCE = "rec-api"
    $env:REC_API_URL = "http://127.0.0.1:8083"
    $env:ORG_API_URL = "http://127.0.0.1:8082"
    $env:SEARCH_INDEX_PATH = Join-Path $LogDir "rec-search-index"
    $env:EMBEDDING_ENABLED = "false"
    $deadline = (Get-Date).AddMinutes(2)
    do {
        try {
            $jobs = Invoke-RestMethod "$env:REC_API_URL/api/v1/jobs?size=1" -TimeoutSec 4
            if ($jobs.items.Count) {
                Invoke-RestMethod "$env:ORG_API_URL/api/v1/companies/$($jobs.items[0].companyId)" -TimeoutSec 4 | Out-Null
            }
            break
        } catch {
            if ((Get-Date) -ge $deadline) { throw "REC or ORG is not ready. Check $LogDir" }
            Start-Sleep -Seconds 2
        }
    } while ($true)
    $searchDir = Join-Path $Root "job-search-service"
    $indexer = Start-Process -FilePath $PythonExe -ArgumentList @("-m","app.indexer") -WorkingDirectory $searchDir `
        -WindowStyle Hidden -PassThru -Wait -RedirectStandardOutput "$LogDir\index.out.log" -RedirectStandardError "$LogDir\index.err.log"
    if ($indexer.ExitCode -ne 0) { throw "Cannot index jobs. Check $LogDir\index.err.log" }
    Start-BgProcess -Name "job-search-service" -Port 8080 -WorkDir $searchDir -FilePath $PythonExe -ArgumentList @("-m","app")
}

# 6. Frontend Next.js (3000)
Start-BgProcess -Name "frontend" -Port 3000 -WorkDir (Join-Path $Root "frontend") `
    -FilePath "cmd.exe" -ArgumentList @("/c", "npm run dev")

$checks = @{
    8080 = "/api/v1/health/ready"
    8082 = "/api/v1/health/ready"
    8083 = "/api/v1/health/ready"
    8084 = "/api/v1/health/ready"
    8085 = "/api/v1/health/ready"
    8087 = "/api/v1/auth/csrf"
    8088 = "/api/v1/health/ready"
    8089 = "/v3/api-docs"
    8180 = "/realms/aresa-iam/.well-known/openid-configuration"
    3000 = "/login"
}
$webPort = ([uri]$WebUrl).Port
$checks[$webPort] = "/login"
$pending = @(@(8081, 8086, 8092) + @($checks.Keys) | Sort-Object -Unique)
$deadline = (Get-Date).AddMinutes(3)
while ($pending.Count -gt 0 -and (Get-Date) -lt $deadline) {
    $pending = @($pending | Where-Object {
        $port = $_
        if (-not (Test-PortListening $port)) {
            $true
        } elseif ($checks.ContainsKey($port)) {
            try {
                Invoke-WebRequest -UseBasicParsing -Uri "http://127.0.0.1:$port$($checks[$port])" -TimeoutSec 4 | Out-Null
                $false
            } catch {
                $true
            }
        }
    })
    if ($pending.Count -gt 0) { Start-Sleep -Seconds 2 }
}
if ($pending.Count -gt 0) {
    throw "Aresa chua san sang o cac cong $($pending -join ', '). Xem log tai $LogDir."
}

Write-Host ""
Write-Host "Aresa san sang. Da kiem tra PostgreSQL, 11 service nghiep vu, Keycloak va giao dien." -ForegroundColor Cyan
Write-Host "Log tung service luu tai: $LogDir"
Write-Host "Truy cap web tai: $WebUrl"
if (Test-Path -LiteralPath (Join-Path $Root "stop-all.ps1")) {
    Write-Host "De tat cac tien trinh ung dung, chay: .\stop-all.ps1"
}
