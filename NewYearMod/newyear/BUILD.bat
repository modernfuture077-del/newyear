@echo off
cd /d "%~dp0"
if not exist READY mkdir READY
for %%v in (1.21.4 1.21.11) do (
  echo === Building %%v ===
  call gradlew.bat clean build -Pmc=%%v --no-daemon
  if errorlevel 1 goto fail
  copy /y "build\libs\newyear-1.0.0+%%v.jar" READY\
)
echo.
echo DONE! Your mods are in the READY folder.
pause
exit /b 0
:fail
echo.
echo ERROR. Take a screenshot of this window and send it to Claude.
pause
