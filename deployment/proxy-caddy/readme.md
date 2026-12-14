Balanceador estático con Caddy
Validar la configuracion: 
./caddy validate --config Caddyfile

Ejecutar
./caddy run --config Caddyfile
sudo ./caddy_linux_amd64 run --config /home/labcom/IdeaProjects/distribuida/programacion-distribuida/code/prog-distribuida/deployment/proxy-caddy/Caddyfile 


chmod +x caddy_linux_amd64

./caddy_linux_amd64 --version
v2.11.9 h1:bhZtcRKQOq0fuLvEgCdPYvUxXyGn9kzjG4lh2332DTE=

examen jueves 10 7am, taller el miercoles 9 9am

Balanceador dinámico con traefik
https://github.com/traefik/traefik/releases
traefik_v3.8.0_linux_amd64.tar.gz
./traefik version

sudo ./traefik -api.insecure=true

