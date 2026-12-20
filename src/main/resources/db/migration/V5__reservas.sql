-- Reservas de livros sem exemplar livre (fila por livro)

CREATE TABLE reserva (
    id                    BIGSERIAL   PRIMARY KEY,
    livro_id              BIGINT      NOT NULL,
    leitor_id             BIGINT      NOT NULL,
    data_reserva          DATE        NOT NULL,
    status                VARCHAR(20) NOT NULL,
    data_limite_retirada  DATE,
    versao                BIGINT      NOT NULL DEFAULT 0,
    -- reservas não impedem a exclusão de livros e leitores: somem junto com eles
    CONSTRAINT fk_reserva_livro  FOREIGN KEY (livro_id)  REFERENCES livro (id)  ON DELETE CASCADE,
    CONSTRAINT fk_reserva_leitor FOREIGN KEY (leitor_id) REFERENCES leitor (id) ON DELETE CASCADE,
    CONSTRAINT ck_reserva_status CHECK (status IN ('ATIVA', 'DISPONIVEL', 'ATENDIDA', 'CANCELADA', 'EXPIRADA')),
    -- reserva pronta para retirada sempre tem prazo
    CONSTRAINT ck_reserva_prazo  CHECK (status <> 'DISPONIVEL' OR data_limite_retirada IS NOT NULL)
);

-- um leitor só pode ter uma reserva aberta por livro
CREATE UNIQUE INDEX uk_reserva_aberta_leitor_livro
    ON reserva (leitor_id, livro_id)
    WHERE status IN ('ATIVA', 'DISPONIVEL');

CREATE INDEX idx_reserva_livro_status ON reserva (livro_id, status, id);
CREATE INDEX idx_reserva_leitor       ON reserva (leitor_id);
