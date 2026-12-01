# 이미 컴파일된 결과를 실행한다.
#   .\run.ps1
#   .\run.ps1 -Server https://example.up.railway.app
param(
    [string]$Server = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $root "out"

if (-not (Test-Path $out)) {
    Write-Host "먼저 .\build.ps1 로 컴파일해 주세요."
    exit 1
}

if ($Server -ne "") {
    java "-Dlosthub.server=$Server" -cp $out losthub.App
} else {
    java -cp $out losthub.App
}
