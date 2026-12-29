-- Design do site do evento: cores, banner com foco e seções (SPEC-DAD-12).
-- Uma instrução por coluna: o H2 (perfil local em memória) não aceita ADD COLUMN separados por vírgula.
ALTER TABLE evento.eventos ADD COLUMN design_cor_primaria VARCHAR(7) NOT NULL DEFAULT '#1D4ED8';
ALTER TABLE evento.eventos ADD COLUMN design_cor_secundaria VARCHAR(7) NOT NULL DEFAULT '#0F766E';
ALTER TABLE evento.eventos ADD COLUMN design_cor_texto VARCHAR(7) NOT NULL DEFAULT '#1F2937';
ALTER TABLE evento.eventos ADD COLUMN design_cor_fundo VARCHAR(7) NOT NULL DEFAULT '#FFFFFF';
ALTER TABLE evento.eventos ADD COLUMN design_banner_imagem_id UUID REFERENCES evento.imagens_site(id) ON DELETE SET NULL;
ALTER TABLE evento.eventos ADD COLUMN design_banner_foco_x INTEGER NOT NULL DEFAULT 50;
ALTER TABLE evento.eventos ADD COLUMN design_banner_foco_y INTEGER NOT NULL DEFAULT 50;
ALTER TABLE evento.eventos ADD COLUMN design_mostrar_sobre BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE evento.eventos ADD COLUMN design_mostrar_botao_inscricao BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE evento.eventos ADD COLUMN design_mostrar_noticias BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE evento.eventos ADD COLUMN design_mostrar_paginas BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE evento.eventos ADD CONSTRAINT ck_eventos_design_foco CHECK (
    design_banner_foco_x BETWEEN 0 AND 100 AND design_banner_foco_y BETWEEN 0 AND 100);
