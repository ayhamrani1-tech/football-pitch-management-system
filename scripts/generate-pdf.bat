@echo off
rem Builds docs\submission\Football_Pitch_Management_System_Final_Report.pdf and .md only.
rem Run scripts\generate-coverage.bat first. Use --check to verify without writing files.
setlocal
cd /d "%~dp0.."
where python >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Python 3 is required - install it from https://www.python.org/downloads/
    exit /b 1
)
python -c "import reportlab; assert 4 <= int(reportlab.Version.split('.')[0]) < 6" >nul 2>nul
if errorlevel 1 (
    echo Installing the report dependency ^(ReportLab^) for the current user...
    python -m pip install --user --disable-pip-version-check -q -r tools\report\requirements.txt
    if errorlevel 1 exit /b 1
)
python tools\report\generate_report.py %*
exit /b %ERRORLEVEL%
