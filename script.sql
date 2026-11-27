-- TaskApp — banco, usuário da aplicação e tabelas
-- Execução: sudo mysql -u root < script.sql   (script idempotente)

CREATE DATABASE IF NOT EXISTS task_db CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'task_user'@'localhost' IDENTIFIED BY 'admin123';

GRANT ALL PRIVILEGES ON task_db.* TO 'task_user'@'localhost';
FLUSH PRIVILEGES;

USE task_db;

-- Controle de Sessão em Login (Aula 8)
--   tokenVigente  : ID da sessão HTTP autorizada ('' = sem token válido)
--   senha         : hash PBKDF2 (formato pbkdf2$iteracoes$salt$hash) — nunca a senha em claro
--   sessaoUltima  : última sessão autorizada para o usuário
--   dataHoraUltimaAutorizacao : última validação do token (expira por inatividade)
CREATE TABLE IF NOT EXISTS autenticacaoMais (
    tokenVigente              VARCHAR(100) NOT NULL DEFAULT '',
    usuario                   VARCHAR(50)  NOT NULL,
    senha                     VARCHAR(100) NOT NULL,
    sessaoUltima              VARCHAR(100) NULL,
    dataHoraUltimaAutorizacao DATETIME     NULL,
    PRIMARY KEY (tokenVigente, usuario),
    UNIQUE KEY uk_autenticacao_usuario (usuario)
);

CREATE TABLE IF NOT EXISTS tarefas (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    usuario      VARCHAR(50)  NOT NULL,
    descricao    VARCHAR(255) NOT NULL,
    concluida    BOOLEAN      NOT NULL DEFAULT FALSE,
    data_criacao TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_tarefas_usuario (usuario),
    CONSTRAINT fk_tarefas_usuario FOREIGN KEY (usuario)
        REFERENCES autenticacaoMais (usuario) ON DELETE CASCADE
);

-- Usuário de demonstração: administrador / mais!   (TROQUE a senha em produção)
-- Para gerar outro hash: java -cp target/classes br.taskapp.auth.PasswordHasher "nova-senha"
INSERT IGNORE INTO autenticacaoMais (tokenVigente, usuario, senha)
VALUES ('', 'administrador', 'pbkdf2$120000$a54MxXnMarz4aLpAN8CR2A==$px86dShbXY2wE4NFuKdG9sYJAGJYeNtAmN/+G3kJ4u8=');
