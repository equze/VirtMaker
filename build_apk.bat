@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat :app:assembleDebug
if errorlevel 1 exit /b %ERRORLEVEL%
echo.
echo APK created:
echo %CD%\app\build\outputs\apk\debug\app-debug.apk
explorer "%CD%\app\build\outputs\apk\debug"
