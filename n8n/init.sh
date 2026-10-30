#!/bin/sh
# Antes de arrancar n8n importa la credencial de OpenAI y el workflow de difusion de hitos,
# asi cualquiera que levante el compose lo tiene listo sin entrar a la interfaz.
# El workflow se reimporta en cada arranque: los cambios hechos desde la interfaz se pisan con el del repo.

if [ -n "$OPENAI_API_KEY" ]; then
  cat > /tmp/credencial-openai.json <<EOF
[{"id":"LVTQggoZgJZ9sum7","name":"OpenAI account","type":"openAiApi","data":{"apiKey":"$OPENAI_API_KEY","url":"https://api.openai.com/v1"}}]
EOF
  n8n import:credentials --input=/tmp/credencial-openai.json
  rm -f /tmp/credencial-openai.json
else
  echo "OPENAI_API_KEY vacia: se usa la credencial de OpenAI que ya tenga n8n."
fi

n8n import:workflow --input=/init/workflow.json
n8n publish:workflow --id=FxaofA7qY31MKiPy

exec /docker-entrypoint.sh "$@"
