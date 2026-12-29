@echo off
chcp 65001 > nul
title Pokretač Mitchell-Merritt algoritma (4 Procesa)

echo [1/3] Prevođenje Java datoteka...
javac *.java

if %errorlevel% neq 0 (
    echo.
    echo Greška prilikom kompajliranja!
    pause
    exit /b %errorlevel%
)

echo [2/3] Pokretanje NameServera...
start "NameServer" cmd /k "java -cp . NameServer"

:: Čekamo 2 sekunde da se NameServer uspješno podigne i otvori port
timeout /t 2 /nobreak > nul

echo [3/3] Pokretanje 4 procesa u zasebnim prozorima...
echo.

set BASE_NAME=MMSystem
set NUM_PROC=4

start "Proces 0 (A)" cmd /k "java -cp . MMTester %BASE_NAME% 0 %NUM_PROC%"
start "Proces 1 (B)" cmd /k "java -cp . MMTester %BASE_NAME% 1 %NUM_PROC%"
start "Proces 2 (C)" cmd /k "java -cp . MMTester %BASE_NAME% 2 %NUM_PROC%"
start "Proces 3 (D)" cmd /k "java -cp . MMTester %BASE_NAME% 3 %NUM_PROC%"

echo Svi procesi i NameServer su uspješno pokrenuti.
pause