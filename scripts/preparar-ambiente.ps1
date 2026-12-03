<#
.SYNOPSIS
    Prepara o Windows para rodar a Mini agenda de exames.

.DESCRIPTION
    1. Verifica o Java 21+ (obrigatório), o banco (Docker Desktop ou PostgreSQL instalado) e o Node.js (só para a tela).
    2. Instala pelo winget o que faltar, pedindo confirmação antes de cada instalação.
    3. Prepara o banco: sobe o container (Docker) ou cria o usuário e os bancos (PostgreSQL instalado).
    4. Baixa as dependências do projeto (Maven e npm) e compila o backend.
    No fim, mostra um resumo com o que está pronto e o que ficou pendente.

.PARAMETER SomenteVerificar
    Só confere o ambiente: não instala, não cria nada e não baixa dependências.

.PARAMETER Banco
    "docker" (Docker Desktop) ou "postgres" (PostgreSQL instalado no Windows). Se omitido, o script detecta ou pergunta.

.PARAMETER Sim
    Responde "sim" a todas as perguntas de instalação.

.EXAMPLE
    .\preparar-ambiente.cmd
    .\preparar-ambiente.cmd -SomenteVerificar
    .\preparar-ambiente.cmd -Banco postgres
#>
[CmdletBinding()]
param(
    [switch] $SomenteVerificar,
    [ValidateSet('docker', 'postgres')]
    [string] $Banco,
    [switch] $Sim
)

# Continue (e não Stop): no PowerShell 5.1, a saída de erro de programas externos (ex.: "java -version")
# seria tratada como exceção. Os erros são verificados um a um pelo código de saída.
$ErrorActionPreference = 'Continue'
$Raiz = Split-Path -Parent $PSScriptRoot
$Resumo = New-Object System.Collections.Generic.List[object]

# ------------------------------------------------------------------------------------------------
# Funções de apoio
# ------------------------------------------------------------------------------------------------

function Escrever-Titulo([string] $texto) {
    Write-Host ''
    Write-Host "== $texto" -ForegroundColor Cyan
}

function Registrar([string] $item, [bool] $ok, [string] $detalhe) {
    $situacao = if ($ok) { 'OK' } else { 'PENDENTE' }
    $cor = if ($ok) { 'Green' } else { 'Yellow' }
    Write-Host "  [$situacao] $detalhe" -ForegroundColor $cor
    $Resumo.Add([pscustomobject]@{ Item = $item; Situacao = $situacao; Detalhe = $detalhe })
}

# Roda um programa externo e devolve o código de saída e o texto (saída normal e de erro juntas).
function Executar([string] $programa, [string[]] $argumentos) {
    if (-not (Get-Command $programa -ErrorAction SilentlyContinue)) {
        return @{ Codigo = -1; Saida = '' }
    }
    $saida = & $programa @argumentos 2>&1 | ForEach-Object { "$_" }
    return @{ Codigo = $LASTEXITCODE; Saida = ($saida -join "`n") }
}

# Programas recém-instalados só entram no PATH de terminais novos; isto recarrega o PATH neste terminal.
function Atualizar-Path {
    $env:Path = [Environment]::GetEnvironmentVariable('Path', 'Machine') + ';' +
                [Environment]::GetEnvironmentVariable('Path', 'User')
}

function Perguntar([string] $pergunta) {
    if ($Sim) { return $true }
    $resposta = Read-Host "  $pergunta (S/N)"
    return ($resposta -match '^[sSyY]')
}

# Instala um pacote pelo winget, depois de pedir confirmação. Devolve $true se tentou instalar.
function Instalar([string] $nome, [string] $idWinget, [string[]] $extras = @()) {
    if ($SomenteVerificar) {
        Write-Host "  Para instalar: winget install --id $idWinget -e $($extras -join ' ')" -ForegroundColor Gray
        return $false
    }
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        Write-Host "  O winget não está disponível neste Windows. Instale $nome manualmente (veja o README)." -ForegroundColor Yellow
        return $false
    }
    if (-not (Perguntar "Instalar $nome agora pelo winget?")) {
        return $false
    }
    $argumentos = @('install', '--id', $idWinget, '-e', '--accept-package-agreements', '--accept-source-agreements') + $extras
    # Out-Host: a saída do winget vai para a tela e não vira parte do valor devolvido pela função.
    & winget @argumentos | Out-Host
    Atualizar-Path
    return $true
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

