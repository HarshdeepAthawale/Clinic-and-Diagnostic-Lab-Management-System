$ErrorActionPreference = 'Stop'
$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
& (Join-Path $ProjectRoot 'build.ps1')
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
$OutputDirectory = Join-Path $ProjectRoot 'out'
$Tests = Get-ChildItem (Join-Path $ProjectRoot 'test') -Recurse -Filter '*.java' | Select-Object -ExpandProperty FullName

javac --add-modules jdk.httpserver -encoding UTF-8 -cp $OutputDirectory -d $OutputDirectory $Tests
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
java --add-modules jdk.httpserver -cp $OutputDirectory com.cdlms.AppTest
