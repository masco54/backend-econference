ALTER TABLE users RENAME TO usuarios;
ALTER TABLE usuarios RENAME COLUMN first_name TO primeiro_nome;
ALTER TABLE usuarios RENAME COLUMN last_name TO sobrenome;
ALTER TABLE usuarios RENAME COLUMN phone TO telefone;
ALTER TABLE usuarios RENAME COLUMN password_hash TO hash_senha;
ALTER TABLE usuarios RENAME COLUMN email_verified TO email_verificado;
ALTER TABLE usuarios RENAME COLUMN created_at TO criado_em;
ALTER TABLE usuarios RENAME COLUMN updated_at TO atualizado_em;

ALTER TABLE user_roles RENAME TO papeis_usuario;
ALTER TABLE papeis_usuario RENAME COLUMN user_id TO usuario_id;
ALTER TABLE papeis_usuario RENAME COLUMN role TO papel;

ALTER TABLE email_verification_tokens RENAME TO tokens_verificacao_email;
ALTER TABLE tokens_verificacao_email RENAME COLUMN user_id TO usuario_id;
ALTER TABLE tokens_verificacao_email RENAME COLUMN expires_at TO expira_em;
ALTER TABLE tokens_verificacao_email RENAME COLUMN used_at TO usado_em;
ALTER TABLE tokens_verificacao_email RENAME COLUMN created_at TO criado_em;

ALTER TABLE password_reset_tokens RENAME TO tokens_redefinicao_senha;
ALTER TABLE tokens_redefinicao_senha RENAME COLUMN user_id TO usuario_id;
ALTER TABLE tokens_redefinicao_senha RENAME COLUMN expires_at TO expira_em;
ALTER TABLE tokens_redefinicao_senha RENAME COLUMN used_at TO usado_em;
ALTER TABLE tokens_redefinicao_senha RENAME COLUMN created_at TO criado_em;

ALTER TABLE user_sessions RENAME TO sessoes_usuario;
ALTER TABLE sessoes_usuario RENAME COLUMN user_id TO usuario_id;
ALTER TABLE sessoes_usuario RENAME COLUMN token_hash TO hash_token;
ALTER TABLE sessoes_usuario RENAME COLUMN expires_at TO expira_em;
ALTER TABLE sessoes_usuario RENAME COLUMN invalidated_at TO invalidado_em;
ALTER TABLE sessoes_usuario RENAME COLUMN created_at TO criado_em;
