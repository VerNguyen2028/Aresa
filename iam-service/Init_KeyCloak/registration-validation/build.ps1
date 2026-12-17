param(
    [Parameter(Mandatory)] [string]$KeycloakHome,
    [Parameter(Mandatory)] [string]$OutputJar
)
$ErrorActionPreference = 'Stop'
$keycloakLib = Join-Path (Resolve-Path -LiteralPath $KeycloakHome).Path 'lib/lib/main'
$source = Join-Path $PSScriptRoot 'src/main/java/com/aresa/keycloak/GmailRegistrationAction.java'
$resources = Join-Path $PSScriptRoot 'src/main/resources'
$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/javac.exe' } else { 'javac' }
$jar = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/jar.exe' } else { 'jar' }
$tempRoot = [IO.Path]::GetFullPath([IO.Path]::GetTempPath())
$classes = Join-Path $tempRoot ('aresa-kc-classes-' + [guid]::NewGuid().ToString('N'))
New-Item -Path $classes -ItemType Directory | Out-Null
try {
    & $javac --release 21 -encoding UTF-8 -cp "$keycloakLib/*" -d $classes $source
    if ($LASTEXITCODE -ne 0) { throw 'Could not compile the Aresa registration provider.' }
    & $jar --create --file $OutputJar -C $classes . -C $resources .
    if ($LASTEXITCODE -ne 0) { throw 'Could not package the Aresa registration provider.' }
} finally {
    $resolved = (Resolve-Path -LiteralPath $classes).Path
    if ([IO.Path]::GetDirectoryName($resolved) -eq $tempRoot.TrimEnd([IO.Path]::DirectorySeparatorChar) -and
        [IO.Path]::GetFileName($resolved) -match '^aresa-kc-classes-[a-f0-9]{32}$') {
        Remove-Item -LiteralPath $resolved -Recurse -Force
    }
}
