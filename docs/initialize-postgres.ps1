param(
    [string]$SettingsFile = (Join-Path $PSScriptRoot '..\.env.postgres.local'),
    [string]$PsqlPath = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
)
$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
function Read-Settings([string]$File) {
    $values = @{}
    if (Test-Path -LiteralPath $File) {
        foreach ($line in Get-Content -LiteralPath $File) {
            if ($line -match '^\s*([A-Z_]+)=(.*)$') { $values[$Matches[1]] = $Matches[2].Trim() }
        }
    }
    return $values
}
function Sql-Literal([string]$Value) { return "'" + $Value.Replace("'", "''") + "'" }
function New-ServicePassword {
    $bytes = New-Object byte[] 24
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    return [BitConverter]::ToString($bytes).Replace('-', '')
}
$settings = Read-Settings $SettingsFile
foreach ($required in @('PGHOST', 'PGPORT', 'PGUSER', 'PGPASSWORD')) {
    if (-not $settings[$required]) { throw "Fill $required in $SettingsFile first." }
}
if (-not (Test-Path -LiteralPath $PsqlPath)) { throw "psql not found: $PsqlPath" }
function Invoke-Database([string]$UserName, [string]$Password, [string]$Database, [string]$Query, [string]$SqlFile = '') {
    $oldPassword = $env:PGPASSWORD
    $oldTimeout = $env:PGCONNECT_TIMEOUT
    try {
        $env:PGPASSWORD = $Password
        $env:PGCONNECT_TIMEOUT = '5'
        $arguments = @('-X', '-w', '-q', '-t', '-A', '-v', 'ON_ERROR_STOP=1', '-h', $settings.PGHOST, '-p', $settings.PGPORT, '-U', $UserName, '-d', $Database)
        if ($SqlFile) { & $PsqlPath @arguments '--single-transaction' '-f' $SqlFile }
        else { $Query | & $PsqlPath @arguments }
        if ($LASTEXITCODE -ne 0) { throw "PostgreSQL operation failed for database $Database. No existing data was deleted." }
    } finally {
        $env:PGPASSWORD = $oldPassword
        $env:PGCONNECT_TIMEOUT = $oldTimeout
    }
}
# Existing databases are never dropped, recreated or silently altered.
Invoke-Database $settings.PGUSER $settings.PGPASSWORD 'postgres' 'SELECT 1;' | Out-Null
foreach ($service in @('org', 'rec')) {
    $database = "aresa_$service"
    $serviceDirectory = Join-Path $projectRoot "$service-service"
    $envFile = Join-Path $serviceDirectory '.env'
    $serviceSettings = Read-Settings $envFile
    foreach ($field in @('DB_NAME', 'DB_USERNAME')) {
        if ($serviceSettings[$field] -and $serviceSettings[$field] -ne $database) {
            throw "$envFile has a different $field. Existing configuration is preserved; align it with $database before bootstrapping."
        }
    }
    $roleExists = (Invoke-Database $settings.PGUSER $settings.PGPASSWORD 'postgres' "SELECT count(*) FROM pg_roles WHERE rolname = '$database';").Trim() -eq '1'
    if ($roleExists -and (-not $serviceSettings.DB_PASSWORD -or $serviceSettings.DB_PASSWORD -eq 'replace_with_your_database_password')) {
        throw "Role $database already exists. Fill its existing DB_PASSWORD in $envFile; this script will not reset an existing role password."
    }
    $password = $serviceSettings.DB_PASSWORD
    if (-not $password -or $password -eq 'replace_with_your_database_password') { $password = New-ServicePassword }
    if (-not (Test-Path -LiteralPath $envFile)) {
        $content = Get-Content -LiteralPath (Join-Path $serviceDirectory '.env.example') -Raw
        $content = $content.Replace('DB_PASSWORD=replace_with_your_database_password', "DB_PASSWORD=$password")
        $content = $content.Replace('DB_HOST=localhost', "DB_HOST=$($settings.PGHOST)").Replace('DB_PORT=5432', "DB_PORT=$($settings.PGPORT)")
        [System.IO.File]::WriteAllText($envFile, $content, (New-Object System.Text.UTF8Encoding $false))
    } elseif (-not $serviceSettings.DB_PASSWORD -or $serviceSettings.DB_PASSWORD -eq 'replace_with_your_database_password') {
        $content = Get-Content -LiteralPath $envFile -Raw
        if ($content -match '(?m)^DB_PASSWORD=.*$') {
            $content = [regex]::Replace($content, '(?m)^DB_PASSWORD=.*$', "DB_PASSWORD=$password")
        } else { $content += "`nDB_PASSWORD=$password`n" }
        [System.IO.File]::WriteAllText($envFile, $content, (New-Object System.Text.UTF8Encoding $false))
    }
    if (-not $roleExists) {
        $roleSql = 'CREATE ROLE ' + $database + ' LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION PASSWORD ' + (Sql-Literal $password) + ';'
        Invoke-Database $settings.PGUSER $settings.PGPASSWORD 'postgres' $roleSql | Out-Null
    }
    $owner = Invoke-Database $settings.PGUSER $settings.PGPASSWORD 'postgres' "SELECT pg_get_userbyid(datdba) FROM pg_database WHERE datname = '$database';"
    if (-not $owner) {
        Invoke-Database $settings.PGUSER $settings.PGPASSWORD 'postgres' "CREATE DATABASE $database OWNER $database TEMPLATE template0 ENCODING 'UTF8';" | Out-Null
    } elseif ($owner.Trim() -ne $database) {
        throw "Existing database $database belongs to another owner; no ownership or data was changed."
    }
    $tables = @(Invoke-Database $database $password $database "SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;") | Where-Object { $_ }
    $expected = if ($service -eq 'org') { @('company_page', 'page_verification_request') } else { @('applicants', 'job', 'job_application') }
    if ($tables.Count -eq 0) {
        Invoke-Database $database $password $database '' (Join-Path $serviceDirectory 'docs\postgresql-schema.sql') | Out-Null
    } elseif (@(Compare-Object ($tables | Sort-Object) ($expected | Sort-Object)).Count -ne 0) {
        throw "Database $database has an unexpected schema. Existing tables are preserved; inspect them before migrating."
    }
    $actual = @(Invoke-Database $database $password $database "SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;") | Where-Object { $_ }
    if (@(Compare-Object ($actual | Sort-Object) ($expected | Sort-Object)).Count -ne 0) { throw "Schema verification failed for $database" }
    Write-Host "$database ready: $($actual -join ', '). Credentials saved in $service-service/.env (not printed)."
}
