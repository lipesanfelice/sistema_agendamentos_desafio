#!/usr/bin/env bash
# Prepara o ambiente para rodar a Mini agenda de exames no Mac ou no Linux:
# verifica Java 21+, o banco (Docker ou PostgreSQL na porta 5432) e o Node.js; sobe o banco com o
# docker compose (se o Docker estiver no ar) e baixa as dependências do projeto (Maven e npm).
# Não instala programas: se faltar algum, mostra como instalar. No Windows, use preparar-ambiente.cmd.
#
# Uso: ./preparar-ambiente.sh                      (verifica e prepara)
#      ./preparar-ambiente.sh --somente-verificar  (só verifica, sem alterar nada)
set -u
cd "$(dirname "$0")"

SOMENTE_VERIFICAR=false
[ "${1:-}" = "--somente-verificar" ] && SOMENTE_VERIFICAR=true
PENDENTES=0

titulo()   { printf '\n== %s\n' "$1"; }
ok()       { printf '  [OK] %s\n' "$1"; }
pendente() { printf '  [PENDENTE] %s\n' "$1"; PENDENTES=$((PENDENTES + 1)); }
aviso()    { printf '  [AVISO] %s\n' "$1"; }

# Major do Java ("21.0.5" -> 21; Java 8 aparece como "1.8" -> 1).
versao_java() { "$1" -version 2>&1 | sed -nE 's/.*version "([0-9]+).*/\1/p' | head -1; }

echo "Mini agenda de exames: preparação do ambiente"
$SOMENTE_VERIFICAR && echo "(modo --somente-verificar: nada será alterado)"

titulo "Java 21 ou superior (obrigatório)"
JAVA_OK=false
if command -v java >/dev/null 2>&1; then
  V=$(versao_java java)
  if [ -n "$V" ] && [ "$V" -ge 21 ]; then ok "Java $V"; JAVA_OK=true
  else pendente "Java ${V:-desconhecido} encontrado; o projeto precisa do 21+ (Mac: brew install --cask temurin@21; Ubuntu: sudo apt install openjdk-21-jdk)"; fi
else
  pendente "Java não encontrado (Mac: brew install --cask temurin@21; Ubuntu: sudo apt install openjdk-21-jdk)"
fi
# O ./mvnw usa o JAVA_HOME, se existir, antes do Java do PATH.
if [ -n "${JAVA_HOME:-}" ]; then
  VH=$(versao_java "$JAVA_HOME/bin/java" 2>/dev/null)
  if [ -z "$VH" ] || [ "$VH" -lt 21 ]; then pendente "JAVA_HOME ($JAVA_HOME) aponta para um Java antigo ou inválido"; JAVA_OK=false; fi
fi

titulo "Banco de dados: PostgreSQL (obrigatório)"
BANCO_OK=false
porta_5432_aberta() { (exec 3<>/dev/tcp/127.0.0.1/5432) 2>/dev/null; }
if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  $SOMENTE_VERIFICAR || docker compose up -d
  ESTADO=""
  for _ in $(seq 1 30); do
    ESTADO=$(docker inspect -f '{{.State.Health.Status}}' agenda-exames-db 2>/dev/null)
    [ "$ESTADO" = "healthy" ] && break
    $SOMENTE_VERIFICAR && break
    sleep 2
  done
  if [ "$ESTADO" = "healthy" ]; then ok "Docker: container agenda-exames-db pronto"; BANCO_OK=true
  else pendente "Docker no ar, mas o container agenda-exames-db não está pronto (${ESTADO:-não criado}); rode sem --somente-verificar"; fi
elif porta_5432_aberta; then
  if command -v psql >/dev/null 2>&1; then
    if PGPASSWORD=agenda psql -h localhost -U agenda -d agenda -tAc 'SELECT 1' >/dev/null 2>&1 &&
       PGPASSWORD=agenda psql -h localhost -U agenda -d agenda_test -tAc 'SELECT 1' >/dev/null 2>&1; then
      ok "PostgreSQL na porta 5432 com o usuário agenda e os bancos agenda e agenda_test"; BANCO_OK=true
    else
      pendente "PostgreSQL na porta 5432, mas faltam o usuário agenda e/ou os bancos (veja o README, opção B)"
    fi
  else
    aviso "Há um serviço na porta 5432, mas sem o psql não dá para conferir o usuário agenda e os bancos"
    BANCO_OK=true
  fi
else
  pendente "Nenhum banco no ar: abra o Docker (opção A) ou instale o PostgreSQL 16 (opção B); veja o README"
fi

titulo "Node.js (só para a tela em Angular)"
NODE_OK=false
if command -v node >/dev/null 2>&1; then
  IFS=. read -r MA MI _ <<< "$(node -v | sed 's/^v//')"
  # Angular 21: ^20.19.0 || ^22.12.0 || >=24.0.0
  if [ "$MA" -ge 24 ] || { [ "$MA" -eq 22 ] && [ "$MI" -ge 12 ]; } || { [ "$MA" -eq 20 ] && [ "$MI" -ge 19 ]; }; then
    ok "Node.js $(node -v)"; NODE_OK=true
  else aviso "Node.js $(node -v) não é compatível com o Angular 21 (precisa de 20.19+, 22.12+ ou 24+)"; fi
else
  aviso "Node.js não encontrado: a tela não vai rodar (a API funciona sem ele). Instale o LTS em https://nodejs.org"
fi

titulo "Dependências do backend (Maven)"
BACKEND_OK=false
if ! $JAVA_OK; then pendente "Pulado: falta o Java 21"
elif $SOMENTE_VERIFICAR; then
  if [ -d target/classes/br ]; then ok "Projeto já compilado"; BACKEND_OK=true; else pendente "Ainda não compilado (rode sem --somente-verificar)"; fi
else
  echo "  Baixando as dependências e compilando (na primeira vez, leva alguns minutos)..."
  if ./mvnw -B -ntp -DskipTests test-compile; then ok "Dependências baixadas e projeto compilado"; BACKEND_OK=true
  else pendente "Falha ao compilar: veja as mensagens acima"; fi
fi

titulo "Dependências da tela (npm)"
if ! $NODE_OK; then aviso "Pulado: falta o Node.js"
elif $SOMENTE_VERIFICAR; then
  if [ -d frontend/node_modules/@angular/core ]; then ok "Dependências da tela instaladas"; else aviso "Dependências da tela ainda não instaladas"; fi
elif [ frontend/node_modules/.package-lock.json -nt frontend/package-lock.json ]; then
  # O npm grava esse arquivo ao instalar: se ele é mais novo que o package-lock.json, nada mudou.
  ok "Dependências da tela já instaladas e atualizadas"
else
  if (cd frontend && npm ci --no-audit --no-fund); then ok "Dependências da tela instaladas"
  else aviso "Falha no npm ci: veja as mensagens acima"; fi
fi

echo
if [ "$PENDENTES" -eq 0 ] && $BANCO_OK && $BACKEND_OK; then
  echo "Tudo pronto para a API. Para rodar: ./mvnw spring-boot:run (depois abra http://localhost:8080/swagger-ui.html)"
  $NODE_OK && echo "E a tela, em outro terminal: cd frontend && npm start (depois abra http://localhost:4200)"
  exit 0
fi
echo "Há $PENDENTES item(ns) pendente(s) (veja acima). Resolva-os e rode o script de novo."
exit 1
