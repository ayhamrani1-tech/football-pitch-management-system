@echo off
rem Builds docs\submission\Football_Pitch_Management_System_Testing_Report.(pdf|docx|md) and the generated docs
rem from the results of the last test run. Run scripts\generate-coverage.bat first for fresh results.
setlocal
cd /d "%~dp0.."
where python >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Python 3 is required - install it from https://www.python.org/downloads/
    exit /b 1
)
python -c "import reportlab, docx" >nul 2>nul
if errorlevel 1 (
    echo Installing report dependencies ^(reportlab, python-docx^) for the current user...
    python -m pip install --user --disable-pip-version-check -q -r tools\report\requirements.txt
    if errorlevel 1 exit /b 1
)
python tools\report\generate_report.py %*
exit /b %ERRORLEVEL%
