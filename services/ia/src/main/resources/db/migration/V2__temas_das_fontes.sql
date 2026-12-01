ALTER TABLE af_fontes ADD COLUMN temas text[] NOT NULL DEFAULT '{}';

UPDATE af_fontes SET temas = ARRAY[
    'comunicacao', 'escrever', 'escrita', 'mensagem', 'mensagens', 'claras',
    'clareza', 'redacao', 'texto', 'textos', 'decisoes'
] WHERE id = 'guia-comunicacao';

UPDATE af_fontes SET temas = ARRAY[
    'feedback', 'escuta', 'escutar', 'ouvir', 'opiniao', 'retorno', 'perguntas'
] WHERE id = 'guia-feedback';

UPDATE af_fontes SET temas = ARRAY[
    'apresentacao', 'apresentacoes', 'apresentar', 'publico', 'oratória',
    'oratoria', 'palestra', 'resultados', 'ensaio'
] WHERE id = 'guia-apresentacoes';
