@echo off
set PORT=%1
if "%PORT%"=="" set PORT=8080

echo Building and starting Spring Boot app on http://localhost:%PORT%

if exist mvnw.cmd (
    mvnw.cmd spring-boot:run
) else (
    mvn spring-boot:run
)
