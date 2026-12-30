@echo off
cd /d "%~dp0"
setlocal enabledelayedexpansion
echo ===================================================
echo   Universal WFG Deadlock Detection Tester
echo ===================================================
echo.
if not exist "bin" mkdir bin
echo [1/4] Compiling...
javac -encoding UTF-8 -d bin *.java
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Compilation failed.
    pause
    exit /b %ERRORLEVEL%
)
echo [OK] Compilation successful.
echo.
echo [2/4] Searching WFG files...
set count=0
for %%f in (examples\WFG*.txt) do (
    set /a count+=1
    set "file[!count!]=%%f"
)
if %count% EQU 0 (
    echo [ERROR] No WFG files found in examples folder.
    pause
    exit /b 1
)
echo.
echo Available configurations:
for /L %%i in (1,1,%count%) do (
    echo   [%%i] !file[%%i]!
)
echo.
set /p choice="Choose configuration number (1-%count%): "
if not defined file[%choice%] (
    echo.
    echo [ERROR] Invalid choice.
    pause
    exit /b 1
)
set "SELECTED_WFG=!file[%choice%]!"
echo.
echo Selected file: %SELECTED_WFG%
echo.
for /L %%i in (0,1,9) do (
    (
        for /L %%j in (0,1,9) do (
            if %%i NEQ %%j echo %%j
        )
    ) > process%%i
)
echo [3/4] Starting NameServer...
start "NameServerProcess" /B java -cp bin NameServer
timeout /t 1 > nul
echo [4/4] Running UniversalWFGTester for %SELECTED_WFG%...
echo ---------------------------------------------------
java -cp bin UniversalWFGTester "%SELECTED_WFG%"
echo ---------------------------------------------------
echo.
echo Finished. Press any key for cleanup.
pause > nul
echo.
echo Cleaning up NameServer...
taskkill /FI "WINDOWTITLE eq NameServerProcess*" /F >nul 2>&1
for /L %%i in (0,1,9) do (
    if exist "process%%i" del /q "process%%i" 2>nul
)
echo [OK] Cleanup done.
timeout /t 2 > nul
