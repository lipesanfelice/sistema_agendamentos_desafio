@echo off
rem Prepara o ambiente da Mini agenda de exames no Windows: Java 21, banco (Docker Desktop ou
rem PostgreSQL instalado), Node.js e as dependencias do projeto. Pode ser aberto com dois cliques.
rem Opcoes: -SomenteVerificar   -Banco docker   -Banco postgres   -Sim
rem Chama o PowerShell com -ExecutionPolicy Bypass para nao depender da politica de scripts do Windows.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\preparar-ambiente.ps1" %*
set CODIGO=%ERRORLEVEL%
rem Quando aberto com dois cliques, espera uma tecla para a janela nao fechar antes de ler o resumo.
echo %CMDCMDLINE% | find /i "%~nx0" >nul && pause
exit /b %CODIGO%
