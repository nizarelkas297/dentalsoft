@echo off
cd /d "%~dp0"
java -jar DentalSoft.jar application.properties
if errorlevel 1 pause
