ALTER TABLE af_avaliacoes ADD COLUMN probabilidade double precision
    CHECK (probabilidade BETWEEN 0 AND 1);

CREATE TABLE af_classificacoes (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    avaliacao_id bigint NOT NULL REFERENCES af_avaliacoes(id),
    nivel varchar(20) NOT NULL,
    versao_modelo varchar(100),
    probabilidade double precision CHECK (probabilidade BETWEEN 0 AND 1),
    classificada_em timestamptz
);
CREATE INDEX af_classificacoes_avaliacao_idx ON af_classificacoes(avaliacao_id, id DESC);

INSERT INTO af_classificacoes(avaliacao_id, nivel, versao_modelo, classificada_em)
SELECT id, nivel, versao_modelo, classificada_em FROM af_avaliacoes WHERE nivel IS NOT NULL;
