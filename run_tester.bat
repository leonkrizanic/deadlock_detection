@echo off
chcp 65001 > nul
setlocal enabledelayedexpansion

echo ===================================================
echo   Univerzalni WFG Deadlock Detection Tester
echo ===================================================
echo.

if not exist "bin" mkdir bin

echo [1/4] Kompajliranje koda...
javac -encoding UTF-8 -d bin *.java
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [GREŠKA] Kompajliranje nije uspjelo! Provjerite kôd.
    pause
    exit /b %ERRORLEVEL%
)
echo [OK] Kompajliranje uspješno.
echo.

echo [2/4] Traženje WFG datoteka...
set count=0
for %%f in (examples\WFG*.txt) do (
    set /a count+=1
    set "file[!count!]=%%f"
)

if %count% EQU 0 (
    echo [GREŠKA] Niti jedna 'WFG*.txt' datoteka nije pronađena u direktoriju!
    pause
    exit /b 1
)

echo.
echo Dodatne dostupne konfiguracijske datoteke:
for /L %%i in (1,1,%count%) do (
    echo   [%%i] !file[%%i]!
)
echo.

set /p choice="Odaberite broj konfiguracije za testiranje (1-%count%): "
if not defined file[%choice%] (
    echo.
    echo [GREŠKA] Neispravan odabir! Exiting...
    pause
    exit /b 1
)

set "SELECTED_WFG=!file[%choice%]!"
echo.
echo Odabrana datoteka: %SELECTED_WFG%
echo.

for /L %%i in (0,1,9) do (
    (
        for /L %%j in (0,1,9) do (
            if %%i NEQ %%j echo %%j
        )
    ) > process%%i
)

echo [3/4] Pokretanje NameServera...
start "NameServerProcess" /D "%~dp0" cmd /k "chcp 65001 >nul && java -cp bin NameServer"
timeout /t 2 > nul

echo [4/4] Pokretanje UniversalWFGTestera za %SELECTED_WFG%...
echo ---------------------------------------------------
java -cp bin UniversalWFGTester "%SELECTED_WFG%"
echo ---------------------------------------------------

echo.
echo Izvršavanje završeno. Pritisnite bilo koju tipku za čišćenje i izlaz.
pause > nul

echo.
echo [ČIŠĆENJE] Gašenje NameServera...
taskkill /FI "WINDOWTITLE eq NameServerProcess*" /T /F >nul 2>&1

echo [ČIŠĆENJE] Brisanje generiranih 'process[0-9]' datoteka...
for /L %%i in (0,1,9) do (
    if exist "process%%i" del /q "process%%i" 2>nul
)
echo [OK] Čišćenje završeno.
timeout /t 2 > nul