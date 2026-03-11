@echo off
echo ========================================
echo CineLink - Complete Clean and Rebuild
echo ========================================
echo.

echo [1/6] Stopping all Gradle daemons...
call gradlew.bat --stop

echo [2/6] Cleaning project...
call gradlew.bat clean

echo [3/6] Deleting .gradle cache...
if exist .gradle rmdir /s /q .gradle

echo [4/6] Deleting app build directory...
if exist app\build rmdir /s /q app\build

echo [5/6] Deleting root build directory...
if exist build rmdir /s /q build

echo [6/6] Rebuilding project...
call gradlew.bat :app:assembleDebug --no-build-cache --no-configuration-cache

echo.
echo ========================================
echo Build Complete!
echo ========================================
pause

