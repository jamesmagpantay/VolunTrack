@echo off
REM ===========================================================================
REM  Event Volunteer Management System  -  double-click this file to run.
REM  It hands off to setup.ps1, which checks Java/MySQL, downloads the JDBC
REM  driver, sets up the database on first run, compiles, and launches the app.
REM ===========================================================================
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup.ps1"
echo.
pause
