# Compiles and runs the Chain of Responsibility POC with the JDK only.
#
#   .\run.ps1          demo only
#   .\run.ps1 -Test    demo followed by the self-tests
#
# Requires JDK 17 or newer on PATH.

param([switch]$Test)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot
$classes = Join-Path $root "out"

if (Test-Path $classes) { Remove-Item -Recurse -Force $classes }
New-Item -ItemType Directory -Path $classes | Out-Null

$sources = Get-ChildItem -Path (Join-Path $root "src") -Recurse -Filter *.java |
    ForEach-Object { $_.FullName }

Write-Host "Compiling $($sources.Count) source files with $((Get-Command javac).Source)"
& javac -encoding UTF-8 -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }

Write-Host ""
& java -cp $classes com.ne2301.designpattern.chain.App
if ($LASTEXITCODE -ne 0) { throw "demo failed with exit code $LASTEXITCODE" }

if ($Test) {
    Write-Host ""
    & java -cp $classes com.ne2301.designpattern.chain.SelfTest
    if ($LASTEXITCODE -ne 0) { throw "self-tests failed with exit code $LASTEXITCODE" }
}
