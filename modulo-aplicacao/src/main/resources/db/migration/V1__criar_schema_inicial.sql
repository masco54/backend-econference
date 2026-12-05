-- V1__criar_schema_inicial.sql
-- Schema inicial consolidado do módulo de autenticação (nomes em pt-BR).

CREATE TABLE usuarios (
    id UUID PRIMARY KEY,
    primeiro_nome VARCHAR(50) NOT NULL,
    sobrenome VARCHAR(50) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    telefone VARCHAR(20),
    hash_senha VARCHAR(255) NOT NULL,
    email_verificado BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em TIMESTAMP
);

CREATE TABLE papeis_usuario (
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    papel VARCHAR(50) NOT NULL,
    CONSTRAINT pk_papeis_usuario PRIMARY KEY (usuario_id, papel)
);

CREATE TABLE tokens_verificacao_email (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    usado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE tokens_redefinicao_senha (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    usado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sessoes_usuario (
    id UUID PRIMARY KEY,
    usuario_id UUID NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    hash_token VARCHAR(255) NOT NULL UNIQUE,
    expira_em TIMESTAMP NOT NULL,
    invalidado_em TIMESTAMP,
    criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tokens_verificacao_email_token ON tokens_verificacao_email(token);
CREATE INDEX idx_tokens_verificacao_email_usuario_id ON tokens_verificacao_email(usuario_id);
CREATE INDEX idx_tokens_redefinicao_senha_token ON tokens_redefinicao_senha(token);
CREATE INDEX idx_sessoes_usuario_hash_token ON sessoes_usuario(hash_token);
CREATE INDEX idx_sessoes_usuario_usuario_id ON sessoes_usuario(usuario_id);
