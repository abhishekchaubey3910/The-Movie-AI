$Port = if ($args.Count -gt 0) { [int]$args[0] } else { 8080 }

$ErrorActionPreference = "Stop"

Write-Host "Building and starting Spring Boot app on http://localhost:$Port"
$env:PORT = $Port

if (Test-Path "mvnw.cmd") {
    & .\mvnw.cmd spring-boot:run
} else {
    mvn spring-boot:run
}
