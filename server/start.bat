@echo off
setlocal
cd /d "%~dp0"

echo ============================================
echo   Messenger Server - starting via Docker
echo ============================================
echo.

where docker >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Docker is not installed or not in PATH.
    echo Install Docker Desktop: https://www.docker.com/products/docker-desktop
    pause
    exit /b 1
)

docker compose up --build -d
if errorlevel 1 (
    echo.
    echo [ERROR] docker compose failed.
    pause
    exit /b 1
)

echo.
echo Server is running.
echo   - TCP listener:  localhost:5050
echo   - PostgreSQL:    localhost:5432  (user/db: messenger / pass: messenger)
echo.
echo Logs:    docker compose logs -f server
echo Stop:    stop.bat
echo.
endlocal
