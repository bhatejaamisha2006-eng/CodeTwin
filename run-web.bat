@echo off
rem Builds CodeTwin and starts the website at http://localhost:8080 (needs JDK 17 or newer).
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\*.java > sources.txt
javac --release 17 -d out @sources.txt && xcopy /e /i /q src\codetwin\web\static out\codetwin\web\static >nul && java -cp out codetwin.web.WebServer %*
del sources.txt
