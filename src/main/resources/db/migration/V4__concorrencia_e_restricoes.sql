-- Controle de concorrência otimista (@Version) e restrições extras de integridade

ALTER TABLE livro      ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;
ALTER TABLE emprestimo ADD COLUMN versao BIGINT NOT NULL DEFAULT 0;

ALTER TABLE emprestimo ADD CONSTRAINT ck_emprestimo_renovacoes CHECK (renovacoes >= 0);
ALTER TABLE emprestimo ADD CONSTRAINT ck_emprestimo_multa      CHECK (multa >= 0);
ALTER TABLE emprestimo ADD CONSTRAINT ck_emprestimo_datas      CHECK (data_prevista_devolucao >= data_emprestimo);

-- Um leitor não pode ter dois empréstimos ATIVOS do mesmo livro (garantia final, mesmo em requisições simultâneas)
CREATE UNIQUE INDEX uk_emprestimo_ativo_leitor_livro
    ON emprestimo (leitor_id, livro_id)
    WHERE status = 'ATIVO';
