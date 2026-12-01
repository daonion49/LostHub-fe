# 실행 가능한 jar 를 만든다.
#   .\jar.ps1              : src 를 컴파일해 LostHub.jar 생성
#   .\jar.ps1 -Run         : 만든 뒤 바로 실행(기본 서버에 접속)
#   .\jar.ps1 -Run -Mock   : 만든 뒤 서버 없이 목업 모드로 실행
param(
    [switch]$Run,
    [switch]$Mock,
    [string]$Server = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$out = Join-Path $root "out"
$jar = Join-Path $root "LostHub.jar"
$sources = Join-Path $root "sources.txt"

if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Path $out | Out-Null

$files = Get-ChildItem -Path (Join-Path $root "src") -Filter *.java -Recurse |
    ForEach-Object { $_.FullName }

# BOM 이 붙으면 javac 가 파일 이름의 일부로 읽으므로 BOM 없이 쓴다.
[System.IO.File]::WriteAllLines($sources, $files)

javac -encoding UTF-8 -d $out "@$sources"
Remove-Item $sources

if (Test-Path $jar) { Remove-Item -Force $jar }

# 어느 빌드인지 창 제목에 뜨도록 만든 시각을 jar 에 찍어 둔다.
$stamp = Get-Date -Format "yyyy-MM-dd HH:mm"
$manifest = Join-Path $root "manifest.txt"
[System.IO.File]::WriteAllLines($manifest, @("Build-Time: $stamp", ""))

jar --create --file $jar --manifest=$manifest --main-class losthub.App -C $out .
Remove-Item $manifest
Write-Host "jar 생성 완료: $jar"
Write-Host "실행: java -jar LostHub.jar"

if ($Run) {
    $opts = @()
    if ($Mock) { $opts += "-Dlosthub.mock=true" }
    if ($Server -ne "") { $opts += "-Dlosthub.server=$Server" }
    java @opts -jar $jar
}
