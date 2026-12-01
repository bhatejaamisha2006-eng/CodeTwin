@echo off
rem Builds and opens CodeTwin on Windows (needs JDK 21 or newer on the PATH).
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt && xcopy /e /i /q src\codetwin\web\static out\codetwin\web\static >nul && java -cp out codetwin.Main %*
del sources.txt
