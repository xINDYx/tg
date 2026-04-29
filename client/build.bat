@echo off
setlocal
cd /d "%~dp0"

echo ============================================
echo   Building Messenger Client - clean package
echo ============================================

where mvn >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Maven is not on PATH.
    echo Install Apache Maven 3.9+ and JDK 17+ from:
    echo   https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

call mvn -B -e clean package -DskipTests
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed.
    echo If the client is currently running, close it first.
    echo Maven cannot overwrite a locked jar.
    pause
    exit /b 1
)

echo.
echo Built: target\messenger-client.jar
echo Run with start.bat
endlocal
