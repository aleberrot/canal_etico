param(
    [string]$EnvironmentFile = 'C:\Webetiko\config\backend.env',
    [string]$Jar = 'C:\Webetiko\backend\canal-etico.jar',
    [string]$Java = 'java.exe'
)
$ErrorActionPreference = 'Stop'
foreach ($line in [IO.File]::ReadAllLines($EnvironmentFile)) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith('#')) { continue }
    $pair = $line.Split('=', 2)
    if ($pair.Length -ne 2 -or $pair[0] -notmatch '^[A-Z][A-Z0-9_]*$') { throw 'Invalid environment entry' }
    [Environment]::SetEnvironmentVariable($pair[0], $pair[1], 'Process')
}
if ($env:SPRING_PROFILES_ACTIVE -ne 'prod') { throw 'The prod profile is required' }
$env:SERVER_ADDRESS = '127.0.0.1'
Set-Location -LiteralPath (Split-Path -Parent $Jar)
& $Java '-XX:MaxRAMPercentage=50.0' '-jar' $Jar
exit $LASTEXITCODE
