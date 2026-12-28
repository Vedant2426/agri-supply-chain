@echo off
REM =====================================================================
REM  Agriculture Supply Chain Management System
REM  Builds (if needed) and starts the application.
REM =====================================================================
setlocal

cd /d "%~dp0"

if not exist "target\agri-supply-chain.jar" (
    echo Building the project...
    call mvn -B package
    if errorlevel 1 (
        echo.
        echo Build failed. Make sure JDK 17+ and Maven are on your PATH.
        pause
        exit /b 1
    )
)

echo.
echo Starting the Agriculture Supply Chain Management System...
echo Open http://localhost:8080 in your browser. Press Ctrl+C to stop.
echo.

java -jar target\agri-supply-chain.jar %*

pause
