#!/usr/bin/env bash
# Esteira de testes local (Linux, macOS, Git Bash no Windows).
#
#   ./scripts/testes.sh               JUnit + colecao Postman (Postman CLI ou newman, o que houver)
#   ./scripts/testes.sh --sem-postman so JUnit
#   ./scripts/testes.sh --porta 8099  usa outra porta para a API durante a colecao
#
# Ordem de preferencia para a colecao:
#   1) Postman CLI ("postman"): pede o login interativo do PROPRIO usuario (postman login).
#      Este script nunca le, pede ou guarda senha/chave: quem conversa com voce e o CLI do Postman.
#   2) newman via npx (Node instalado): roda sem conta.
#   3) nenhum dos dois: roda so o JUnit e avisa.
set -euo pipefail

cd "$(dirname "$0")/.."
PORTA=8080
SEM_POSTMAN=0
while [ $# -gt 0 ]; do
  case "$1" in
    --sem-postman) SEM_POSTMAN=1 ;;
    --porta) PORTA="$2"; shift ;;
    *) echo "opcao desconhecida: $1"; exit 2 ;;
  esac
  shift
done
COLECAO=postman/api-tarefas.postman_collection.json
BASE="http://127.0.0.1:$PORTA"

titulo() { printf '\n==== %s ====\n' "$1"; }

# ---------- 1) JUnit ----------
titulo "1/2 Testes JUnit (mvnw verify)"
./mvnw -B -q verify
echo "JUnit OK"

if [ "$SEM_POSTMAN" = 1 ]; then
  echo "Colecao Postman pulada (--sem-postman)."; exit 0
fi

# ---------- 2) deteccao das ferramentas ----------
titulo "2/2 Colecao Postman"
APP="nao encontrado"
for p in "/Applications/Postman.app" "${LOCALAPPDATA:-/nao}/Postman/Postman.exe" "${LOCALAPPDATA:-/nao}"/Postman/app-*/Postman.exe \
         "$HOME/.local/share/Postman" "/opt/Postman" "/snap/bin/postman"; do
  [ -e "$p" ] && APP="$p" && break
done
CLI=""
command -v postman >/dev/null 2>&1 && postman --version >/dev/null 2>&1 && CLI=postman
echo "Postman app: $APP"
echo "Postman CLI: ${CLI:-nao encontrado}"

if [ -z "$CLI" ] && ! command -v npx >/dev/null 2>&1; then
  echo "Nem Postman CLI nem Node/npx encontrados: rodei so o JUnit."
  echo "Para a colecao: instale o Postman CLI (https://learning.postman.com/docs/postman-cli/postman-cli-installation/) ou o Node.js."
  exit 0
fi

# ---------- sobe a API ----------
JAR=$(ls target/api-tarefas-*.jar | grep -v original | head -1)
java -jar "$JAR" --server.port="$PORTA" --server.address=127.0.0.1 > target/api-testes.log 2>&1 &
PID_API=$!
trap 'kill $PID_API 2>/dev/null || true' EXIT
for _ in $(seq 1 60); do
  curl -sf "$BASE/v3/api-docs/v1" >/dev/null 2>&1 && break
  sleep 1
done
curl -sf "$BASE/v3/api-docs/v1" >/dev/null || { echo "API nao subiu; veja target/api-testes.log"; exit 1; }
echo "API no ar em $BASE"

# ---------- roda a colecao ----------
if [ -n "$CLI" ]; then
  echo
  echo "Postman CLI encontrado. Faca login com a SUA conta Postman."
  echo "(o proprio CLI pede a credencial; este script nao ve nem guarda nada)"
  if ! postman login; then
    echo "Login nao concluido. Se o seu CLI pedir chave, rode:  postman login --with-api-key <SUA_CHAVE>"
    echo "Caindo para o newman..."
    CLI=""
  fi
fi

if [ -n "$CLI" ]; then
  postman collection run "$COLECAO" --env-var "baseUrl=$BASE"
else
  npx --yes newman@6 run "$COLECAO" --env-var "baseUrl=$BASE" --reporters cli
fi
echo "Colecao Postman OK"
