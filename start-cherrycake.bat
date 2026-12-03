@echo off
chcp 65001 >nul
setlocal EnableExtensions

:: Resolve ESC character cleanly for ANSI/VT sequences
for /F %%a in ('echo prompt $E ^| cmd') do set "ESC=%%a"

set "C_RESET=%ESC%[0m"
set "C_BOLD=%ESC%[1m"
set "C_DIM=%ESC%[2m"
set "C_CHERRY=%ESC%[38;2;200;35;72m"
set "C_CRIMSON=%ESC%[38;2;230;57;96m"
set "C_SAKURA=%ESC%[38;2;255;183;197m"
set "C_CREAM=%ESC%[38;2;255;246;237m"
set "C_GOLD=%ESC%[38;2;229;176;97m"
set "C_MINT=%ESC%[38;2;56;193;114m"
set "C_RED=%ESC%[38;2;255;92;112m"
set "C_GRAY=%ESC%[38;2;150;130;142m"

set "ROOT_DIR=%~dp0"
if "%ROOT_DIR:~-1%"=="\" set "ROOT_DIR=%ROOT_DIR:~0,-1%"
set "BACKEND_DIR=%ROOT_DIR%\cherrycake-backend"
set "FRONTEND_DIR=%ROOT_DIR%\cherrycake-frontend"

set "ARG=%~1"
if /I "%ARG%"=="help" goto :show_help
if /I "%ARG%"=="--help" goto :show_help
if /I "%ARG%"=="-h" goto :show_help
if /I "%ARG%"=="/?" goto :show_help
if /I "%ARG%"=="full" goto :mode_full
if /I "%ARG%"=="db" goto :mode_db
if /I "%ARG%"=="backend" goto :mode_backend
if /I "%ARG%"=="frontend" goto :mode_frontend

if not "%ARG%"=="" (
    call :draw_banner
    echo   %C_RED%[!] Unknown mode: "%ARG%"%C_RESET%
    echo   %C_GRAY%Supported modes: full, db, backend, frontend, help%C_RESET%
    echo.
    exit /b 1
)

:menu
cls
call :draw_banner
echo   %C_BOLD%%C_CREAM%Select a launch mode:%C_RESET%
echo.
echo     %C_SAKURA%[1]%C_RESET%  %C_BOLD%%C_GOLD%FULL STACK%C_RESET%   %C_GRAY%- Start PostgreSQL (Docker) + Backend (:8081) + Frontend (:5173)%C_RESET%
echo     %C_SAKURA%[2]%C_RESET%  %C_BOLD%%C_MINT%DATABASE%C_RESET%     %C_GRAY%- Start PostgreSQL 15 container only (port 5432)%C_RESET%
echo     %C_SAKURA%[3]%C_RESET%  %C_BOLD%%C_CRIMSON%BACKEND%C_RESET%      %C_GRAY%- Run Spring Boot API only (port 8081)%C_RESET%
echo     %C_SAKURA%[4]%C_RESET%  %C_BOLD%%C_SAKURA%FRONTEND%C_RESET%     %C_GRAY%- Run Vite + React storefront only (port 5173)%C_RESET%
echo     %C_SAKURA%[0]%C_RESET%  %C_GRAY%Exit%C_RESET%
echo.
set /p "CHOICE=  %C_GOLD%Enter choice [0-4]: %C_RESET%"
if "%CHOICE%"=="1" goto :mode_full
if "%CHOICE%"=="2" goto :mode_db
if "%CHOICE%"=="3" goto :mode_backend
if "%CHOICE%"=="4" goto :mode_frontend
if "%CHOICE%"=="0" (
    echo.
    echo   %C_SAKURA%Goodbye from Cherry Cake Patisserie!%C_RESET%
    echo.
    exit /b 0
)
echo.
echo   %C_RED%[!] Invalid option "%CHOICE%". Please choose 0, 1, 2, 3, or 4.%C_RESET%
timeout /t 2 >nul
goto :menu

:show_help
call :draw_banner
echo   %C_BOLD%%C_CREAM%Usage:%C_RESET%  start-cherrycake.bat [full ^| db ^| backend ^| frontend ^| help]
echo.
echo   %C_GOLD%Modes:%C_RESET%
echo     %C_SAKURA%full%C_RESET%      Start PostgreSQL (Docker) + Spring Boot Backend (:8081) + Vite Frontend (:5173)
echo     %C_SAKURA%db%C_RESET%        Start PostgreSQL 15 container only (:5432)
echo     %C_SAKURA%backend%C_RESET%   Start Spring Boot Backend only (:8081)
echo     %C_SAKURA%frontend%C_RESET%  Start Vite React Frontend only (:5173)
echo     %C_SAKURA%help%C_RESET%      Show this banner and command usage
echo.
echo   %C_GRAY%Tip: Run without arguments to open the interactive selector.%C_RESET%
echo.
exit /b 0

