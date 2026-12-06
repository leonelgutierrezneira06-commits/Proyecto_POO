@echo off
setlocal
cd /d "%~dp0"
set "JAVACMD=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVACMD=%JAVA_HOME%\bin\java.exe"
set "APP=launcher\target\launcher-1.0.0-app.jar"
if not exist "%APP%" call "%~dp0mvnw.cmd" -q clean package -DskipTests
if not exist "%APP%" (
  echo No se pudo compilar. Configura JAVA_HOME con un JDK 21.
  pause
  exit /b 1
)
"%JAVACMD%" -jar "%APP%" %*
if errorlevel 1 pause
