@echo off
setlocal
cd /d "%~dp0"
call gradlew.bat runClient
if errorlevel 1 (
  echo Client launch failed. Check the Gradle output above.
  pause
  exit /b 1
)
