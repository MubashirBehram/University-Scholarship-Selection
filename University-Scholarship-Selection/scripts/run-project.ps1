$ErrorActionPreference = "Stop"

$projectRoot = Split-Path -Parent $PSScriptRoot
$tomcatHome = $env:CATALINA_HOME
if ([string]::IsNullOrWhiteSpace($tomcatHome)) {
    $tomcatHome = Join-Path $env:USERPROFILE "Tools\apache-tomcat-10.1.34"
}
$tomcatBase = $env:CATALINA_BASE
if ([string]::IsNullOrWhiteSpace($tomcatBase)) {
    $tomcatBase = $tomcatHome
}
$javaHome = $env:JAVA_HOME
if ([string]::IsNullOrWhiteSpace($javaHome)) {
    $javaHome = "C:\Program Files\Java\jdk-27"
}
$port = 8081
if (-not [string]::IsNullOrWhiteSpace($env:SCHOLARSHIP_TOMCAT_PORT)) {
    if (-not [int]::TryParse($env:SCHOLARSHIP_TOMCAT_PORT, [ref]$port)) {
        throw "SCHOLARSHIP_TOMCAT_PORT must be a valid port number."
    }
}

$ant = Get-Command ant -ErrorAction Stop
$catalina = Join-Path $tomcatHome "bin\catalina.bat"
$webapps = Join-Path $tomcatBase "webapps"
if (-not (Test-Path $catalina)) {
    throw "Tomcat was not found at '$tomcatHome'. Set CATALINA_HOME to your Tomcat 10.1 folder."
}
if (-not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    throw "Java was not found at '$javaHome'. Set JAVA_HOME to a Java 17+ JDK folder."
}
if (-not (Test-Path $webapps)) {
    throw "Tomcat webapps folder was not found at '$webapps'. Check CATALINA_BASE."
}

Push-Location $projectRoot
try {
    & $ant.Source clean war
    if ($LASTEXITCODE -ne 0) {
        throw "Ant failed to build the scholarship portal."
    }
} finally {
    Pop-Location
}

Copy-Item (Join-Path $projectRoot "dist\scholarship-selection.war") `
    (Join-Path $webapps "scholarship-selection.war") -Force

$env:JAVA_HOME = $javaHome
$env:CATALINA_HOME = $tomcatHome
$env:CATALINA_BASE = $tomcatBase
$listener = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($null -eq $listener) {
    & $catalina start
    if ($LASTEXITCODE -ne 0) {
        throw "Tomcat failed to start. Check the logs under '$tomcatBase\logs'."
    }
}

$url = "http://localhost:$port/scholarship-selection/"
$ready = $false
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    Start-Sleep -Seconds 1
    try {
        $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
        if ($response.StatusCode -eq 200 -and $response.Content.Contains("Recognize achievement.")) {
            $ready = $true
            break
        }
    } catch {
    }
}
if (-not $ready) {
    throw "The portal did not respond at $url. Check the database and Tomcat logs under '$tomcatBase\logs'."
}

Write-Host "Scholarship portal is ready at $url"
