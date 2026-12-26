# Démarre tous les micro-services, chacun dans sa fenêtre, dans le bon ordre.
#   powershell -ExecutionPolicy Bypass -File .\start-all.ps1
# Pour le chatbot : définir d'abord $env:OPENAI_API_KEY (et, au besoin, TELEGRAM_BOT_TOKEN / DISCORD_BOT_TOKEN).
$root = $PSScriptRoot

function Start-ServiceWindow($name, $port) {
    Write-Host "Demarrage de $name (port $port)..."
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$root\$name'; mvn spring-boot:run"
    while (-not (Test-NetConnection -ComputerName localhost -Port $port -InformationLevel Quiet -WarningAction SilentlyContinue)) {
        Start-Sleep -Seconds 2
    }
}

Start-ServiceWindow "discovery-service" 8761
Start-ServiceWindow "config-service" 9999
Start-ServiceWindow "customer-service" 8081
Start-ServiceWindow "inventory-service" 8082
Start-ServiceWindow "billing-service" 8083
Start-ServiceWindow "gateway-service" 8888
Write-Host "Attente de l'enregistrement des services dans l'annuaire (30 s)..."
Start-Sleep -Seconds 30
Start-ServiceWindow "agent-service" 8084
Write-Host "Tout est demarre. Annuaire : http://localhost:8761  -  Passerelle : http://localhost:8888"
