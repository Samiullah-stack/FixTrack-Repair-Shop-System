@echo off
title FixTrack Repair Shop System
cd /d "%~dp0"
echo Starting FixTrack Repair Shop System...
call mvn clean javafx:run
if errorlevel 1 (
    echo.
    echo [ERROR] FixTrack Repair Shop System failed to start. Check that JDK 21+ and Maven are installed.
    pause
)
