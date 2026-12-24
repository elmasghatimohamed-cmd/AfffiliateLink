#!/usr/bin/env bash
# Deploie une version d'AffiliateLink, revient a la precedente si le test de sante echoue.
# Usage : deploy.sh <tag> | deploy.sh rollback
set -euo pipefail
cd /home/mohamed/AfffiliateLink
COMPOSE="docker compose -f compose.prod.yaml"
DOMAIN="https://affiliatelink.duckdns.org"

# Sans ligne APP_TAG dans .env, la version en place est 1.0
current_tag() {
  tag=$(grep -E '^APP_TAG=' .env | cut -d= -f2 || true)
  echo "${tag:-1.0}"
}
set_tag() {
  if grep -q '^APP_TAG=' .env; then
    sed -i "s/^APP_TAG=.*/APP_TAG=$1/" .env
  else
    printf '\nAPP_TAG=%s\n' "$1" >> .env
  fi
}

healthy() {
  for i in $(seq 1 24); do   # 24 x 5 s = 2 min max
    status=$(docker inspect -f '{{.State.Health.Status}}' "$($COMPOSE ps -q app)" 2>/dev/null || echo starting)
    if [ "$status" = healthy ] && curl -fsS "$DOMAIN/actuator/health" | grep -q '"UP"'; then
      return 0
    fi
    sleep 5
  done
  return 1
}

start() {
  set_tag "$1"
  $COMPOSE pull app
  $COMPOSE up -d app
  # Nginx garde sinon l'ancienne IP du conteneur app (erreurs 502)
  $COMPOSE exec -T nginx nginx -s reload
}

if [ "${1:-}" = rollback ]; then
  TARGET=$(cat .previous_tag)
else
  TARGET="${1:?Usage: deploy.sh <tag>|rollback}"
fi
PREVIOUS=$(current_tag)

start "$TARGET"
if healthy; then
  [ "$PREVIOUS" != "$TARGET" ] && echo "$PREVIOUS" > .previous_tag
  echo "Version $TARGET en ligne."
else
  echo "Test de sante en echec, retour a $PREVIOUS." >&2
  start "$PREVIOUS"
  healthy || echo "Attention : la version $PREVIOUS ne repond pas non plus." >&2
  exit 1
fi
