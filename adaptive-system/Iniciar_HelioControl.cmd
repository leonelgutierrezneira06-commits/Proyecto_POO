@echo off
setlocal
cd /d "%~dp0"
set "JAVACMD=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVACMD=%JAVA_HOME%\bin\java.exe"
"%JAVACMD%" -jar "ejecutable\HelioControl.jar" --abrir
if errorlevel 1 pause
