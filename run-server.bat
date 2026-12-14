@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion
cd /d "%~dp0"

echo [1/2] Dang bien dich ma nguon moi nhat (target\classes)...
call :resolve_mvn
if not defined MVN_CMD (
    echo [LOI] Khong tim thay Maven ^(mvn.cmd^). Vui long kiem tra lai PATH hoac cai dat Maven.
    pause
    exit /b 1
)
echo       Su dung Maven: !MVN_CMD!
call "!MVN_CMD!" compile -DskipTests
if errorlevel 1 (
    echo [LOI] Bien dich that bai. Vui long kiem tra thong bao loi o tren.
    pause
    exit /b 1
)

call :resolve_java
set "FX_BASE=%USERPROFILE%\.m2\repository\org\openjfx"
set "FX_CP=%FX_BASE%\javafx-base\21.0.2\javafx-base-21.0.2-win.jar;%FX_BASE%\javafx-graphics\21.0.2\javafx-graphics-21.0.2-win.jar;%FX_BASE%\javafx-controls\21.0.2\javafx-controls-21.0.2-win.jar;%FX_BASE%\javafx-fxml\21.0.2\javafx-fxml-21.0.2-win.jar;%FX_BASE%\javafx-swing\21.0.2\javafx-swing-21.0.2-win.jar"

echo [2/2] Dang khoi dong Central Relay Server (GUI Dashboard - dung code moi nhat)...
"!JAVA_CMD!" -cp "rdp-relay-server\target\classes;rdp-common\target\classes;%FX_CP%" com.rdp.server.ServerLauncher %*
if errorlevel 1 pause
exit /b %errorlevel%

:resolve_mvn
set "MVN_CMD="
for /f "delims=" %%F in ('where mvn.cmd 2^>nul') do (
    if not defined MVN_CMD set "MVN_CMD=%%F"
)
if not defined MVN_CMD (
    for /f "delims=" %%F in ('dir /b /s "%USERPROFILE%\.m2\wrapper\dists\mvn.cmd" 2^>nul') do (
        if not defined MVN_CMD set "MVN_CMD=%%F"
    )
)
exit /b 0

:resolve_java
set "JAVA_CMD=java"
if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
)
exit /b 0
