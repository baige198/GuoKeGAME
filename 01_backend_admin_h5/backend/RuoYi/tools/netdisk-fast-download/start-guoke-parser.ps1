param(
    [string]$JavaHome = "C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
)

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$packageDir = Join-Path $root "web-service\target\package"
$jarPath = Join-Path $packageDir "netdisk-fast-download.jar"
$storageDir = Join-Path (Split-Path (Split-Path $root -Parent) -Parent) "storage"
$pidFile = Join-Path $storageDir "netdisk-fast-download.pid"
$stdoutFile = Join-Path $storageDir "netdisk-fast-download.stdout.log"
$stderrFile = Join-Path $storageDir "netdisk-fast-download.stderr.log"
$javaExe = Join-Path $JavaHome "bin\java.exe"

if (-not (Test-Path $javaExe)) {
    throw "Java 17 not found: $javaExe"
}
if (-not (Test-Path $jarPath)) {
    throw "Parser jar not found: $jarPath"
}
if (-not (Test-Path $storageDir)) {
    New-Item -ItemType Directory -Path $storageDir | Out-Null
}
if (Test-Path $pidFile) {
    $existingPid = (Get-Content $pidFile -ErrorAction SilentlyContinue | Select-Object -First 1)
    if ($existingPid) {
        $existingProcess = Get-Process -Id ([int]$existingPid) -ErrorAction SilentlyContinue
        if ($existingProcess) {
            Write-Output "Parser service already running. PID=$existingPid"
            exit 0
        }
    }
    Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
}

$proc = Start-Process -FilePath $javaExe `
    -ArgumentList "-Xmx512M", "-Dfile.encoding=UTF-8", "-jar", $jarPath `
    -WorkingDirectory $packageDir `
    -RedirectStandardOutput $stdoutFile `
    -RedirectStandardError $stderrFile `
    -WindowStyle Hidden `
    -PassThru

$proc.Id | Set-Content $pidFile -Encoding ascii
Write-Output "Parser service started. PID=$($proc.Id)"