# Major do Java no PATH ("21.0.5" -> 21; Java 8 aparece como "1.8" -> 1). $null se não houver Java.
function Obter-VersaoJava([string] $executavel = 'java') {
    $r = Executar $executavel @('-version')
    if ($r.Codigo -ne 0 -or $r.Saida -notmatch 'version "(\d+)') { return $null }
    return [int]$Matches[1]
}

function Obter-VersaoNode {
    $r = Executar 'node' @('-v')
    if ($r.Codigo -ne 0 -or $r.Saida -notmatch 'v(\d+)\.(\d+)\.(\d+)') { return $null }
    return [version]"$($Matches[1]).$($Matches[2]).$($Matches[3])"
}

# Versões aceitas pelo Angular 21: ^20.19.0 || ^22.12.0 || >=24.0.0
function NodeCompativel([version] $v) {
    return (($v.Major -eq 20 -and $v -ge [version]'20.19.0') -or
            ($v.Major -eq 22 -and $v -ge [version]'22.12.0') -or
            ($v.Major -ge 24))
}

function VirtualizacaoLigada {
    try {
        if ((Get-CimInstance Win32_ComputerSystem).HypervisorPresent) { return $true }
        return [bool](Get-CimInstance Win32_Processor | Select-Object -First 1).VirtualizationFirmwareEnabled
    } catch {
        return $null
    }
}

function DockerNoAr {
    return ((Executar 'docker' @('info')).Codigo -eq 0)
}

function Encontrar-Psql {
    $comando = Get-Command psql -ErrorAction SilentlyContinue
    if ($comando) { return $comando.Source }
    $candidatos = Get-ChildItem "$env:ProgramFiles\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object { [int]$_.Directory.Parent.Name } -Descending
    if ($candidatos) { return ($candidatos | Select-Object -First 1).FullName }
    return $null
}

# Roda uma consulta no psql como $usuario, com a senha numa variável de ambiente (não aparece na tela).
function Consultar([string] $psql, [string] $usuario, [string] $senha, [string] $banco, [string] $sql) {
    $env:PGPASSWORD = $senha
    try {
        return Executar $psql @('-h', 'localhost', '-p', '5432', '-U', $usuario, '-d', $banco, '-tAc', $sql)
    } finally {
        Remove-Item Env:\PGPASSWORD -ErrorAction SilentlyContinue
    }
}

# ------------------------------------------------------------------------------------------------
# 1. Java 21+
# ------------------------------------------------------------------------------------------------

function Verificar-Java {
    Escrever-Titulo 'Java 21 ou superior (obrigatório)'
    $versao = Obter-VersaoJava
    if ($null -eq $versao -or $versao -lt 21) {
        if ($null -eq $versao) { Write-Host '  Java não encontrado.' }
        else { Write-Host "  Java $versao encontrado, mas o projeto precisa do 21 ou superior." }
        if (Instalar 'o JDK 21 (Eclipse Temurin)' 'EclipseAdoptium.Temurin.21.JDK') { $versao = Obter-VersaoJava }
    }
    $ok = ($null -ne $versao -and $versao -ge 21)
    $detalhe = if ($ok) { "Java $versao" } elseif ($null -eq $versao) { 'Java não encontrado' } else { "Java $versao (precisa do 21+)" }
    Registrar 'Java' $ok $detalhe

    # O mvnw.cmd usa o JAVA_HOME, se existir, antes do Java do PATH.
    if ($env:JAVA_HOME) {
        $versaoHome = Obter-VersaoJava (Join-Path $env:JAVA_HOME 'bin\java.exe')
        if ($null -eq $versaoHome -or $versaoHome -lt 21) {
            Registrar 'JAVA_HOME' $false "JAVA_HOME aponta para um Java antigo ou inválido ($env:JAVA_HOME). Ajuste-o para o JDK 21 ou apague a variável."
            $ok = $false
        }
    }
    return $ok
}

# ------------------------------------------------------------------------------------------------
# 2. Banco de dados
# ------------------------------------------------------------------------------------------------

