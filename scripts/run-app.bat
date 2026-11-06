@echo off
rem Starts the Football Pitch Management System on http://localhost:8080
rem Database credentials and the JWT secret come from environment variables or config\application-local.yml.
setlocal
cd /d "%~dp0.."
if not exist "config\application-local.yml" if "%DB_PASSWORD%"=="" (
    echo [WARN] Neither config\application-local.yml nor DB_PASSWORD is set - see docs\SETUP_AND_DEPLOYMENT.md
)
echo Customer portal: http://localhost:8080/
echo Admin portal:    http://localhost:8080/admin/
call mvnw.cmd spring-boot:run %*
endlocal
