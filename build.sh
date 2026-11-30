#!/bin/sh
# 컴파일: out/ 폴더에 .class 파일이 생겨요 (JDK 17 이상)
set -e
mkdir -p out
javac --release 17 -encoding UTF-8 -d out $(find src -name '*.java')
echo "컴파일 완료"
