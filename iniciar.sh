#!/usr/bin/env bash
# Liga tudo para testar a Mini agenda de exames no Mac ou no Linux: banco, API (porta 8080) e tela (porta 4200).
# 1. Roda o preparar-ambiente.sh (verifica as versões, sobe o banco com o Docker e baixa as dependências).
# 2. Sobe a API e a tela em segundo plano, com os logs em logs/api.log e logs/tela.log.
# 3. Espera as duas responderem e mostra os endereços. Ctrl+C desliga a API e a tela.
#
# Uso: ./iniciar.sh            (banco, API e tela)
#      ./iniciar.sh --sem-tela (só banco e API)
set -u
cd "$(dirname "$0")"
SEM_TELA=false
[ "${1:-}" = "--sem-tela" ] && SEM_TELA=true

./preparar-ambiente.sh || { echo; echo "O ambiente não está pronto (veja acima). Resolva os itens pendentes e rode de novo."; exit 1; }

mkdir -p logs
porta_aberta() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }
esperar() { for _ in $(seq 1 90); do curl -sf -o /dev/null "$1" && return 0; sleep 2; done; return 1; }

# Cada processo em segundo plano fica no seu próprio grupo (set -m), para o Ctrl+C desligar também
# os processos filhos (o Maven inicia a API num processo separado; o npm inicia o servidor do Angular).
set -m
GRUPOS=()
desligar() {
  echo; echo "Desligando a API e a tela..."
  for g in "${GRUPOS[@]}"; do kill -TERM -- "-$g" 2>/dev/null; done
  wait 2>/dev/null
  echo "Desligado. (Com Docker, o banco continua rodando; para pará-lo: docker compose stop)"
  exit 0
}
trap desligar INT TERM

printf '\n== API (porta 8080)\n'
if porta_aberta 8080; then echo "  Já há algo rodando na porta 8080: vou usar o que está rodando."
else ./mvnw -q spring-boot:run > logs/api.log 2>&1 & GRUPOS+=($!); echo "  Subindo a API (log em logs/api.log)..."; fi
if esperar http://localhost:8080/v3/api-docs; then echo "  [OK] API no ar: http://localhost:8080"
else echo "  A API não respondeu. Veja logs/api.log."; desligar; fi

TELA_OK=false
if ! $SEM_TELA && [ -d frontend/node_modules/@angular/core ]; then
  printf '\n== Tela (porta 4200)\n'
  if porta_aberta 4200; then echo "  Já há algo rodando na porta 4200: vou usar o que está rodando."
  else (cd frontend && exec npm start) > logs/tela.log 2>&1 & GRUPOS+=($!); echo "  Subindo a tela (log em logs/tela.log)..."; fi
  if esperar http://localhost:4200; then echo "  [OK] Tela no ar: http://localhost:4200"; TELA_OK=true
  else echo "  A tela não respondeu. Veja logs/tela.log."; fi
fi

printf '\n== Pronto\n'
$TELA_OK && echo "  Tela:    http://localhost:4200  (clique em \"Ver dia de exemplo (10/12/2027)\")"
echo "  Swagger: http://localhost:8080/swagger-ui.html"
echo
if [ ${#GRUPOS[@]} -eq 0 ]; then echo "  Tudo já estava rodando."; exit 0; fi
echo "  Ctrl+C desliga a API e a tela."
wait
