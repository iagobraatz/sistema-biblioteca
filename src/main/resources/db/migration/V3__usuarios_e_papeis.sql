-- Autenticação: contas de acesso com papéis (ADMIN = bibliotecário, USUARIO = leitor)

CREATE TABLE usuario (
    id          BIGSERIAL    PRIMARY KEY,
    nome        VARCHAR(150) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    papel       VARCHAR(20)  NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    leitor_id   BIGINT,
    CONSTRAINT uk_usuario_email  UNIQUE (email),
    CONSTRAINT uk_usuario_leitor UNIQUE (leitor_id),
    CONSTRAINT fk_usuario_leitor FOREIGN KEY (leitor_id) REFERENCES leitor (id),
    CONSTRAINT ck_usuario_papel  CHECK (papel IN ('ADMIN', 'USUARIO')),
    -- todo usuário comum precisa estar ligado a um leitor (é dele que saem os empréstimos)
    CONSTRAINT ck_usuario_leitor CHECK (papel = 'ADMIN' OR leitor_id IS NOT NULL)
);
