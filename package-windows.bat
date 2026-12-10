@echo off
rem Builds a self-contained Windows application that carries its own Java
rem runtime - the result starts on any Windows 10/11 PC without Java installed.
rem
rem   package-windows.bat
rem
rem Needs on THIS Windows machine: JDK 17+ (jpackage) and Maven.
rem
rem Output:
rem   dist\Property Management System\Property Management System.exe

setlocal enabledelayedexpansion
cd /d "%~dp0"

set "APP=Property Management System"

echo 1/3 Building the JAR (mvn clean package) ...
call mvn -q clean package
if errorlevel 1 goto :error

echo 2/3 Creating the application folder ...
if exist "dist\input" rmdir /s /q "dist\input"
mkdir "dist\input"
copy /y "target\property-management-system.jar" "dist\input\" >nul

if exist "dist\%APP%" rmdir /s /q "dist\%APP%"

jpackage --type app-image --name "%APP%" --app-version 1.0.0 --vendor "BCA Final Year Project" --input "dist\input" --main-jar property-management-system.jar --main-class com.pms.Main --dest dist
if errorlevel 1 goto :error

echo.
echo 3/3 Done.
echo     dist\%APP%\%APP%.exe
echo.
echo Zip that whole "dist\%APP%" folder and copy it to the presentation PC -
echo double-clicking the .exe starts the application, no Java required.
goto :eof

:error
echo.
echo Build failed. Check that JDK 17+ and Maven are installed:
echo     java -version
echo     mvn -version
exit /b 1
