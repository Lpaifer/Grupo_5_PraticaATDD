#!/bin/sh
set -eu

umask 077
if [ ! -s /privadas/private.pem ]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /privadas/private.tmp
  mv /privadas/private.tmp /privadas/private.pem
fi
openssl pkey -in /privadas/private.pem -pubout -out /privadas/public.tmp
chmod 644 /privadas/public.tmp
mv /privadas/public.tmp /privadas/public.pem
cp /privadas/public.pem /publicas/public.tmp
chmod 644 /publicas/public.tmp
mv /publicas/public.tmp /publicas/public.pem
