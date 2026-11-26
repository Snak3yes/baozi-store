$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    $baoziJdk = Get-ChildItem -LiteralPath "$env:LOCALAPPDATA\BaoziTools" -Directory -ErrorAction SilentlyContinue |
        Where-Object { Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe') } |
        Select-Object -First 1
    if (-not $baoziJdk) {
        throw 'Instale um JDK 21 e configure JAVA_HOME antes de iniciar a API.'
    }
    $env:JAVA_HOME = $baoziJdk.FullName
    $env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
}

Write-Host 'Iniciando Baozi Store API em http://127.0.0.1:8080. Para encerrar, pressione Ctrl+C.'
& .\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
