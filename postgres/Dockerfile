# PostgreSQL 16 para el Compose local. La imagen oficial se actualiza y gosu
# se sustituye por su-exec de Alpine: gosu 1.20 arrastra un Go con CVE críticas.
FROM postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93
USER root
RUN apk upgrade --no-cache \
 && apk add --no-cache su-exec \
 && sed -i 's/gosu/su-exec/g' /usr/local/bin/docker-entrypoint.sh \
 && rm -f /usr/local/bin/gosu
# El proceso de PostgreSQL corre como postgres. El volumen ya queda inicializado
# con ese dueño; un volumen vacío lo prepara el propio arranque de la imagen.
USER postgres
