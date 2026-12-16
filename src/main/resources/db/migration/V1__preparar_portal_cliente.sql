CREATE TABLE IF NOT EXISTS cliente (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    telefone VARCHAR(11) NOT NULL UNIQUE,
    senha VARCHAR(100) NOT NULL,
    perfil VARCHAR(20) NOT NULL DEFAULT 'CLIENTE'
);
CREATE TABLE IF NOT EXISTS barbeiro (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS servico (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    servico VARCHAR(100) NOT NULL,
    valor DECIMAL(10, 2) NOT NULL,
    duracao_minutos INT NOT NULL DEFAULT 30,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS agendamento (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    cliente_id BIGINT NOT NULL,
    servico_id BIGINT NOT NULL,
    barbeiro_id BIGINT NOT NULL,
    horario DATETIME(6) NOT NULL,
    status VARCHAR(30) NOT NULL,
    CONSTRAINT fk_agendamento_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT fk_agendamento_servico FOREIGN KEY (servico_id) REFERENCES servico (id),
    CONSTRAINT fk_agendamento_barbeiro FOREIGN KEY (barbeiro_id) REFERENCES barbeiro (id)
);

ALTER TABLE cliente ADD COLUMN IF NOT EXISTS perfil VARCHAR(20) NULL;
UPDATE cliente SET perfil = 'ADMIN' WHERE perfil IS NULL;
ALTER TABLE cliente MODIFY COLUMN perfil VARCHAR(20) NOT NULL DEFAULT 'CLIENTE';

ALTER TABLE servico ADD COLUMN IF NOT EXISTS duracao_minutos INT NULL;
ALTER TABLE servico ADD COLUMN IF NOT EXISTS ativo BOOLEAN NULL;
UPDATE servico SET duracao_minutos = 30 WHERE duracao_minutos IS NULL OR duracao_minutos <= 0;
UPDATE servico SET ativo = TRUE WHERE ativo IS NULL;
ALTER TABLE servico MODIFY COLUMN duracao_minutos INT NOT NULL DEFAULT 30;
ALTER TABLE servico MODIFY COLUMN ativo BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS jornada_barbeiro (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    barbeiro_id BIGINT NOT NULL,
    dia_semana VARCHAR(20) NOT NULL,
    inicio TIME NOT NULL,
    fim TIME NOT NULL,
    CONSTRAINT fk_jornada_barbeiro FOREIGN KEY (barbeiro_id) REFERENCES barbeiro (id)
);

CREATE TABLE IF NOT EXISTS bloqueio_agenda (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    barbeiro_id BIGINT NOT NULL,
    inicio DATETIME(6) NOT NULL,
    fim DATETIME(6) NOT NULL,
    motivo VARCHAR(200),
    CONSTRAINT fk_bloqueio_barbeiro FOREIGN KEY (barbeiro_id) REFERENCES barbeiro (id)
);
