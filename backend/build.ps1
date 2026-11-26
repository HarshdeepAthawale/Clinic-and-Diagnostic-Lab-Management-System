$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$OutputDirectory = Join-Path $ProjectRoot 'out'

if (Test-Path -LiteralPath $OutputDirectory) {
    Remove-Item -LiteralPath $OutputDirectory -Recurse -Force
}
New-Item -ItemType Directory -Path $OutputDirectory | Out-Null
$Sources = Get-ChildItem (Join-Path $ProjectRoot 'src') -Recurse -Filter '*.java' | Select-Object -ExpandProperty FullName

javac --add-modules jdk.httpserver -encoding UTF-8 -d $OutputDirectory $Sources
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
Write-Host 'Build successful.'
