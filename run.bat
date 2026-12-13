@echo off
cd /d "%~dp0"
if not defined PYTHON set PYTHON=python
if not exist out mkdir out
javac --add-modules jdk.httpserver -d out src\main\java\app\Main.java
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -cp out app.Main %*
