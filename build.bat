@echo off
REM Builds Fives.jar - a double-clickable jar that runs on any machine with Java 11+.
setlocal

cd /d "%~dp0"
if exist build rmdir /s /q build
mkdir build\classes

echo Compiling...
javac -encoding UTF-8 -d build\classes *.java
if errorlevel 1 goto :error

echo Packaging...
jar --create --file build\Fives.jar --main-class game -C build\classes .
if errorlevel 1 goto :error

echo.
echo Built build\Fives.jar
echo Run it with:  java -jar build\Fives.jar
goto :eof

:error
echo.
echo Build failed. Check that the JDK's bin folder is on your PATH.
exit /b 1
