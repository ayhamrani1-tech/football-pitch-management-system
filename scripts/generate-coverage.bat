@echo off
rem Runs every test with JaCoCo and enforces the coverage thresholds (line >= 80%, branch >= 75%).
setlocal
cd /d "%~dp0.."
call mvnw.cmd clean verify %*
set RESULT=%ERRORLEVEL%
if %RESULT%==0 (
    echo.
    echo Build passed. Coverage report: %CD%\target\site\jacoco\index.html
) else (
    echo.
    echo [FAILED] Tests failed or coverage is below the threshold - see the output above.
)
exit /b %RESULT%