:draw_banner
echo.
set "HAS_BANNER="
if exist "%ROOT_DIR%\sakura-banner.ans" set "HAS_BANNER=1"
if exist "%ROOT_DIR%\sakura-banner-sm.ans" set "HAS_BANNER=1"
if not defined HAS_BANNER goto :draw_banner_fallback
powershell -NoProfile -ExecutionPolicy Bypass -Command "[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false);$r=$env:ROOT_DIR;try{$w=[Console]::WindowWidth}catch{$w=0};if($w -le 0){$w=160};$f1=Join-Path $r 'sakura-banner.ans';$f2=Join-Path $r 'sakura-banner-sm.ans';if(($w -ge 156) -and (Test-Path $f1)){$f=$f1;$bw=152}elseif(Test-Path $f2){$f=$f2;$bw=114}else{$f=$f1;$bw=152};[Console]::Out.Write([IO.File]::ReadAllText($f,[Text.UTF8Encoding]::new($false)));$e=[char]27;$ch=$e+'[38;2;200;35;72m';$bo=$e+'[1m';$cr=$e+'[38;2;255;246;237m';$go=$e+'[38;2;229;176;97m';$sa=$e+'[38;2;255;183;197m';$rs=$e+'[0m';$bd='+'+('='*($bw-2))+'+';$l1='   C H E R R Y   C A K E   -  Artisanal Patisserie & Cafe Platform';$l2='   Spring Boot (:8081)  |  React + Vite (:5173)  |  Postgres (:5432)';$p1=' '*($bw-2-$l1.Length);$p2=' '*($bw-2-$l2.Length);[Console]::WriteLine('  '+$ch+$bd+$rs);[Console]::WriteLine('  '+$ch+'|'+$rs+'   '+$bo+$cr+'C H E R R Y   C A K E'+$rs+'   '+$go+'-  Artisanal Patisserie & Cafe Platform'+$rs+$p1+$ch+'|'+$rs);[Console]::WriteLine('  '+$ch+'|'+$rs+'   '+$sa+'Spring Boot (:8081)  |  React + Vite (:5173)  |  Postgres (:5432)'+$rs+$p2+$ch+'|'+$rs);[Console]::WriteLine('  '+$ch+$bd+$rs)"
echo.
goto :eof

:draw_banner_fallback
echo   %C_SAKURA%          *   *   *   Cherry Cake Patisserie   *   *   *%C_RESET%
echo   %C_CHERRY%+======================================================================+%C_RESET%
echo   %C_CHERRY%^|%C_RESET%   %C_BOLD%%C_CREAM%C H E R R Y   C A K E%C_RESET%   %C_GOLD%-  Artisanal Patisserie ^& Cafe Platform%C_RESET%    %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%^|%C_RESET%   %C_SAKURA%Spring Boot (:8081)  ^|  React + Vite (:5173)  ^|  Postgres (:5432)%C_RESET%  %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%+======================================================================+%C_RESET%
echo.
goto :eof

:ensure_backend_env
if not exist "%BACKEND_DIR%\.env" (
    if exist "%BACKEND_DIR%\.env.example" (
        echo   %C_GOLD%[*] Creating cherrycake-backend\.env from .env.example...%C_RESET%
        copy /Y "%BACKEND_DIR%\.env.example" "%BACKEND_DIR%\.env" >nul
        echo   %C_MINT%[OK] Created .env - check DB_PASSWORD / ADMIN_EMAILS if needed.%C_RESET%
    ) else (
        echo   %C_RED%[!] Missing cherrycake-backend\.env and .env.example!%C_RESET%
        exit /b 1
    )
)
exit /b 0

:load_db_port
set "DB_PORT=5432"
if exist "%BACKEND_DIR%\.env" (
    for /f "usebackq tokens=1,* delims==" %%A in ("%BACKEND_DIR%\.env") do (
        if /I "%%A"=="DB_PORT" if not "%%B"=="" set "DB_PORT=%%B"
    )
)
exit /b 0

:check_docker
docker info >nul 2>&1
if errorlevel 1 (
    echo.
    echo   %C_RED%[!] Docker Desktop is not running or not installed.%C_RESET%
    echo   %C_GOLD%    Please start Docker Desktop first and wait until the engine is ready.%C_RESET%
    echo   %C_GRAY%    Alternatively, configure local PostgreSQL in cherrycake-backend\.env%C_RESET%
    echo   %C_GRAY%    and run: start-cherrycake.bat backend%C_RESET%
    echo.
    exit /b 1
)
exit /b 0

:mode_full
cls
call :draw_banner
echo   %C_BOLD%%C_GOLD%[MODE 1/4] Launching FULL STACK (DB + Backend + Frontend)...%C_RESET%
echo.
call :ensure_backend_env || goto :fail
call :load_db_port
call :check_docker || goto :fail

