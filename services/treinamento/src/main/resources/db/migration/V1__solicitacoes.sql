CREATE TABLE af_jobs (
    id uuid PRIMARY KEY,
    gestor varchar(80) NOT NULL,
    chave varchar(100) NOT NULL,
    dataset varchar(50) NOT NULL,
    status varchar(16) NOT NULL CHECK (status IN ('PENDENTE', 'EM_EXECUCAO', 'CONCLUIDO', 'FALHOU')),
    modelo varchar(100),
    acuracia double precision,
    codigo_erro varchar(60),
    criado_em timestamptz NOT NULL DEFAULT now(),
    atualizado_em timestamptz NOT NULL DEFAULT now(),
    UNIQUE(gestor, chave)
);
CREATE INDEX af_jobs_gestor_data_idx ON af_jobs(gestor, criado_em DESC);
CREATE TABLE af_outbox (
    event_id uuid PRIMARY KEY,
    job_id uuid NOT NULL UNIQUE REFERENCES af_jobs(id),
    dataset varchar(50) NOT NULL,
    criado_em timestamptz NOT NULL DEFAULT now(),
    enviado_em timestamptz
);
CREATE INDEX af_outbox_envio_idx ON af_outbox(criado_em) WHERE enviado_em IS NULL;
