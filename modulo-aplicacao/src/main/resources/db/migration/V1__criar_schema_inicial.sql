-- V1__criar_schema_inicial.sql
-- Baseline consolidado: um schema por módulo (SPEC-DEC-09). Nomes em pt-BR.

CREATE SCHEMA IF NOT EXISTS autenticacao;
CREATE SCHEMA IF NOT EXISTS evento;

CREATE TABLE autenticacao.usuarios (
    id UUID PRIMARY KEY,
    primeiro_nome VARCHAR(50),
    sobrenome VARCHAR(50),
    email VARCHAR(255) NOT NULL UNIQUE,
    telefone VARCHAR(20),
    hash_senha VARCHAR(255) NOT NULL,
    email_verificado BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP
);

CREATE TABLE autenticacao.papeis_usuario (
    usuario_id UUID NOT NULL REFERENCES autenticacao.usuarios(id) ON DELETE CASCADE,
    papel VARCHAR(50) NOT NULL,
    CONSTRAINT pk_papeis_usuario PRIMARY KEY (usuario_id, papel)
);

CREATE TABLE autenticacao.tokens_verificacao_email (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES autenticacao.usuarios(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    usado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE autenticacao.tokens_redefinicao_senha (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES autenticacao.usuarios(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    usado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE autenticacao.sessoes_usuario (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES autenticacao.usuarios(id) ON DELETE CASCADE,
    hash_token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    invalidado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tokens_verificacao_email_token ON autenticacao.tokens_verificacao_email(token);
CREATE INDEX idx_tokens_verificacao_email_usuario_id ON autenticacao.tokens_verificacao_email(usuario_id);
CREATE INDEX idx_tokens_redefinicao_senha_token ON autenticacao.tokens_redefinicao_senha(token);
CREATE INDEX idx_sessoes_usuario_hash_token ON autenticacao.sessoes_usuario(hash_token);
CREATE INDEX idx_sessoes_usuario_usuario_id ON autenticacao.sessoes_usuario(usuario_id);

CREATE TABLE evento.eventos (
    id UUID PRIMARY KEY,
    organizador_id UUID NOT NULL REFERENCES autenticacao.usuarios(id),
    nome VARCHAR(200) NOT NULL,
    titulo VARCHAR(200),
    sigla VARCHAR(20),
    tema VARCHAR(500),
    tipo VARCHAR(40) NOT NULL CHECK (tipo IN ('CONGRESSO', 'CONFERENCIA', 'SIMPOSIO', 'CICLO_DE_PALESTRAS', 'SEMINARIO', 'WORKSHOP', 'ENCONTRO')),
    formato VARCHAR(20) CHECK (formato IN ('PRESENCIAL', 'ONLINE', 'HIBRIDO')),
    status VARCHAR(20) NOT NULL DEFAULT 'RASCUNHO' CHECK (status IN ('RASCUNHO', 'PUBLICADO', 'ENCERRADO')),
    logo_caminho VARCHAR(500),
    data_inicio_utc TIMESTAMP WITH TIME ZONE,
    data_termino_utc TIMESTAMP WITH TIME ZONE,
    local_nome VARCHAR(200),
    local_endereco VARCHAR(300),
    publicado_em TIMESTAMP WITH TIME ZONE,
    encerrado_em TIMESTAMP WITH TIME ZONE,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE evento.modalidades_inscricao (
    id UUID PRIMARY KEY,
    evento_id UUID NOT NULL REFERENCES evento.eventos(id) ON DELETE CASCADE,
    nome VARCHAR(120) NOT NULL,
    tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('GRATUITA', 'PAGA')),
    preco NUMERIC(12, 2),
    quantidade INTEGER NOT NULL CHECK (quantidade > 0),
    ordem INTEGER NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_modalidades_preco CHECK (
        (tipo = 'GRATUITA' AND preco IS NULL)
        OR (tipo = 'PAGA' AND preco IS NOT NULL AND preco > 0)
    )
);

CREATE INDEX ix_eventos_organizador_id ON evento.eventos(organizador_id);
CREATE INDEX ix_eventos_status_termino ON evento.eventos(status, data_termino_utc);
CREATE INDEX ix_eventos_status_criado ON evento.eventos(status, criado_em);
CREATE INDEX ix_modalidades_evento_id ON evento.modalidades_inscricao(evento_id);
