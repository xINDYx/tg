@echo off
setlocal
cd /d "%~dp0"

set JAR=target\messenger-client.jar

where mvn >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Maven is not on PATH.
    echo Install Apache Maven 3.9+ and JDK 17+ from:
    echo   https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

where javaw >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java is not on PATH. Install JDK 17+ from https://adoptium.net
    pause
    exit /b 1
)

echo Building incremental...
call mvn -B -q package -DskipTests
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed.
    echo If a client window is already running it locks the jar.
    echo Close every window first, then re-run start.bat.
    pause
    exit /b 1
)

start "" javaw -jar "%JAR%"
endlocal
