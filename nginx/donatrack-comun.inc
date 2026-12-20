# Común a los tres sitios HTTPS de DonaTrack (lo incluye donatrack.conf). Va en /etc/nginx/conf.d/.

ssl_certificate     /etc/letsencrypt/live/18-227-158-232.sslip.io/fullchain.pem;
ssl_certificate_key /etc/letsencrypt/live/18-227-158-232.sslip.io/privkey.pem;
ssl_protocols TLSv1.2 TLSv1.3;
ssl_session_cache shared:SSL:10m;
ssl_session_timeout 1d;

# El navegador recuerda por un año que este sitio va solo por HTTPS.
add_header Strict-Transport-Security "max-age=31536000" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-Frame-Options "SAMEORIGIN" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;

# Fotos de donaciones de hasta 50 MB (igual que el límite de los servicios).
client_max_body_size 50m;
limit_conn conexiones 30;

# Los servicios ven el dominio, la IP real del cliente y que el pedido llegó por HTTPS.
proxy_set_header Host $host;
proxy_set_header X-Real-IP $remote_addr;
proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header X-Forwarded-Host $host;
proxy_set_header X-Forwarded-Port 443;
# Solo en /swagger/<servicio>/ (en el resto queda vacío y no se manda).
proxy_set_header X-Forwarded-Prefix $swagger_prefijo;
proxy_read_timeout 120s;
# Keycloak manda cabeceras grandes (tokens) en las respuestas.
proxy_buffer_size 128k;
proxy_buffers 4 256k;
proxy_busy_buffers_size 256k;
