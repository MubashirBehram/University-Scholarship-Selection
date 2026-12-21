$ErrorActionPreference = "Stop"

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

$catalina = Join-Path $tomcatHome "bin\catalina.bat"
if (-not (Test-Path $catalina)) {
    throw "Tomcat was not found at '$tomcatHome'. Set CATALINA_HOME to your Tomcat 10.1 folder."
}
$listener = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($null -eq $listener) {
    Write-Host "Tomcat is not listening on port $port."
    return
}

$env:CATALINA_HOME = $tomcatHome
$env:CATALINA_BASE = $tomcatBase
$env:JAVA_HOME = $javaHome
& $catalina stop
if ($LASTEXITCODE -ne 0) {
    throw "Tomcat did not stop cleanly. Check the logs under '$tomcatBase\logs'."
}
Write-Host "Tomcat stop command sent."
