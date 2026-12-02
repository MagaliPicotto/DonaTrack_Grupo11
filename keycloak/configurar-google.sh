#!/bin/bash
# Configura en Keycloak el inicio de sesión con Google. Lo corre el servicio keycloak-config del compose en cada
# arranque, cuando Keycloak ya está sano. Es idempotente: se puede correr las veces que haga falta.
#
# Se hace con la API de administración (kcadm.sh) y no en donatrack-realm.json porque Keycloak importa el realm solo
# la primera vez: en las bases que ya existen, los cambios del JSON no se aplicarían.
#
#   1. Cliente donatrack-app: habilita el flujo con código y anota la dirección de vuelta del front.
#   2. Flujo "primer-ingreso-google": si no hay usuario con ese email lo crea (sin rol: completa su registro en el
#      front); si ya hay uno, vincula su Google a esa cuenta sin preguntar (Google ya verificó el email).
#   3. Proveedor "google" con el id y el secreto del .env.
#
# Sin GOOGLE_CLIENT_ID y GOOGLE_CLIENT_SECRET hace solo el paso 1 y el botón de Google avisa que no está disponible.
set -euo pipefail

KC=/opt/keycloak/bin/kcadm.sh
REALM=donatrack
FLUJO=primer-ingreso-google
VUELTA="${FRONT_URL:-http://localhost:8085}/login/google/vuelta"

$KC config credentials --server http://keycloak:8080 --realm master \
    --user "${KC_ADMIN_USER:-admin}" --password "${KC_ADMIN_PASS:-admin}"

# 1. Cliente con el que autenticación inicia las sesiones.
ID_CLIENTE=$($KC get clients -r $REALM -q clientId=donatrack-app --fields id --format csv --noquotes)
$KC update "clients/$ID_CLIENTE" -r $REALM -s standardFlowEnabled=true -s "redirectUris=[\"$VUELTA\"]"
echo "Cliente donatrack-app: vuelta a $VUELTA"

if [ -z "${GOOGLE_CLIENT_ID:-}" ] || [ -z "${GOOGLE_CLIENT_SECRET:-}" ]; then
    echo "GOOGLE_CLIENT_ID o GOOGLE_CLIENT_SECRET vacíos: no se configura Google."
    exit 0
fi

# 2. Flujo del primer ingreso con Google.
if ! $KC get authentication/flows -r $REALM --fields alias --format csv --noquotes | grep -qx "$FLUJO"; then
    $KC create authentication/flows -r $REALM -s alias=$FLUJO -s providerId=basic-flow -s topLevel=true \
        -s builtIn=false -s "description=Primer ingreso con Google: crea el usuario o lo vincula a la cuenta con el mismo email"
    $KC create "authentication/flows/$FLUJO/executions/execution" -r $REALM -s provider=idp-create-user-if-unique
    $KC create "authentication/flows/$FLUJO/executions/execution" -r $REALM -s provider=idp-auto-link
    # Se crean deshabilitados: los dos pasan a ALTERNATIVE (el primero que corresponda), sin cambiar su orden.
    $KC get "authentication/flows/$FLUJO/executions" -r $REALM --fields id,priority --format csv --noquotes |
        while IFS=, read -r id prioridad; do
            $KC update "authentication/flows/$FLUJO/executions" -r $REALM \
                -b "{\"id\":\"$id\",\"requirement\":\"ALTERNATIVE\",\"priority\":${prioridad:-0}}"
        done
    echo "Flujo $FLUJO creado"
fi

# 3. Proveedor Google.
if $KC get identity-provider/instances/google -r $REALM >/dev/null 2>&1; then
    OPERACION=update
    RUTA=identity-provider/instances/google
else
    OPERACION=create
    RUTA=identity-provider/instances
fi
$KC $OPERACION $RUTA -r $REALM \
    -s alias=google -s providerId=google -s enabled=true -s trustEmail=true \
    -s firstBrokerLoginFlowAlias=$FLUJO \
    -s "config.clientId=$GOOGLE_CLIENT_ID" -s "config.clientSecret=$GOOGLE_CLIENT_SECRET" \
    -s config.syncMode=IMPORT -s "config.defaultScope=openid email profile"
echo "Proveedor google configurado"
