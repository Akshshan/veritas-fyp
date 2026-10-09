@echo off
setlocal enabledelayedexpansion

echo ==============================================================================
echo                      Starting Veritas Platform Services
echo ==============================================================================

set "ROOT_DIR=%~dp0"
cd /d "%ROOT_DIR%"

:: Ensure data directory exists
if not exist "%ROOT_DIR%data" (
    mkdir "%ROOT_DIR%data"
)

echo [1/3] Launching Veritas Spring Boot Backend (Port 8080)...
start "Veritas Backend" cmd /k "cd /d "%ROOT_DIR%backend" && mvnw.cmd spring-boot:run"

echo [2/3] Launching Veritas Frontend (Port 5173)...
start "Veritas Frontend" cmd /k "cd /d "%ROOT_DIR%frontend" && npm run dev"

:: Optional AI Service check
if exist "%ROOT_DIR%ai-service\main.py" (
    echo [3/3] Launching Veritas AI Service (Port 8000)...
    start "Veritas AI Service" cmd /k "cd /d "%ROOT_DIR%ai-service" && python -m uvicorn main:app --host 127.0.0.1 --port 8000"
) else (
    echo [3/3] AI service directory is scheduled for Stage 5.
)

echo.
echo ==============================================================================
echo All active services initiated.
echo - Frontend Interface: http://localhost:5173
echo - Backend API & H2 Console: http://localhost:8080/h2-console
echo - Administrator Login: admin@gmail.com / Admin@Veritas2026
echo ==============================================================================
