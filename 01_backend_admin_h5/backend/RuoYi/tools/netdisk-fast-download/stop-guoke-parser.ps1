$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$storageDir = Join-Path (Split-Path (Split-Path $root -Parent) -Parent) "storage"
$pidFile = Join-Path $storageDir "netdisk-fast-download.pid"

if (-not (Test-Path $pidFile)) {
    Write-Output "Parser PID file not found."
    exit 0
}

$pidValue = (Get-Content $pidFile -ErrorAction SilentlyContinue | Select-Object -First 1)
if (-not $pidValue) {
    Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
    Write-Output "Parser PID file was empty and has been cleaned."
    exit 0
}

$process = Get-Process -Id ([int]$pidValue) -ErrorAction SilentlyContinue
if ($process) {
    Stop-Process -Id ([int]$pidValue) -Force
    Write-Output "Parser service stopped. PID=$pidValue"
} else {
    Write-Output "Parser process not found. Cleaning PID file."
}
Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
