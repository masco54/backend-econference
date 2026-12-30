-- Ordem de exibição das seções do site (SPEC-API-50, SPEC-RN-35) e conteúdo textual/contato do site.

-- Uma instrução ALTER por coluna, compatível com H2 e PostgreSQL (SPEC-DAD-12).

ALTER TABLE evento.eventos ADD COLUMN design_ordem_sobre INTEGER NOT NULL DEFAULT 0;
ALTER TABLE evento.eventos ADD COLUMN design_ordem_botao_inscricao INTEGER NOT NULL DEFAULT 1;
ALTER TABLE evento.eventos ADD COLUMN design_ordem_noticias INTEGER NOT NULL DEFAULT 2;
ALTER TABLE evento.eventos ADD COLUMN design_ordem_paginas INTEGER NOT NULL DEFAULT 3;

ALTER TABLE evento.eventos ADD COLUMN conteudo_headline VARCHAR(200);
ALTER TABLE evento.eventos ADD COLUMN conteudo_subheadline VARCHAR(300);
ALTER TABLE evento.eventos ADD COLUMN conteudo_sobre VARCHAR(5000);
ALTER TABLE evento.eventos ADD COLUMN conteudo_objetivos VARCHAR(5000);
ALTER TABLE evento.eventos ADD COLUMN conteudo_contato_email VARCHAR(254);
ALTER TABLE evento.eventos ADD COLUMN conteudo_contato_telefone VARCHAR(30);
ALTER TABLE evento.eventos ADD COLUMN conteudo_meta_descricao VARCHAR(300);
ALTER TABLE evento.eventos ADD COLUMN conteudo_rodape VARCHAR(500);
