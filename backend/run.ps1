$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
& (Join-Path $ProjectRoot 'build.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$Port = if ($args.Count -gt 0) { $args[0] } else { '8080' }
java --add-modules jdk.httpserver -cp (Join-Path $ProjectRoot 'out') com.cdlms.Main $Port
