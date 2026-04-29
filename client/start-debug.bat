@echo off
setlocal
cd /d "%~dp0"

set JAR=target\messenger-client.jar

where mvn >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Maven is not on PATH.
    pause
    exit /b 1
)
where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java is not on PATH.
    pause
    exit /b 1
)

echo Building incremental...
call mvn -B -q package -DskipTests
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed. Close all client windows and re-run.
    pause
    exit /b 1
)

echo.
echo ============================================
echo   Running with console - stderr visible here
echo   Close the client window to return.
echo ============================================
echo.

java -jar "%JAR%"

echo.
echo Client exited.
pause
endlocal
