@echo off
REM Wraps Fives.jar into something you can hand to someone with no Java installed.
REM
REM   package.bat app-image   -> dist\Fives\Fives.exe   (no WiX needed, recommended)
REM   package.bat             -> dist\Fives-1.0.exe     (an installer, needs WiX)
REM
REM app-image gives a self-contained folder with a double-clickable Fives.exe
REM inside it. Zip the folder to share it. The exe needs the folder around it.
REM
REM The installer form needs the WiX Toolset v3.14 on your PATH
REM (https://github.com/wixtoolset/wix3/releases). jpackage only gained WiX v4/v5
REM support in JDK 24 and it is still buggy, so v3.14 is the safe choice.
REM
REM Either way, needs JDK 14 or newer to build. Players need nothing installed -
REM a trimmed Java runtime is bundled inside.
setlocal

cd /d "%~dp0"

set TYPE=exe
if not "%~1"=="" set TYPE=%~1

REM Shortcut options are only meaningful for the installer forms.
set EXTRA=--win-shortcut --win-menu
if /i "%TYPE%"=="app-image" set EXTRA=

where jpackage >nul 2>nul
if errorlevel 1 (
  echo jpackage not found. It ships with JDK 14+; check that your JDK's bin folder is on PATH.
  echo Try: java -version
  exit /b 1
)

if not exist build\Fives.jar (
  echo build\Fives.jar missing - run build.bat first.
  exit /b 1
)

REM jpackage copies everything in --input, so stage the jar on its own.
if exist build\stage rmdir /s /q build\stage
if exist dist rmdir /s /q dist
mkdir build\stage
mkdir dist
copy /y build\Fives.jar build\stage\ >nul

echo Building %TYPE%...
jpackage ^
  --name Fives ^
  --app-version 1.0 ^
  --description "Fives - a single-player card game" ^
  --input build\stage ^
  --main-jar Fives.jar ^
  --main-class game ^
  --type %TYPE% ^
  %EXTRA% ^
  --dest dist
if errorlevel 1 goto :error

echo.
echo Done.
if /i "%TYPE%"=="app-image" (
  echo Play it by double-clicking dist\Fives\Fives.exe
) else (
  dir /b dist
)
goto :eof

:error
echo.
echo Build failed. If the error mentions WiX, run this instead:
echo     package.bat app-image
exit /b 1
