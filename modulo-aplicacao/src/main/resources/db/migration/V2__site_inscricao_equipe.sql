-- V2__site_inscricao_equipe.sql
-- Migração aditiva: site do evento, período de inscrição, equipe (convites), inscrições e auditoria.
-- Portável entre PostgreSQL e H2: um ALTER TABLE por coluna, sem índice parcial, VARCHAR(100000) em vez de TEXT.
-- SPEC-DEC-13, SPEC §7 (SPEC-DAD-01 a 11).

ALTER TABLE evento.eventos ADD COLUMN tema_site VARCHAR(20) NOT NULL DEFAULT 'PADRAO';
ALTER TABLE evento.eventos ADD COLUMN inscricao_inicio_utc TIMESTAMP WITH TIME ZONE;
ALTER TABLE evento.eventos ADD COLUMN inscricao_termino_utc TIMESTAMP WITH TIME ZONE;
ALTER TABLE evento.eventos ADD COLUMN inscricao_prorrogacao_utc TIMESTAMP WITH TIME ZONE;
ALTER TABLE evento.eventos ADD COLUMN endereco_site VARCHAR(60);

ALTER TABLE evento.modalidades_inscricao ADD COLUMN vagas_ocupadas INTEGER NOT NULL DEFAULT 0;
ALTER TABLE evento.modalidades_inscricao ADD CONSTRAINT ck_modalidades_vagas_ocupadas CHECK (vagas_ocupadas >= 0 AND vagas_ocupadas <= quantidade);

CREATE TABLE evento.enderecos_publicados (
    endereco VARCHAR(60) PRIMARY KEY,
    evento_id UUID NOT NULL UNIQUE REFERENCES evento.eventos(id) ON DELETE CASCADE
);

CREATE TABLE evento.convites_organizador (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    usuario_id UUID REFERENCES autenticacao.usuarios(id),
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('PENDENTE', 'ACEITO', 'REVOGADO')),
    hash_token VARCHAR(64) NOT NULL UNIQUE,
    convidado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    enviado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    expira_em TIMESTAMP WITH TIME ZONE NOT NULL,
    aceito_em TIMESTAMP WITH TIME ZONE,
    revogado_em TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uk_convites_organizador_evento_email UNIQUE (evento_id, email)
);

CREATE INDEX ix_convites_organizador_usuario_situacao ON evento.convites_organizador(usuario_id, situacao);

CREATE TABLE evento.inscricoes (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id),
    modalidade_id UUID NOT NULL REFERENCES evento.modalidades_inscricao(id),
    primeiro_nome VARCHAR(50) NOT NULL,
    sobrenome VARCHAR(50) NOT NULL,
    email VARCHAR(255) NOT NULL,
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('CONFIRMADA')),
    valor NUMERIC(12, 2),
    cobrado BOOLEAN NOT NULL DEFAULT FALSE,
    aceite_privacidade_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao_politica VARCHAR(20) NOT NULL,
    token_semente VARCHAR(64) NOT NULL,
    hash_token VARCHAR(64) NOT NULL UNIQUE,
    email_enviado_em TIMESTAMP WITH TIME ZONE,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_inscricoes_evento_email UNIQUE (evento_id, email)
);

CREATE INDEX ix_inscricoes_evento_criado ON evento.inscricoes(evento_id, criado_em);

CREATE TABLE evento.noticias (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id) ON DELETE CASCADE,
    titulo VARCHAR(200) NOT NULL,
    conteudo VARCHAR(100000) NOT NULL,
    capa_imagem_id UUID,
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('RASCUNHO', 'PUBLICADA')),
    publicada_em TIMESTAMP WITH TIME ZONE,
    criado_por UUID NOT NULL
);

CREATE TABLE evento.paginas (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id) ON DELETE CASCADE,
    titulo VARCHAR(200) NOT NULL,
    conteudo VARCHAR(100000) NOT NULL,
    capa_imagem_id UUID,
    situacao VARCHAR(20) NOT NULL CHECK (situacao IN ('RASCUNHO', 'PUBLICADA')),
    publicada_em TIMESTAMP WITH TIME ZONE,
    criado_por UUID NOT NULL,
    endereco VARCHAR(60) NOT NULL,
    ordem INTEGER NOT NULL,
    CONSTRAINT uk_paginas_evento_endereco UNIQUE (evento_id, endereco)
);

CREATE TABLE evento.imagens_site (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id) ON DELETE CASCADE,
    arquivo VARCHAR(100) NOT NULL,
    tipo_midia VARCHAR(20) NOT NULL,
    tamanho BIGINT NOT NULL,
    criado_por UUID NOT NULL
);

ALTER TABLE evento.noticias ADD CONSTRAINT fk_noticias_capa_imagem FOREIGN KEY (capa_imagem_id) REFERENCES evento.imagens_site(id) ON DELETE SET NULL;
ALTER TABLE evento.paginas ADD CONSTRAINT fk_paginas_capa_imagem FOREIGN KEY (capa_imagem_id) REFERENCES evento.imagens_site(id) ON DELETE SET NULL;

-- Sem FK: a auditoria sobrevive à exclusão do evento, do convite ou do usuário.
CREATE TABLE evento.auditoria_equipe (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL,
    convite_id UUID NOT NULL,
    ator_usuario_id UUID NOT NULL,
    acao VARCHAR(20) NOT NULL CHECK (acao IN ('CONVIDADO', 'REENVIADO', 'ACEITO', 'REVOGADO')),
    email_alvo VARCHAR(255) NOT NULL,
    ocorrido_em TIMESTAMP WITH TIME ZONE NOT NULL
);
