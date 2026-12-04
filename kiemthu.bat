@echo off
rem Kiem thu toan bo du an D41 bang mot lenh: bien dich lai, chay JUnit 5 lan (de da luong), tong ket DAT/HONG.
setlocal EnableDelayedExpansion
chcp 65001 >nul
cd /d "%~dp0"

set "JAR=lib\junit-platform-console-standalone-1.11.4.jar"
set "LOG=docs\ket-qua-kiem-thu.txt"
set SO_LAN=5
set HONG=0

echo Kiểm thử Đ41 lúc %date% %time%> "%LOG%"
java -version >> "%LOG%" 2>&1

echo [1] Biên dịch lại src\ và test\ với --release 21
echo.>> "%LOG%"
echo ===== Biên dịch =====>> "%LOG%"
if exist bin rmdir /s /q bin
rem Đường dẫn dùng dấu / và đặt trong ngoặc kép để thư mục có dấu cách vẫn chạy được
(for /r src %%f in (*.java) do @(set "p=%%f" & echo "!p:\=/!")) > sources.txt
(for /r test %%f in (*.java) do @(set "p=%%f" & echo "!p:\=/!")) >> sources.txt
javac --release 21 -encoding UTF-8 -d bin -cp "%JAR%" @sources.txt >> "%LOG%" 2>&1
if errorlevel 1 (
    echo     Biên dịch LỖI, xem %LOG%
    echo Biên dịch LỖI>> "%LOG%"
    set HONG=1
    goto tongket
)
echo     Biên dịch xong
echo Biên dịch xong>> "%LOG%"

echo [2] Chạy toàn bộ test %SO_LAN% lần (đề có đa luồng)
for /l %%i in (1,1,%SO_LAN%) do (
    echo.>> "%LOG%"
    echo ===== Lần %%i =====>> "%LOG%"
    java -jar "%JAR%" execute -cp bin --scan-class-path --disable-banner --details=tree >> "%LOG%" 2>&1
    if errorlevel 1 (
        echo     Lần %%i: HỎNG
        echo Lần %%i: HỎNG>> "%LOG%"
        set HONG=1
    ) else (
        echo     Lần %%i: đạt
        echo Lần %%i: đạt>> "%LOG%"
    )
)

:tongket
if exist sources.txt del sources.txt
if %HONG%==0 (set "KQ=ĐẠT") else (set "KQ=HỎNG")
echo.>> "%LOG%"
echo KẾT QUẢ: !KQ!>> "%LOG%"
echo.
echo KẾT QUẢ: !KQ!   (chi tiết trong %LOG%)
exit /b %HONG%
