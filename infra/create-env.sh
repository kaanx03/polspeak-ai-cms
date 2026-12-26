#!/bin/sh
# Creates .env from .env.example and fills empty entries with random secrets.
# Entries that already have a value are kept, so it can be repeated. The settings of the AI
# provider stay empty, because they are chosen by hand.
set -eu
cd "$(dirname "$0")/.."
umask 077
touch .env

while IFS= read -r line; do
  case $line in [A-Z]*=*) ;; *) continue ;; esac
  key=${line%%=*}
  value=${line#*=}
  if grep -q "^$key=." .env; then continue; fi
  case $key in OPENROUTER_*) if grep -q "^$key=" .env; then continue; fi ;; esac
  if [ -z "$value" ]; then
    case $key in
      JWT_PRIVATE_KEY)
        value=$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null |
          openssl pkcs8 -topk8 -nocrypt -outform DER | openssl base64 -A) ;;
      OPENROUTER_*) ;;
      *) value=$(openssl rand -hex 16) ;;
    esac
  fi
  others=$(grep -v "^$key=" .env || true)
  printf '%s\n%s=%s\n' "$others" "$key" "$value" | sed '/^$/d' > .env
  echo "Added $key"
done < .env.example
