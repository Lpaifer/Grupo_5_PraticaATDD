#!/bin/sh
set -eu

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v aprendizagem="$AF_APRENDIZAGEM_PASSWORD" \
  -v treinamento="$AF_TREINO_DATABASE_PASSWORD" \
  -v ia="$AF_IA_DATABASE_PASSWORD" <<'SQL'
CREATE ROLE af_aprendizagem LOGIN PASSWORD :'aprendizagem';
CREATE ROLE af_treinamento LOGIN PASSWORD :'treinamento';
CREATE ROLE af_ia LOGIN PASSWORD :'ia';
CREATE DATABASE af_aprendizagem OWNER af_aprendizagem;
CREATE DATABASE af_treinamento OWNER af_treinamento;
CREATE DATABASE af_ia OWNER af_ia;
REVOKE CONNECT ON DATABASE af_aprendizagem, af_treinamento, af_ia FROM PUBLIC;
\connect af_ia
CREATE EXTENSION IF NOT EXISTS vector;
SQL
