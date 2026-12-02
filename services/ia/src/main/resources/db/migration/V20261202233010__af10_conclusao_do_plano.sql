ALTER TABLE af_planos DROP CONSTRAINT af_planos_estado_check;
ALTER TABLE af_planos ADD CONSTRAINT af_planos_estado_check
    CHECK (estado IN ('RASCUNHO', 'ATIVO', 'REJEITADO', 'CONCLUIDO'));

-- Compatibilidade: somente planos aprovados com ações, todas já concluídas.
UPDATE af_planos SET estado = 'CONCLUIDO'
WHERE estado = 'ATIVO'
  AND EXISTS (SELECT 1 FROM af_acoes WHERE plano_id = af_planos.id)
  AND NOT EXISTS (SELECT 1 FROM af_acoes WHERE plano_id = af_planos.id AND concluida = false);
