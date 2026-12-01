@echo off
setlocal
set "SCRIPT_DIR=%~dp0"
set "JAR_PATH=%SCRIPT_DIR%target\hrafnavik.jar"
if not exist "%JAR_PATH%" (
    pushd "%SCRIPT_DIR%"
    call mvn -q package -DskipTests
    if errorlevel 1 (
        popd
        exit /b 1
    )
    popd
)
java -jar "%JAR_PATH%" %*
exit /b %ERRORLEVEL%
