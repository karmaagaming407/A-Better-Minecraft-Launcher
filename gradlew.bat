@echo off
setlocal
set "GRADLE_VERSION=9.6.0"
set "GRADLE_BASE=%USERPROFILE%\.gradle\abml"
set "GRADLE_HOME=%GRADLE_BASE%\gradle-%GRADLE_VERSION%"
if not exist "%GRADLE_HOME%\bin\gradle.bat" (
    if not exist "%GRADLE_BASE%" mkdir "%GRADLE_BASE%"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $zip=Join-Path $env:USERPROFILE '.gradle\abml\gradle-9.6.0-bin.zip'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-9.6.0-bin.zip' -OutFile $zip; Expand-Archive -LiteralPath $zip -DestinationPath (Join-Path $env:USERPROFILE '.gradle\abml') -Force"
    if errorlevel 1 exit /b 1
)
call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
