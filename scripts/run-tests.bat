@echo off
rem Runs all automated tests (Cucumber BDD, black-box, white-box, supporting) on an in-memory H2 database.
setlocal
cd /d "%~dp0.."
call mvnw.cmd clean test %*
set RESULT=%ERRORLEVEL%
if %RESULT%==0 (
    echo.
    echo All tests passed. Reports: target\surefire-reports, target\cucumber-reports\cucumber.html
) else (
    echo.
    echo [FAILED] Some tests failed - see target\surefire-reports
)
exit /b %RESULT%
