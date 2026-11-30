# LostHub 프론트엔드 빌드 스크립트 (PowerShell)
#   .\build.ps1          : src 를 out 으로 컴파일
#   .\build.ps1 -Run     : 컴파일 후 실행 (목업 모드)
#   .\build.ps1 -Run -Server https://example.up.railway.app : 실제 서버에 접속해 실행
param(
    [switch]$Run,
    [string]$Server = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $root "out"
$sources = Join-Path $root "sources.txt"

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Path $out | Out-Null

Get-ChildItem -Path (Join-Path $root "src") -Filter *.java -Recurse |
    ForEach-Object { $_.FullName } |
    Out-File -FilePath $sources -Encoding utf8

javac -encoding UTF-8 -d $out "@$sources"
Remove-Item $sources
Write-Host "컴파일 완료: $out"

if ($Run) {
    if ($Server -ne "") {
        java "-Dlosthub.server=$Server" -cp $out losthub.App
    } else {
        java -cp $out losthub.App
    }
}
