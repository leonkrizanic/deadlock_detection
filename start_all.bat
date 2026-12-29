@echo off
cd /d "%USERPROFILE%\Desktop\dist"

echo Pokretanje NameServer-a...
start "NameServer" cmd /k java -Xms16m -Xmx64m NameServer

timeout /t 2

echo Pokretanje procesa P0...
start "P0" cmd /k java -Xms16m -Xmx64m TermTester myApp 0 4 0

echo Pokretanje procesa P1...
start "P1" cmd /k java -Xms16m -Xmx64m TermTester myApp 1 4 0

echo Pokretanje procesa P2...
start "P2" cmd /k java -Xms16m -Xmx64m TermTester myApp 2 4 0

echo Pokretanje procesa P3...
start "P3" cmd /k java -Xms16m -Xmx64m TermTester myApp 3 4 0

echo Svi procesi su pokrenuti!