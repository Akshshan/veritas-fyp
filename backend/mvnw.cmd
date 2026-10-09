@echo off
setlocal
set "DIR=%~dp0"
if exist "%DIR%..\tools\apache-maven-3.9.9\bin\mvn.cmd" (
    call "%DIR%..\tools\apache-maven-3.9.9\bin\mvn.cmd" %*
    exit /b %ERRORLEVEL%
)
where mvn >nul 2>nul
if %ERRORLEVEL% equ 0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)
echo [ERROR] Maven not found.
exit /b 1
