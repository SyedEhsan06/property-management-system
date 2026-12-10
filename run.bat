@echo off
rem Starts the Property Management System on Windows.
rem   run.bat
cd /d "%~dp0"

if not exist target\property-management-system.jar (
    echo No JAR found - building it now ^(mvn clean package^) ...
    call mvn -q clean package
    if errorlevel 1 goto :error
)

java -jar target\property-management-system.jar
goto :eof

:error
echo.
echo Build failed. Check that JDK 17+ and Maven are installed:
echo    java -version
echo    mvn -version
exit /b 1
