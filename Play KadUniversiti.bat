@echo off
title KadUniversiti
cd /d "%~dp0"

REM Compile the backend if classes are missing or source is newer
if not exist "out\Main.class" goto compile
for %%f in (server\*.java) do (
  if "%%~tf" GTR "%out%\Main.class.stamp" goto compile
)
goto run

:compile
echo Compiling KadUniversiti backend...
javac -encoding UTF-8 -d out server\*.java
if errorlevel 1 (
  echo.
  echo Compilation failed. Is Java 17+ installed? Run "javac -version" to check.
  pause
  exit /b 1
)
echo Compiled. > "%out%\Main.class.stamp"

:run
echo Starting KadUniversiti server...
start "" http://localhost:8080
java -cp out Main
echo.
echo Server stopped.
pause
