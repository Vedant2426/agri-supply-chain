@echo off
REM =====================================================================
REM  Rebuilds the jar and starts the application.
REM =====================================================================
setlocal
cd /d "%~dp0"

call mvn -B -q package
if errorlevel 1 (
    echo Build failed.
    pause
    exit /b 1
)

java -jar target\agri-supply-chain.jar %*
pause
