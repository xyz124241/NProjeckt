@echo off
call mvn -B clean package
if errorlevel 1 exit /b 1
if not exist dist mkdir dist
for /r %%f in (target\*.jar) do (
  echo %%~nxf | findstr /b /c:"original-" >nul || copy /y "%%f" dist\ >nul
)
echo.
echo Fertig. Jars in dist\
dir dist
