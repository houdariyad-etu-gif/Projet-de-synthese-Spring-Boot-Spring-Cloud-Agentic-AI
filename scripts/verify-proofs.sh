#!/usr/bin/env bash
# Verifie les refus d'acces (scenarios 5, 6, 7) : un client n'accede ni aux demandes
# d'un autre client, ni au tableau de bord, ni a l'audit, ni a la liste globale.
# Usage : bash scripts/verify-proofs.sh (services lances)
KC="${KEYCLOAK_URL:-http://localhost:8081}"
API="${API_URL:-http://localhost:9999}"
REF="${1:-CR-SCS577BJ}"

tok() {
  curl -s -X POST "$KC/realms/ebank/protocol/openid-connect/token" \
    -d "grant_type=password&client_id=ebank-angular&username=$1&password=$2" \
    | python -c "import sys,json;print(json.load(sys.stdin).get('access_token',''))"
}
check() {
  code=$(curl -s -o /dev/null -w "%{http_code}" -H "Authorization: Bearer $1" "$2")
  printf "%-52s -> HTTP %s\n" "$3" "$code"
}

HO=$(tok houda ebank123)
IK=$(tok ikhlass ebank123)
echo "Client ikhlass (customerId 2) tente d'acceder aux donnees de houda (customerId 1) :"
check "$IK" "$API/credits/$REF"       "GET /credits/$REF (demande de houda)"
check "$IK" "$API/credits"           "GET /credits (liste globale, ADVISOR)"
check "$IK" "$API/credits/dashboard" "GET /credits/dashboard (ADVISOR)"
check "$IK" "$API/audit/$REF"        "GET /audit/$REF (ADVISOR)"
echo
echo "Isolation : GET /credits/my pour chaque client"
printf "houda   : %s\n" "$(curl -s -H "Authorization: Bearer $HO" "$API/credits/my")"
printf "ikhlass : %s\n" "$(curl -s -H "Authorization: Bearer $IK" "$API/credits/my")"
