#!/bin/bash
# Run from the backend directory. Values stay on this computer.
set -eu
umask 077
cd "$(dirname "$0")"
if [ -e .env ] && grep -Eq '^GOOGLE_(CLIENT_ID|CLIENT_SECRET|TOKEN_KEY|REDIRECT_URI)=' .env; then
  echo 'Google settings already exist in backend/.env. Edit them there instead.'
  exit 1
fi
read -rp 'Google web client ID: ' client
read -rsp 'Google client secret (hidden): ' secret
echo
[[ "$client" == *.apps.googleusercontent.com && -n "$secret" ]] || { echo "Missing client credentials."; exit 1; }
tokenkey=$(openssl rand -hex 32)
printf '\nGOOGLE_CLIENT_ID=%s\nGOOGLE_CLIENT_SECRET=%s\nGOOGLE_REDIRECT_URI=http://127.0.0.1:5173/api/google/callback\nGOOGLE_TOKEN_KEY=%s\n' "$client" "$secret" "$tokenkey" >> .env
chmod 600 .env
echo 'Local Google settings saved. Restart Spring Boot.'
