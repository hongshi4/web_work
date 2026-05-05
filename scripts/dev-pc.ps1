$ErrorActionPreference = "Stop"

$root = Resolve-Path (Join-Path $PSScriptRoot "..")
$backend = Join-Path $root "backend"
$logDir = Join-Path $backend "target"
$mavenRepo = Join-Path $root ".m2\repository"
$backendOut = Join-Path $logDir "dev-backend.out.log"
$backendErr = Join-Path $logDir "dev-backend.err.log"
$backendUrl = "http://localhost:8080/api/health"
$frontendPc = Join-Path $root "frontend\pc"
$viteEntry = Join-Path $root "node_modules\vite\bin\vite.js"
$javaHome = "C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot"
$mavenBin = "E:\jh\Maven\apache-maven-3.9.15\bin\mvn.cmd"
$startedBackend = $null
$stopBackendOnExit = $env:DEV_PC_STOP_BACKEND -eq "1"

function Test-Backend {
  try {
    $health = Invoke-RestMethod $backendUrl -TimeoutSec 2
    return $health.ok -eq $true
  } catch {
    return $false
  }
}

function Show-BackendLogs {
  if (Test-Path $backendErr) {
    Write-Host ""
    Write-Host "Backend error log: $backendErr"
    Get-Content $backendErr -Tail 40
  }
  if (Test-Path $backendOut) {
    Write-Host ""
    Write-Host "Backend output log: $backendOut"
    Get-Content $backendOut -Tail 40
  }
}

if (-not (Test-Path $mavenBin)) {
  throw "Maven was not found: $mavenBin"
}

if (-not (Test-Path $viteEntry)) {
  throw "Vite entry was not found: $viteEntry. Run npm install first."
}

if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
  throw "Node.js was not found in PATH."
}

if (Test-Path $javaHome) {
  $env:JAVA_HOME = $javaHome
  $env:PATH = (Join-Path $javaHome "bin") + ";" + (Split-Path $mavenBin) + ";" + $env:PATH
}

if (-not (Test-Path $logDir)) {
  New-Item -ItemType Directory -Path $logDir | Out-Null
}

if (-not (Test-Path $mavenRepo)) {
  New-Item -ItemType Directory -Path $mavenRepo -Force | Out-Null
}

if (Test-Backend) {
  Write-Host "Backend is already running on localhost:8080."
} else {
  Remove-Item $backendOut, $backendErr -ErrorAction SilentlyContinue
  Write-Host "Backend is not running. Starting Spring Boot in the background..."
  $startedBackend = Start-Process `
    -FilePath $mavenBin `
    -ArgumentList @("-Dmaven.repo.local=$mavenRepo", "spring-boot:run") `
    -WorkingDirectory $backend `
    -RedirectStandardOutput $backendOut `
    -RedirectStandardError $backendErr `
    -WindowStyle Hidden `
    -PassThru

  $ready = $false
  for ($i = 0; $i -lt 60; $i++) {
    Start-Sleep -Seconds 1
    if (Test-Backend) {
      $ready = $true
      break
    }
    if ($startedBackend.HasExited) {
      break
    }
  }

  if (-not $ready) {
    Write-Host "Backend failed to start or timed out. Vite proxy would still fail."
    Show-BackendLogs
    exit 1
  }
  Write-Host "Backend is ready: http://localhost:8080"
}

if ($env:DEV_PC_SKIP_FRONTEND -eq "1") {
  Write-Host "DEV_PC_SKIP_FRONTEND=1, backend check only. Skipping Vite."
  if ($startedBackend -and -not $startedBackend.HasExited) {
    Write-Host "Backend started by this script is still running on localhost:8080."
  }
  exit 0
}

try {
  Push-Location $frontendPc
  try {
    & node $viteEntry --host 0.0.0.0 --port 5173
  } finally {
    Pop-Location
  }
} finally {
  if ($startedBackend -and -not $startedBackend.HasExited) {
    Write-Host ""
    if ($stopBackendOnExit) {
      Write-Host "Stopping backend started by this script..."
      Stop-Process -Id $startedBackend.Id -Force -ErrorAction SilentlyContinue
    } else {
      Write-Host "Backend started by this script is still running on localhost:8080."
      Write-Host "Set DEV_PC_STOP_BACKEND=1 if you want the old stop-on-exit behavior."
    }
  }
}
