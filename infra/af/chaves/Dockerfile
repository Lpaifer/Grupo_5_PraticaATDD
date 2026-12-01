FROM alpine:3.23
RUN apk add --no-cache openssl
COPY gerar.sh /gerar.sh
ENTRYPOINT ["sh", "/gerar.sh"]
