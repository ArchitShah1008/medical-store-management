@echo off
title Medical Store Management System
cd /d "%~dp0"

echo ========================================================
echo   Medical Store Management System
echo ========================================================
echo.

if "%MEDICAL_STORE_DB_PASSWORD%"=="" (
    echo Note: MEDICAL_STORE_DB_PASSWORD environment variable is not set.
    set /p DB_PASS="Enter MySQL Root Password (or press ENTER if none): "
    call set "MEDICAL_STORE_DB_PASSWORD=%%DB_PASS%%"
)

echo.
echo Launching Application...
mvn exec:java
if %ERRORLEVEL% neq 0 (
    echo.
    echo Launching via packaged JAR...
    java -cp "target/medical-store-management-1.0-SNAPSHOT.jar;target/classes" com.medicalstore.App
)

pause
