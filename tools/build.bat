@echo off
rem Builds the jar for a single Minecraft version (default: the one set in gradle.properties).
rem Usage: tools\build.bat [minecraft version]
cd /d "%~dp0.."
java -version 2>&1 | findstr /r /c:"version \"2[5-9]" >nul || (echo JDK 25 or newer required & exit /b 1)
if "%~1"=="" (
	call gradlew.bat build --no-daemon || exit /b 1
) else (
	call gradlew.bat -Pmc=%~1 build --no-daemon || exit /b 1
)
dir /b build\libs\*.jar
