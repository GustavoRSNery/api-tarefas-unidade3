# Esteira de testes local (Windows PowerShell 5.1+ / PowerShell 7).
#
#   .\scripts\testes.ps1               JUnit + colecao Postman (Postman CLI ou newman, o que houver)
#   .\scripts\testes.ps1 -SemPostman   so JUnit
#   .\scripts\testes.ps1 -Porta 8099   usa outra porta para a API durante a colecao
#
# Ordem de preferencia para a colecao:
#   1) Postman CLI ("postman"): pede o login interativo do PROPRIO usuario (postman login).
#      Este script nunca le, pede ou guarda senha/chave: quem conversa com voce e o CLI do Postman.
#   2) newman via npx (Node instalado): roda sem conta.
#   3) nenhum dos dois: roda so o JUnit e avisa.
param(
    [switch]$SemPostman,
    [int]$Porta = 8080
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')
$colecao = 'postman/api-tarefas.postman_collection.json'
$base = "http://127.0.0.1:$Porta"

function Titulo($t) { Write-Host ""; Write-Host "==== $t ====" -ForegroundColor Cyan }

function ApiNoAr {
    try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 2 "$base/v3/api-docs/v1" | Out-Null; return $true }
    catch { return $false }
}

# ---------- 1) JUnit ----------
Titulo '1/2 Testes JUnit (mvnw verify)'
& .\mvnw.cmd -B -q verify
if ($LASTEXITCODE -ne 0) { Write-Host 'JUnit FALHOU' -ForegroundColor Red; exit $LASTEXITCODE }
Write-Host 'JUnit OK' -ForegroundColor Green

if ($SemPostman) { Write-Host 'Colecao Postman pulada (-SemPostman).'; exit 0 }

# ---------- 2) deteccao das ferramentas ----------
Titulo '2/2 Colecao Postman'
$app = @("$env:LOCALAPPDATA\Postman\Postman.exe", "$env:ProgramFiles\Postman\Postman.exe") +
    @(Get-ChildItem "$env:LOCALAPPDATA\Postman\app-*\Postman.exe" -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }) |
    Where-Object { Test-Path $_ } | Select-Object -First 1
$cli = Get-Command postman -ErrorAction SilentlyContinue
$npx = Get-Command npx -ErrorAction SilentlyContinue
if ($app) { Write-Host "Postman app: $app" } else { Write-Host 'Postman app: nao encontrado' }
if ($cli) { Write-Host "Postman CLI: $($cli.Source)" } else { Write-Host 'Postman CLI: nao encontrado' }

if (-not $cli -and -not $npx) {
    Write-Host 'Nem Postman CLI nem Node/npx encontrados: rodei so o JUnit.' -ForegroundColor Yellow
    Write-Host 'Para a colecao: instale o Postman CLI (https://learning.postman.com/docs/postman-cli/postman-cli-installation/) ou o Node.js.'
    exit 0
}

# ---------- sobe a API ----------
$jar = Get-ChildItem target\api-tarefas-*.jar | Where-Object { $_.Name -notlike '*original*' } | Select-Object -First 1
$api = Start-Process java -ArgumentList @('-jar', $jar.FullName, "--server.port=$Porta", '--server.address=127.0.0.1') `
    -RedirectStandardOutput target\api-testes.log -RedirectStandardError target\api-testes-erro.log -PassThru -WindowStyle Hidden
try {
    $ok = $false
    for ($i = 0; $i -lt 60; $i++) { if (ApiNoAr) { $ok = $true; break }; Start-Sleep -Seconds 1 }
    if (-not $ok) { Write-Host 'API nao subiu; veja target\api-testes.log' -ForegroundColor Red; exit 1 }
    Write-Host "API no ar em $base"

    # ---------- roda a colecao ----------
    $usarCli = [bool]$cli
    if ($usarCli) {
        Write-Host ''
        Write-Host 'Postman CLI encontrado. Faca login com a SUA conta Postman.' -ForegroundColor Cyan
        Write-Host '(o proprio CLI pede a credencial; este script nao ve nem guarda nada)'
        & postman login
        if ($LASTEXITCODE -ne 0) {
            Write-Host 'Login nao concluido. Se o seu CLI pedir chave, rode:  postman login --with-api-key <SUA_CHAVE>' -ForegroundColor Yellow
            Write-Host 'Caindo para o newman...'
            $usarCli = $false
        }
    }
    if ($usarCli) {
        & postman collection run $colecao --env-var "baseUrl=$base"
    } elseif ($npx) {
        & npx --yes newman@6 run $colecao --env-var "baseUrl=$base" --reporters cli
    } else {
        Write-Host 'Sem newman (Node) para cair: colecao nao executada.' -ForegroundColor Yellow
        exit 0
    }
    if ($LASTEXITCODE -ne 0) { Write-Host 'Colecao Postman FALHOU' -ForegroundColor Red; exit $LASTEXITCODE }
    Write-Host 'Colecao Postman OK' -ForegroundColor Green
}
finally {
    if ($api -and -not $api.HasExited) { Stop-Process -Id $api.Id -Force }
}
