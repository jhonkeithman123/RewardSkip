@echo off
REM RewardSkip one-click assembler (Windows)
REM Usage:
REM   build.bat                           build release + debug APKs into outputs\
REM   build.bat --variant debug            build only the debug APK
REM   build.bat --install                  build both and install release on the device
REM   build.bat --install --variant debug  build and install the debug APK
REM   build.bat --serial X                 target a specific device
REM   build.bat --sdk C:\path\to\Sdk      use a custom Android SDK
cd /d "%~dp0"

where python >nul 2>nul
if errorlevel 1 (
  echo Python was not found on PATH. Install Python 3 and try again.
  exit /b 1
)

echo === RewardSkip assembler ===
python scripts\assemble.py %*
exit /b %ERRORLEVEL%
