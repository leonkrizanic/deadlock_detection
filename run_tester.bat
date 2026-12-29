@echo off
chcp 65001 > nul
setlocal enabledelayedexpansion

echo ===================================================
echo   Univerzalni WFG Deadlock Detection Tester
echo ===================================================
echo.

:: 1. Stvaranje direktorija za binarni kod
if not exist "bin" mkdir bin

:: 2. Prevođenje svih Java datoteka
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

:: 3. Pronalaženje svih WFG*.txt datoteka u direktoriju
echo [2/4] Traženje WFG datoteka...
set count=0

for %%f in (WFG*.txt) do (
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

:: 4. Odabir datoteke od strane korisnika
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

:: 5. Generiranje privremenih process0..process9 topoloških datoteka za Linker
for /L %%i in (0,1,9) do (
    (
        for /L %%j in (0,1,9) do (
            if %%i NEQ %%j echo %%j
        )
    ) > process%%i
)

:: 6. Pokretanje NameServera u pozadini
echo [3/4] Pokretanje NameServera...
start "NameServerProcess" /B java -cp bin NameServer
timeout /t 1 > nul

:: 7. Pokretanje UniversalWFGTestera s proslijeđenim imenom odabrane datoteke
echo [4/4] Pokretanje UniversalWFGTestera za %SELECTED_WFG%...
echo ---------------------------------------------------
java -cp bin UniversalWFGTester "%SELECTED_WFG%"
echo ---------------------------------------------------

echo.
echo Izvršavanje završeno. Pritisnite bilo koju tipku za čišćenje i izlaz.
pause > nul

:: 8. Čišćenje pozadinskog NameServera i privremenih datoteka
echo.
echo [ČIŠĆENJE] Gašenje NameServera...
taskkill /FI "WINDOWTITLE eq NameServerProcess*" /F >nul 2>&1

echo [ČIŠĆENJE] Brisanje generiranih 'process[0-9]' datoteka...
for /L %%i in (0,1,9) do (
    if exist "process%%i" del /q "process%%i" 2>nul
)
echo [OK] Čišćenje završeno.
timeout /t 2 > nul