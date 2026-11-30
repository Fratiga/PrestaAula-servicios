@echo off
rem Enciende los dos microservicios de PrestaAula, cada uno en su propia ventana.
rem Requiere JDK 21 (variable JAVA_HOME). Primero equipos, porque préstamos le consulta.
start "equipos-service (8081)" cmd /k "cd /d %~dp0equipos-service && gradlew.bat bootRun"
timeout /t 12 /nobreak >nul
start "prestamos-service (8082)" cmd /k "cd /d %~dp0prestamos-service && gradlew.bat bootRun"
echo Servicios iniciando. Espera a ver "Started" en ambas ventanas.