function Escolher-Banco {
    if ($Banco) { return $Banco }
    if (DockerNoAr) { return 'docker' }
    if (Get-Service -Name 'postgresql*' -ErrorAction SilentlyContinue) { return 'postgres' }
    # Docker instalado mas parado só é uma boa escolha se a virtualização não estiver desligada.
    if ((Get-Command docker -ErrorAction SilentlyContinue) -and (VirtualizacaoLigada) -ne $false) { return 'docker' }

    Write-Host '  Nenhum banco encontrado. Há duas opções:'
    Write-Host '    [D] Docker Desktop: sobe o PostgreSQL num container (exige virtualização ligada na BIOS).'
    Write-Host '    [P] PostgreSQL instalado direto no Windows.'
    $virtualizacao = VirtualizacaoLigada
    if ($virtualizacao -eq $false) {
        Write-Host '  A virtualização está DESLIGADA neste computador: o Docker Desktop não vai funcionar. Use a opção P.' -ForegroundColor Yellow
    }
    if ($SomenteVerificar) { return $null }
    $resposta = Read-Host '  Qual opção? (D/P)'
    if ($resposta -match '^[dD]') { return 'docker' }
    if ($resposta -match '^[pP]') { return 'postgres' }
    return $null
}

function Preparar-Docker {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Host '  Docker não encontrado.'
        if (Instalar 'o Docker Desktop' 'Docker.DockerDesktop') {
            Write-Host '  Depois de instalar o Docker Desktop, reinicie o computador, abra o Docker Desktop e rode este script de novo.' -ForegroundColor Yellow
        }
        Registrar 'Banco (Docker)' $false 'Docker Desktop não instalado'
        return $false
    }

    if (-not (DockerNoAr)) {
        if ((VirtualizacaoLigada) -eq $false) {
            Registrar 'Banco (Docker)' $false 'A virtualização está desligada na BIOS: o Docker Desktop não roda. Ligue-a ou use -Banco postgres.'
            return $false
        }
        $app = Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe'
        if (-not $SomenteVerificar -and (Test-Path $app)) {
            Write-Host '  Abrindo o Docker Desktop e esperando o motor ficar pronto (até 2 minutos)...'
            Start-Process $app
            for ($i = 0; $i -lt 60 -and -not (DockerNoAr); $i++) { Start-Sleep -Seconds 2 }
        }
        if (-not (DockerNoAr)) {
            Registrar 'Banco (Docker)' $false 'O Docker Desktop não está rodando. Abra-o e espere o "Engine running".'
            return $false
        }
    }

    if ((Get-Service -Name 'postgresql*' -ErrorAction SilentlyContinue | Where-Object Status -eq 'Running')) {
        Write-Host '  Atenção: há um PostgreSQL instalado rodando no Windows e ele pode estar usando a porta 5432.' -ForegroundColor Yellow
    }

    if ($SomenteVerificar) {
        $estado = (& docker inspect -f '{{.State.Health.Status}}' agenda-exames-db 2>$null | Out-String).Trim()
        Registrar 'Banco (Docker)' ($estado -eq 'healthy') "Container agenda-exames-db: $(if ($estado) { $estado } else { 'não criado' })"
        return ($estado -eq 'healthy')
    }

    Write-Host '  Subindo o PostgreSQL (docker compose up -d)...'
    Push-Location $Raiz
    & docker compose up -d | Out-Host
    Pop-Location
    $estado = ''
    for ($i = 0; $i -lt 30; $i++) {
        $estado = (& docker inspect -f '{{.State.Health.Status}}' agenda-exames-db 2>$null | Out-String).Trim()
        if ($estado -eq 'healthy') { break }
        Start-Sleep -Seconds 2
    }
    Registrar 'Banco (Docker)' ($estado -eq 'healthy') "Container agenda-exames-db: $(if ($estado) { $estado } else { 'não iniciou' })"
    return ($estado -eq 'healthy')
}

