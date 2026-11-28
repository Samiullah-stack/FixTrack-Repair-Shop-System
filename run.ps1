$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
Write-Host "Starting FixTrack Repair Shop System..."
mvn clean javafx:run
if ($LASTEXITCODE -ne 0) {
    Write-Host "`n[ERROR] FixTrack Repair Shop System failed to start. Check that JDK 21+ and Maven are installed." -ForegroundColor Red
    Read-Host "Press Enter to exit"
}
