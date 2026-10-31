@echo off
title Slayer Craft - build jar
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java 21 JDK not found. Install it from https://adoptium.net/temurin/releases/?version=21 and run this again.
  pause
  exit /b 1
)
echo Building Slayer Craft... the first build downloads Minecraft and NeoForge and takes a few minutes.
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo Build failed. Copy the errors above and send them to Claude.
  pause
  exit /b 1
)
copy /y build\libs\slayercraft-1.0.0.jar slayercraft-1.0.0.jar >nul
echo.
echo Done: slayercraft-1.0.0.jar is in this folder. Put it in your NeoForge 1.21.1 instance's mods folder.
explorer /select,"%~dp0slayercraft-1.0.0.jar"
pause
