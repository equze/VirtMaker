@echo off
setlocal
set GRADLE_VERSION=8.13
set BOOTSTRAP_ROOT=%USERPROFILE%\.gradle\virtmaker-bootstrap
set GRADLE_HOME=%BOOTSTRAP_ROOT%\gradle-%GRADLE_VERSION%
set ZIP_PATH=%BOOTSTRAP_ROOT%\gradle-%GRADLE_VERSION%-bin.zip

if not exist "%GRADLE_HOME%\bin\gradle.bat" (
    echo [VirtMaker] Downloading Gradle %GRADLE_VERSION%...
    if not exist "%BOOTSTRAP_ROOT%" mkdir "%BOOTSTRAP_ROOT%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%ZIP_PATH%'"
    if errorlevel 1 (
        echo [ERROR] Could not download Gradle. Check your internet connection.
        exit /b 1
    )
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -LiteralPath '%ZIP_PATH%' -DestinationPath '%BOOTSTRAP_ROOT%' -Force"
    if errorlevel 1 (
        echo [ERROR] Could not extract Gradle.
        exit /b 1
    )
)

call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
