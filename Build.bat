@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat build help --task runClient
if errorlevel 1 (
  echo Build failed. Check the Gradle output above.
  pause
  exit /b 1
)
echo Build finished. See build\libs
pause