function Preparar-Postgres {
    $psql = Encontrar-Psql
    if (-not $psql) {
        Write-Host '  PostgreSQL não encontrado.'
        if (Instalar 'o PostgreSQL 16 (o instalador vai pedir a senha do usuário postgres; mantenha a porta 5432)' 'PostgreSQL.PostgreSQL.16' @('--interactive')) {
            $psql = Encontrar-Psql
        }
        if (-not $psql) {
            Registrar 'Banco (PostgreSQL)' $false 'PostgreSQL não instalado'
            return $false
        }
    }
    $versao = (Executar $psql @('--version')).Saida
    Write-Host "  Encontrado: $versao"

    if (-not (Testar-Porta 5432)) {
        $servico = Get-Service -Name 'postgresql*' -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($servico -and -not $SomenteVerificar) {
            Write-Host "  Iniciando o serviço $($servico.Name)..."
            Start-Service $servico.Name -ErrorAction SilentlyContinue
            Start-Sleep -Seconds 3
        }
        if (-not (Testar-Porta 5432)) {
            Registrar 'Banco (PostgreSQL)' $false 'O PostgreSQL não está aceitando conexões na porta 5432 (o serviço está parado?)'
            return $false
        }
    }

    # O projeto conecta como agenda/agenda. Se isso já funciona nos dois bancos, não há nada a fazer.
    $prontoApp = (Consultar $psql 'agenda' 'agenda' 'agenda' 'SELECT 1').Codigo -eq 0
    $prontoTestes = (Consultar $psql 'agenda' 'agenda' 'agenda_test' 'SELECT 1').Codigo -eq 0
    if ($prontoApp -and $prontoTestes) {
        Registrar 'Banco (PostgreSQL)' $true 'Usuário agenda e bancos agenda e agenda_test prontos'
        return $true
    }
    if ($SomenteVerificar) {
        Registrar 'Banco (PostgreSQL)' $false 'Faltam o usuário agenda e/ou os bancos agenda e agenda_test'
        return $false
    }

    Write-Host '  Vou criar o usuário agenda e os bancos agenda e agenda_test.'
    $senhaSegura = Read-Host '  Senha do usuário postgres (definida na instalação do PostgreSQL)' -AsSecureString
    $ponteiro = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($senhaSegura)
    $senha = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ponteiro)
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ponteiro)

    if ((Consultar $psql 'postgres' $senha 'postgres' 'SELECT 1').Codigo -ne 0) {
        Registrar 'Banco (PostgreSQL)' $false 'Não consegui entrar como postgres (senha errada?)'
        return $false
    }
    if (-not (Consultar $psql 'postgres' $senha 'postgres' "SELECT 1 FROM pg_roles WHERE rolname = 'agenda'").Saida.Trim()) {
        Consultar $psql 'postgres' $senha 'postgres' "CREATE USER agenda WITH PASSWORD 'agenda'" | Out-Null
    }
    foreach ($nomeBanco in @('agenda', 'agenda_test')) {
        if (-not (Consultar $psql 'postgres' $senha 'postgres' "SELECT 1 FROM pg_database WHERE datname = '$nomeBanco'").Saida.Trim()) {
            Consultar $psql 'postgres' $senha 'postgres' "CREATE DATABASE $nomeBanco OWNER agenda" | Out-Null
        }
    }

    $ok = ((Consultar $psql 'agenda' 'agenda' 'agenda' 'SELECT 1').Codigo -eq 0) -and
          ((Consultar $psql 'agenda' 'agenda' 'agenda_test' 'SELECT 1').Codigo -eq 0)
    $detalhe = if ($ok) { 'Usuário agenda e bancos agenda e agenda_test prontos' } else { 'Não consegui criar o usuário agenda ou os bancos' }
    Registrar 'Banco (PostgreSQL)' $ok $detalhe
    return $ok
}

function Preparar-Banco {
    Escrever-Titulo 'Banco de dados: PostgreSQL (obrigatório)'
    $escolhido = Escolher-Banco
    if ($escolhido -eq 'docker') { return Preparar-Docker }
    if ($escolhido -eq 'postgres') { return Preparar-Postgres }
    Registrar 'Banco' $false 'Nenhum banco escolhido. Rode de novo com -Banco docker ou -Banco postgres.'
    return $false
}

# ------------------------------------------------------------------------------------------------
# 3. Node.js (só para a tela)
# ------------------------------------------------------------------------------------------------

function Verificar-Node {
    Escrever-Titulo 'Node.js (só para a tela em Angular)'
    $versao = Obter-VersaoNode
    if ($null -eq $versao -or -not (NodeCompativel $versao)) {
        if ($null -eq $versao) { Write-Host '  Node.js não encontrado.' }
        else { Write-Host "  Node.js $versao não é compatível com o Angular 21 (precisa de 20.19+, 22.12+ ou 24+)." }
        if (Instalar 'o Node.js LTS' 'OpenJS.NodeJS.LTS') { $versao = Obter-VersaoNode }
    }
    $ok = ($null -ne $versao -and (NodeCompativel $versao))
    $detalhe = if ($ok) { "Node.js $versao" } elseif ($null -eq $versao) { 'Node.js não encontrado (a tela não vai rodar; a API funciona sem ele)' } else { "Node.js $versao incompatível" }
    Registrar 'Node.js' $ok $detalhe
    return $ok
}

