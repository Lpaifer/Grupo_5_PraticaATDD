-- AF-09: sem DEFAULT ou preenchimento retroativo. Planos antigos permanecem sem data.
ALTER TABLE af_planos ADD COLUMN autorizado_em timestamptz;
