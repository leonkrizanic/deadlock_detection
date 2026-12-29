@echo off
chcp 65001 > nul
setlocal enabledelayedexpansion

set LOG_DIR=logs
set BASE_NAME=proc
set NUM_PROC=4

echo =================================================
echo   KSHEMKALYANI-SINGHAL SIMULACIJA (4 PROCESA)
echo =================================================

:: 1. Zaustavljanje preostalih pozadinskih Java procesa
taskkill /f /im java.exe > nul 2>&1

:: 2. Priprema direktorija za dnevnike
if exist %LOG_DIR% rmdir /s /q %LOG_DIR% > nul 2>&1
mkdir %LOG_DIR%

:: 3. Prevođenje Java koda
echo [1/4] Prevođenje Java izvornih datoteka...
javac *.java
if %errorlevel% neq 0 (
    echo [!] Pogreška pri prevođenju Java datoteka!
    pause
    exit /b %errorlevel%
)
echo [+] Prevođenje uspješno završeno.

:: 4. Pokretanje NameServera
echo [2/4] Pokretanje NameServera...
start /b java NameServer > %LOG_DIR%\nameserver.log 2>&1
echo [+] NameServer je pokrenut.

:: Kratka stanka da se NameServer pokrene
timeout /t 2 /nobreak > nul

:: 5. Pokretanje 4 procesa (A, B, C, D -> ID: 0, 1, 2, 3)
echo [3/4] Pokretanje procesa A-D (0 do 3)...

set LABELS[0]=A
set LABELS[1]=B
set LABELS[2]=C
set LABELS[3]=D

for /l %%i in (0, 1, 3) do (
    set "LABEL=!LABELS[%%i]!"
    echo    ^-^> Pokrećem proces !LABEL! ^(ID: %%i^)...
    start /b java KSTester %BASE_NAME% %%i %NUM_PROC% > %LOG_DIR%\process_!LABEL!_%%i.log 2>&1
)

:: Stanka za povezivanje utičnica
echo [+] Čekam uspostavu svih mrežnih veza...
timeout /t 3 /nobreak > nul

echo [4/4] Simulacija u tijeku. Čekam završetak poruka...

:: Pričekaj da procesi izmijene sve poruke
timeout /t 6 /nobreak > nul

echo.
echo =================================================
echo                 REZULTATI DETEKCIJE             
echo =================================================
echo [LOG] Izvadak iz dnevnika Inicijatora A (process_A_0.log):
echo -------------------------------------------------
if exist "%LOG_DIR%\process_A_0.log" (
    type "%LOG_DIR%\process_A_0.log"
) else (
    echo Datoteka %LOG_DIR%\process_A_0.log nije pronađena.
)
echo -------------------------------------------------

echo.
echo [+] Svi logovi su pohranjeni u direktoriju '.\%LOG_DIR%\'.
echo.
echo [!] Za gašenje pozadinskih Java procesa pritisnite bilo koju tipku...
pause > nul

taskkill /f /im java.exe > nul 2>&1
echo [+] Svi Java procesi su zaustavljeni.