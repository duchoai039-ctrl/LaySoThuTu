@echo off
rem Dong goi chuong trinh thanh LaySoThuTu.jar (chi ma trong src, khong kem ma kiem thu).
setlocal EnableDelayedExpansion
chcp 65001 >nul
cd /d "%~dp0"

if exist build-jar rmdir /s /q build-jar
(for /r src %%f in (*.java) do @(set "p=%%f" & echo "!p:\=/!")) > sources-jar.txt
javac --release 21 -encoding UTF-8 -d build-jar @sources-jar.txt
if errorlevel 1 (
    del sources-jar.txt
    echo Biên dịch LỖI
    exit /b 1
)
del sources-jar.txt
jar --create --file LaySoThuTu.jar --main-class vn.dau.xephang.mang.MayChu -C build-jar .
if errorlevel 1 exit /b 1
rmdir /s /q build-jar

echo Đã tạo LaySoThuTu.jar
echo   Máy chủ:   java -jar LaySoThuTu.jar 5000
echo   Máy khách: java -cp LaySoThuTu.jar vn.dau.xephang.mang.MayKhach localhost 5000
