-- Esquema inicial do sistema de biblioteca

CREATE TABLE livro (
    id                      BIGSERIAL    PRIMARY KEY,
    titulo                  VARCHAR(200) NOT NULL,
    autor                   VARCHAR(150) NOT NULL,
    isbn                    VARCHAR(20)  NOT NULL,
    categoria               VARCHAR(80),
    ano_publicacao          INTEGER,
    exemplares_total        INTEGER      NOT NULL,
    exemplares_disponiveis  INTEGER      NOT NULL,
    CONSTRAINT uk_livro_isbn UNIQUE (isbn),
    CONSTRAINT ck_livro_exemplares CHECK (
        exemplares_total >= 0
        AND exemplares_disponiveis >= 0
        AND exemplares_disponiveis <= exemplares_total
    )
);

CREATE TABLE leitor (
    id             BIGSERIAL    PRIMARY KEY,
    nome           VARCHAR(150) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    telefone       VARCHAR(30),
    data_cadastro  DATE         NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT uk_leitor_email UNIQUE (email)
);

CREATE TABLE emprestimo (
    id                        BIGSERIAL     PRIMARY KEY,
    livro_id                  BIGINT        NOT NULL,
    leitor_id                 BIGINT        NOT NULL,
    data_emprestimo           DATE          NOT NULL,
    data_prevista_devolucao   DATE          NOT NULL,
    data_devolucao            DATE,
    renovacoes                INTEGER       NOT NULL DEFAULT 0,
    status                    VARCHAR(20)   NOT NULL,
    multa                     NUMERIC(10,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_emprestimo_livro  FOREIGN KEY (livro_id)  REFERENCES livro (id),
    CONSTRAINT fk_emprestimo_leitor FOREIGN KEY (leitor_id) REFERENCES leitor (id),
    CONSTRAINT ck_emprestimo_status CHECK (status IN ('ATIVO', 'DEVOLVIDO')),
    CONSTRAINT ck_emprestimo_devolucao CHECK (
        (status = 'ATIVO' AND data_devolucao IS NULL)
        OR (status = 'DEVOLVIDO' AND data_devolucao IS NOT NULL)
    )
);

CREATE INDEX idx_emprestimo_livro_status  ON emprestimo (livro_id, status);
CREATE INDEX idx_emprestimo_leitor_status ON emprestimo (leitor_id, status);
CREATE INDEX idx_emprestimo_status_prevista ON emprestimo (status, data_prevista_devolucao);