# ------------------------------------------------------------------------------------------------
# 4. Dependências do projeto
# ------------------------------------------------------------------------------------------------

function Preparar-Backend([bool] $javaOk) {
    Escrever-Titulo 'Dependências do backend (Maven)'
    if (-not $javaOk) { Registrar 'Backend' $false 'Pulado: falta o Java 21'; return $false }
    if ($SomenteVerificar) {
        $compilado = Test-Path (Join-Path $Raiz 'target\classes\br')
        Registrar 'Backend' $compilado $(if ($compilado) { 'Projeto já compilado' } else { 'Ainda não compilado (rode sem -SomenteVerificar)' })
        return $compilado
    }
    Write-Host '  Baixando as dependências e compilando (na primeira vez, leva alguns minutos)...'
    Push-Location $Raiz
    & (Join-Path $Raiz 'mvnw.cmd') -B -ntp -DskipTests test-compile | Out-Host
    $ok = ($LASTEXITCODE -eq 0)
    Pop-Location
    Registrar 'Backend' $ok $(if ($ok) { 'Dependências baixadas e projeto compilado' } else { 'Falha ao compilar: veja as mensagens acima' })
    return $ok
}

function Preparar-Frontend([bool] $nodeOk) {
    Escrever-Titulo 'Dependências da tela (npm)'
    if (-not $nodeOk) { Registrar 'Tela' $false 'Pulado: falta o Node.js'; return $false }
    $pasta = Join-Path $Raiz 'frontend'
    if ($SomenteVerificar) {
        $instalado = Test-Path (Join-Path $pasta 'node_modules\@angular\core')
        Registrar 'Tela' $instalado $(if ($instalado) { 'Dependências da tela instaladas' } else { 'Dependências da tela ainda não instaladas' })
        return $instalado
    }
    # O npm grava node_modules\.package-lock.json ao instalar: se ele for mais novo que o package-lock.json,
    # as dependências já estão atualizadas e o npm ci (que apaga e reinstala tudo) pode ser pulado.
    $marcador = Join-Path $pasta 'node_modules\.package-lock.json'
    $lock = Join-Path $pasta 'package-lock.json'
    if ((Test-Path $marcador) -and ((Get-Item $marcador).LastWriteTime -ge (Get-Item $lock).LastWriteTime)) {
        Registrar 'Tela' $true 'Dependências da tela já instaladas e atualizadas'
        return $true
    }
    Write-Host '  Instalando as dependências da tela (npm ci)...'
    Push-Location $pasta
    # npm.cmd, e não npm: não depende da política de execução de scripts do PowerShell.
    & npm.cmd ci --no-audit --no-fund | Out-Host
    $ok = ($LASTEXITCODE -eq 0)
    Pop-Location
    Registrar 'Tela' $ok $(if ($ok) { 'Dependências da tela instaladas' } else { 'Falha no npm ci: veja as mensagens acima' })
    return $ok
}

# ------------------------------------------------------------------------------------------------
# Execução
# ------------------------------------------------------------------------------------------------

Write-Host 'Mini agenda de exames: preparação do ambiente' -ForegroundColor Cyan
if ($SomenteVerificar) { Write-Host '(modo -SomenteVerificar: nada será instalado nem alterado)' -ForegroundColor Gray }

$javaOk = Verificar-Java
$bancoOk = Preparar-Banco
$nodeOk = Verificar-Node
$backendOk = Preparar-Backend $javaOk
$frontendOk = Preparar-Frontend $nodeOk

Escrever-Titulo 'Resumo'
$Resumo | Format-Table -AutoSize | Out-String | Write-Host

if ($javaOk -and $bancoOk -and $backendOk) {
    Write-Host 'Tudo pronto para a API. Para rodar:' -ForegroundColor Green
    Write-Host '  .\mvnw.cmd spring-boot:run      (depois abra http://localhost:8080/swagger-ui.html)'
    if ($frontendOk) {
        Write-Host 'E a tela, em outro terminal:'
        Write-Host '  cd frontend; npm.cmd start      (depois abra http://localhost:4200)'
    }
    exit 0
}
Write-Host 'Há itens pendentes (veja o resumo acima). Resolva-os e rode o script de novo.' -ForegroundColor Yellow
exit 1
