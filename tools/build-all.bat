@echo off
cd /d "%~dp0.."
if exist dist rmdir /s /q dist
mkdir dist
for %%f in (versions\*.properties) do (
	echo == Minecraft %%~nf
	call gradlew.bat -Pmc=%%~nf clean build --console=plain || exit /b 1
	copy /y build\libs\spectra-*+%%~nf.jar dist\ >nul
	copy /y build\libs\spectra-*+%%~nf-sources.jar dist\ >nul
)
dir /b dist
