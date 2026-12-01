param([Parameter(Mandatory=$true)][string]$Origin)
$ErrorActionPreference = 'Stop'
$uri = [Uri]$Origin
if ($uri.Scheme -ne 'https' -or $uri.AbsolutePath -ne '/' -or $uri.Query -or $uri.UserInfo) { throw 'Use the public HTTPS origin' }
$base = $Origin.TrimEnd('/')
foreach ($path in @('/canal/mathiesen','/api/empresas/mathiesen','/api/empresas/mathiesen/sucursales')) {
    $response = Invoke-WebRequest -Uri ($base + $path) -TimeoutSec 120 -UseBasicParsing
    if ($response.StatusCode -ne 200) { throw 'Public check failed' }
    Write-Output ($path + ' OK')
}
# Read-only checks. Never creates reports or sends mail.
