-- Campo de template do site: só MODERNO por enquanto, mas já pronto para outros no futuro (SPEC-DAD-13).
ALTER TABLE evento.eventos ADD COLUMN design_template VARCHAR(20) NOT NULL DEFAULT 'MODERNO';
ALTER TABLE evento.eventos ADD CONSTRAINT ck_eventos_design_template CHECK (design_template IN ('MODERNO'));