echo   %C_SAKURA%[1/3]%C_RESET% Starting PostgreSQL container via Docker Compose (port %DB_PORT%)...
pushd "%BACKEND_DIR%"
docker compose up -d
if errorlevel 1 (
    popd
    echo   %C_RED%[!] Failed to start PostgreSQL container.%C_RESET%
    goto :fail
)
for /L %%i in (1,1,15) do (
    docker compose exec -T postgres pg_isready >nul 2>&1
    if not errorlevel 1 goto :pg_ready
    ping -n 2 127.0.0.1 >nul
)
:pg_ready
popd
echo   %C_MINT%[OK] PostgreSQL is up on localhost:%DB_PORT%.%C_RESET%
echo.

echo   %C_SAKURA%[2/3]%C_RESET% Launching Spring Boot Backend in new window (port 8081)...
start "CherryCake Backend :8081" /D "%BACKEND_DIR%" cmd /k "chcp 65001 >nul && set SERVER_PORT=8081 && echo Starting CherryCake Backend on port 8081... && call mvn spring-boot:run"

echo   %C_SAKURA%[3/3]%C_RESET% Launching Vite Frontend in new window (port 5173)...
start "CherryCake Frontend :5173" /D "%FRONTEND_DIR%" cmd /k "chcp 65001 >nul && (if not exist node_modules call npm install) && echo Starting CherryCake Frontend on port 5173... && call npm run dev"

echo.
echo   %C_CHERRY%+----------------------------------------------------------------------+%C_RESET%
echo   %C_CHERRY%^|%C_RESET%  %C_MINT%%C_BOLD%All services launched!%C_RESET%                                              %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%^|%C_RESET%  %C_CREAM%Storefront :%C_RESET%  %C_SAKURA%http://localhost:5173%C_RESET%                                 %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%^|%C_RESET%  %C_CREAM%Swagger UI :%C_RESET%  %C_GOLD%http://localhost:8081/swagger-ui/index.html%C_RESET%           %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%^|%C_RESET%  %C_CREAM%PostgreSQL :%C_RESET%  %C_MINT%localhost:%DB_PORT% (db: cherrycake)%C_RESET%                       %C_CHERRY%^|%C_RESET%
echo   %C_CHERRY%+----------------------------------------------------------------------+%C_RESET%
echo.
if "%ARG%"=="" pause & goto :menu
exit /b 0

:mode_db
cls
call :draw_banner
echo   %C_BOLD%%C_MINT%[MODE 2/4] Launching DATABASE ONLY (PostgreSQL 15)...%C_RESET%
echo.
call :ensure_backend_env || goto :fail
call :load_db_port
call :check_docker || goto :fail
pushd "%BACKEND_DIR%"
docker compose up -d
if errorlevel 1 (
    popd
    echo   %C_RED%[!] Failed to start PostgreSQL container.%C_RESET%
    goto :fail
)
echo.
docker compose ps
popd
echo.
echo   %C_MINT%[OK] PostgreSQL is running on localhost:%DB_PORT%.%C_RESET%
echo.
if "%ARG%"=="" pause & goto :menu
exit /b 0

:mode_backend
cls
call :draw_banner
echo   %C_BOLD%%C_CRIMSON%[MODE 3/4] Launching BACKEND ONLY (Spring Boot :8081)...%C_RESET%
echo   %C_GRAY%Swagger UI will be available at http://localhost:8081/swagger-ui/index.html%C_RESET%
echo.
call :ensure_backend_env || goto :fail
pushd "%BACKEND_DIR%"
set "SERVER_PORT=8081"
call mvn spring-boot:run
set "BE_ERR=%errorlevel%"
popd
if not "%BE_ERR%"=="0" goto :fail
exit /b 0

:mode_frontend
cls
call :draw_banner
echo   %C_BOLD%%C_SAKURA%[MODE 4/4] Launching FRONTEND ONLY (React + Vite :5173)...%C_RESET%
echo   %C_GRAY%Storefront will be available at http://localhost:5173%C_RESET%
echo.
pushd "%FRONTEND_DIR%"
if not exist "node_modules" (
    echo   %C_GOLD%[*] Installing npm dependencies...%C_RESET%
    call npm install
    if errorlevel 1 (
        popd
        echo   %C_RED%[!] npm install failed.%C_RESET%
        goto :fail
    )
)
call npm run dev
set "FE_ERR=%errorlevel%"
popd
if not "%FE_ERR%"=="0" goto :fail
exit /b 0

:fail
echo.
echo   %C_RED%[!] Operation did not complete cleanly.%C_RESET%
echo.
if "%ARG%"=="" pause & goto :menu
exit /b 1
