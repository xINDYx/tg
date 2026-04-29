@echo off
setlocal
cd /d "%~dp0"

echo Stopping messenger server...
docker compose down
endlocal
