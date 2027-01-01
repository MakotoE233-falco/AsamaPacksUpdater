@echo off
setlocal
cd /d "%~dp0"
if not exist "AsamaPacks-1.1.0.jar" goto missing
where javaw.exe >nul 2>&1
if errorlevel 1 goto java
start "" javaw.exe -jar "%~dp0AsamaPacks-1.1.0.jar"
exit /b
:missing
echo Place this file next to AsamaPacks-1.1.0.jar in the instance mods folder.
pause
exit /b 1
:java
echo Java 17 or later is required. Open AsamaPacks-1.1.0.jar with Java.
pause
exit /b 1
