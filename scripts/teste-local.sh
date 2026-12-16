#!/usr/bin/env bash
# Teste completo local: sobe o banco, a API (com o teste-local.env), o site pronto e o endereço público
# (Tailscale Funnel), e mantém o Mac acordado. Control + C para tudo de uma vez.
# Passo a passo e configuração: docs/teste-completo-local.md
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
ARQUIVO="$RAIZ/teste-local.env"
LOGS="$RAIZ/dados/logs"
TAILSCALE=/Applications/Tailscale.app/Contents/MacOS/Tailscale
cd "$RAIZ"

falhar() { echo "❌ $*" >&2; exit 1; }
porta_ocupada() { lsof -nP -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1; }

# --- Conferências antes de começar ---
[ -f "$ARQUIVO" ] || falhar "Falta o teste-local.env. Copie o exemplo: cp teste-local.env.exemplo teste-local.env (e preencha)."
docker info >/dev/null 2>&1 || falhar "O Docker não está rodando. Abra o Docker Desktop e tente de novo."
[ -x "$TAILSCALE" ] || falhar "O Tailscale não está instalado: brew install --cask tailscale-app"
for porta in 8080 4173; do
	porta_ocupada "$porta" && falhar "A porta $porta já está em uso (outra API ou site rodando). Pare o outro antes."
done

# Lê o arquivo linha a linha, sem o shell interpretar os valores (o remetente tem < >).
while IFS= read -r linha || [ -n "$linha" ]; do
	case "$linha" in ''|'#'*) ;; *) export "$linha" ;; esac
done < "$ARQUIVO"
[ -n "${CONDOMIX_ENDERECO_DO_APP:-}" ] || falhar "Preencha CONDOMIX_ENDERECO_DO_APP no teste-local.env."

mkdir -p "$LOGS"
filhos=() # compatível com o bash 3.2 do macOS
encerrar() {
	echo
	echo "Parando tudo..."
	for pid in ${filhos[@]+"${filhos[@]}"}; do kill "$pid" 2>/dev/null || true; done
	# O Maven e o npm abrem processos filhos (o Java e o Vite): fecha quem ficou ouvindo nas portas.
	for porta in 8080 4173; do lsof -ti tcp:"$porta" -sTCP:LISTEN | xargs kill 2>/dev/null || true; done
	wait 2>/dev/null || true
	echo "Pronto: o endereço público saiu do ar."
}
trap encerrar EXIT
trap 'exit 130' INT TERM

esperar() { # esperar <nome> <url> <segundos>
	local n=0
	until curl -s -o /dev/null "$2"; do
		sleep 2; n=$((n + 2))
		if [ "$n" -ge "$3" ]; then falhar "$1 não respondeu em $3 segundos. Veja o log em dados/logs."; fi
	done
}

# --- Mac acordado enquanto o script roda ---
caffeinate -di -w $$ &
filhos+=($!)

echo "1/4 Banco e Mailpit (Docker)..."
docker compose up -d >/dev/null

echo "2/4 API (log em dados/logs/api.log)..."
./mvnw -q spring-boot:run >"$LOGS/api.log" 2>&1 &
filhos+=($!)

echo "3/4 Site pronto (log em dados/logs/site.log)..."
(cd frontend && npm run teste:tunel) >"$LOGS/site.log" 2>&1 &
filhos+=($!)

esperar "A API" http://localhost:8080/actuator/health 240
esperar "O site" http://127.0.0.1:4173/ 240

echo "4/4 Endereço público (Tailscale Funnel; log em dados/logs/funnel.log)..."
"$TAILSCALE" funnel 4173 >"$LOGS/funnel.log" 2>&1 &
funnel=$!
filhos+=("$funnel")
sleep 3
aviso_do_funnel=""
if ! kill -0 "$funnel" 2>/dev/null; then
	if grep -q "already exists" "$LOGS/funnel.log"; then
		# Outro Funnel já está aberto (ex.: noutra janela do Terminal): ele continua publicando a porta 4173.
		aviso_do_funnel="   Atenção: o endereço vem do Funnel aberto noutra janela do Terminal. Se fechá-la, ele sai do ar."
	else
		falhar "O Funnel não abriu. Veja dados/logs/funnel.log (o Tailscale está conectado?)."
	fi
fi

cat <<FIM

✅ Tudo no ar: $CONDOMIX_ENDERECO_DO_APP
   WhatsApp: ${CONDOMIX_WHATSAPP_PROVEDOR:-desligado}   E-mail: ${SPRING_MAIL_HOST:-Mailpit (localhost:8025)}
$aviso_do_funnel

   Deixe esta janela aberta e o Mac com a tampa aberta. Control + C para tirar tudo do ar.
FIM
wait
