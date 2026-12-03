<#
.SYNOPSIS
    Liga tudo para testar a Mini agenda de exames no Windows: banco, API e tela.

.DESCRIPTION
    1. Roda o preparar-ambiente.ps1: verifica e instala o que faltar, cria o usuário e os bancos se ainda não
       existirem (ou sobe o container, com Docker) e baixa as dependências do projeto.
    2. Abre a API (porta 8080) e a tela (porta 4200), cada uma na sua janela, com os logs visíveis.
       Se algo já estiver rodando numa dessas portas, usa o que está rodando.
    3. Espera as duas responderem e abre o navegador na tela e no Swagger.
    Para desligar: feche as janelas da API e da tela. Com Docker, o banco continua rodando (docker compose stop).

.PARAMETER Banco
    "docker" ou "postgres". Repassado ao preparar-ambiente.ps1; se omitido, ele detecta ou pergunta.

.PARAMETER Sim
    Responde "sim" a todas as perguntas de instalação.

.PARAMETER SemTela
    Liga só o banco e a API.
#>
[CmdletBinding()]
param(
    [ValidateSet('docker', 'postgres')]
    [string] $Banco,
    [switch] $Sim,
    [switch] $SemTela
)

$ErrorActionPreference = 'Continue'
$Raiz = Split-Path -Parent $PSScriptRoot

function Escrever-Titulo([string] $texto) {
    Write-Host ''
    Write-Host "== $texto" -ForegroundColor Cyan
}

function Testar-Porta([int] $porta) {
    $cliente = New-Object System.Net.Sockets.TcpClient
    try {
        return ($cliente.ConnectAsync('127.0.0.1', $porta).Wait(1500) -and $cliente.Connected)
    } catch {
        return $false
    } finally {
        $cliente.Dispose()
    }
}

# Espera a URL responder com sucesso (2xx) por até $segundos.
function Esperar-Url([string] $url, [int] $segundos) {
    for ($i = 0; $i -lt $segundos; $i += 2) {
        try {
            Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2 | Out-Null
            return $true
        } catch {
            Start-Sleep -Seconds 2
        }
    }
    return $false
}

# Abre uma janela nova do PowerShell, com título, rodando o comando na pasta indicada.
# Os logs ficam visíveis nela; fechar a janela desliga o que estiver rodando.
function Abrir-Janela([string] $titulo, [string] $pasta, [string] $comando) {
    $script = "`$Host.UI.RawUI.WindowTitle = '$titulo'; Set-Location -LiteralPath '$pasta'; $comando"
    Start-Process powershell -ArgumentList "-NoExit -NoProfile -Command `"$script`""
}

# ------------------------------------------------------------------------------------------------
# 1. Ambiente: Java, banco (cria o usuário e os bancos se precisar), Node.js e dependências
# ------------------------------------------------------------------------------------------------

$opcoes = @{}
if ($Banco) { $opcoes['Banco'] = $Banco }
if ($Sim) { $opcoes['Sim'] = $true }
& (Join-Path $PSScriptRoot 'preparar-ambiente.ps1') @opcoes
if ($LASTEXITCODE -ne 0) {
    Write-Host ''
    Write-Host 'O ambiente não está pronto (veja o resumo acima). Resolva os itens pendentes e rode de novo.' -ForegroundColor Yellow
    exit 1
}

$temTela = (-not $SemTela) -and (Test-Path (Join-Path $Raiz 'frontend\node_modules\@angular\core'))

# ------------------------------------------------------------------------------------------------
# 2. API (porta 8080)
# ------------------------------------------------------------------------------------------------

Escrever-Titulo 'API (porta 8080)'
if (Testar-Porta 8080) {
    Write-Host '  Já há algo rodando na porta 8080: vou usar o que está rodando.'
} else {
    Write-Host '  Abrindo a API numa janela nova (feche essa janela para desligar a API)...'
    Abrir-Janela 'Agenda de exames - API (feche para desligar)' $Raiz '.\mvnw.cmd spring-boot:run'
}
Write-Host '  Esperando a API responder (até 3 minutos na primeira vez)...'
if (-not (Esperar-Url 'http://localhost:8080/v3/api-docs' 180)) {
    Write-Host '  A API não respondeu. Veja os erros na janela da API.' -ForegroundColor Yellow
    exit 1
}
Write-Host '  [OK] API no ar: http://localhost:8080' -ForegroundColor Green

# ------------------------------------------------------------------------------------------------
# 3. Tela (porta 4200)
# ------------------------------------------------------------------------------------------------

if ($temTela) {
    Escrever-Titulo 'Tela (porta 4200)'
    if (Testar-Porta 4200) {
        Write-Host '  Já há algo rodando na porta 4200: vou usar o que está rodando.'
    } else {
        Write-Host '  Abrindo a tela numa janela nova (feche essa janela para desligar a tela)...'
        # npm.cmd, e não npm: não depende da política de execução de scripts do PowerShell.
        Abrir-Janela 'Agenda de exames - Tela (feche para desligar)' (Join-Path $Raiz 'frontend') 'npm.cmd start'
    }
    Write-Host '  Esperando a tela responder...'
    if (Esperar-Url 'http://localhost:4200' 180) {
        Write-Host '  [OK] Tela no ar: http://localhost:4200' -ForegroundColor Green
    } else {
        Write-Host '  A tela não respondeu. Veja os erros na janela da tela.' -ForegroundColor Yellow
        $temTela = $false
    }
} elseif (-not $SemTela) {
    Write-Host ''
    Write-Host '  A tela não será aberta: falta o Node.js ou as dependências da tela.' -ForegroundColor Yellow
}

# ------------------------------------------------------------------------------------------------
# 4. Navegador
# ------------------------------------------------------------------------------------------------

Escrever-Titulo 'Pronto'
if ($temTela) {
    Write-Host '  Tela:    http://localhost:4200  (clique em "Ver dia de exemplo (10/12/2027)")'
    Start-Process 'http://localhost:4200'
}
Write-Host '  Swagger: http://localhost:8080/swagger-ui.html'
Start-Process 'http://localhost:8080/swagger-ui.html'
Write-Host ''
Write-Host '  Para desligar: feche as janelas da API e da tela.'
Write-Host '  Com Docker, o banco continua rodando; para pará-lo: docker compose stop'
exit 0
