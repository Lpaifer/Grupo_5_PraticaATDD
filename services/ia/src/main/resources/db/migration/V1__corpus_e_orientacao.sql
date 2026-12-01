CREATE TABLE af_fontes (
    id varchar(40) PRIMARY KEY,
    titulo varchar(160) NOT NULL,
    versao varchar(20) NOT NULL,
    curso varchar(160) NOT NULL,
    trecho text NOT NULL,
    embedding vector(768)
);

INSERT INTO af_fontes(id, titulo, versao, curso, trecho) VALUES
    ('guia-comunicacao', 'Guia institucional de comunicação', '1.0', 'Comunicação Clara',
     'Para escrever mensagens claras no trabalho, o Guia recomenda o curso Comunicação Clara. Pratique resumir decisões em três frases, declarar o objetivo no início e confirmar os próximos passos por escrito.'),
    ('guia-feedback', 'Guia institucional de feedback', '1.0', 'Feedback e Escuta Ativa',
     'Para melhorar feedback e escuta ativa, o Guia recomenda o curso Feedback e Escuta Ativa. Use fatos observáveis, escute sem interromper, faça uma pergunta aberta e combine um próximo passo.'),
    ('guia-apresentacoes', 'Guia institucional de apresentações', '1.0', 'Apresentações Eficazes',
     'Para apresentar resultados em público, o Guia recomenda o curso Apresentações Eficazes. Estruture a mensagem em contexto, resultado e ação. Ensaie uma apresentação de três minutos e revise a clareza com um colega.');

CREATE TABLE af_planos (
    id uuid PRIMARY KEY,
    titular varchar(80) NOT NULL,
    objetivo varchar(500) NOT NULL,
    titulo varchar(160) NOT NULL,
    estado varchar(12) NOT NULL CHECK (estado IN ('RASCUNHO', 'ATIVO', 'REJEITADO')),
    ferramentas varchar(100) NOT NULL,
    criado_em timestamptz NOT NULL DEFAULT now(),
    decidido_em timestamptz
);
CREATE INDEX af_planos_titular_idx ON af_planos (titular, criado_em DESC);
CREATE TABLE af_acoes (
    plano_id uuid NOT NULL REFERENCES af_planos(id),
    id integer NOT NULL,
    descricao varchar(260) NOT NULL,
    curso_id bigint NOT NULL,
    curso varchar(160) NOT NULL,
    concluida boolean NOT NULL DEFAULT false,
    PRIMARY KEY (plano_id, id)
);
