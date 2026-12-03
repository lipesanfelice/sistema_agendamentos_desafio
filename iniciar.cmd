@echo off
rem Liga tudo para testar a Mini agenda de exames no Windows: banco, API (porta 8080) e tela (porta 4200),
rem e abre o navegador. Pode ser aberto com dois cliques. Opcoes: -Banco docker  -Banco postgres  -Sim  -SemTela
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\iniciar.ps1" %*
set CODIGO=%ERRORLEVEL%
echo %CMDCMDLINE% | find /i "%~nx0" >nul && pause
exit /b %CODIGO%
