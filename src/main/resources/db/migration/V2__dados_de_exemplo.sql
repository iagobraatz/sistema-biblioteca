-- Dados de exemplo para demonstração (os ISBNs são fictícios).
-- Se não quiser os dados de exemplo, apague este arquivo ANTES de rodar a aplicação pela primeira vez.

INSERT INTO livro (titulo, autor, isbn, categoria, ano_publicacao, exemplares_total, exemplares_disponiveis) VALUES
    ('Dom Casmurro',               'Machado de Assis',      '9780000000001', 'Romance',           1899, 3, 1),
    ('O Cortiço',                  'Aluísio Azevedo',       '9780000000002', 'Romance',           1890, 2, 2),
    ('Capitães da Areia',          'Jorge Amado',           '9780000000003', 'Romance',           1937, 2, 1),
    ('Vidas Secas',                'Graciliano Ramos',      '9780000000004', 'Romance',           1938, 2, 2),
    ('A Hora da Estrela',          'Clarice Lispector',     '9780000000005', 'Romance',           1977, 1, 1),
    ('1984',                       'George Orwell',         '9780000000006', 'Ficção científica',  1949, 3, 2),
    ('O Hobbit',                   'J. R. R. Tolkien',      '9780000000007', 'Fantasia',          1937, 2, 1),
    ('Código Limpo',               'Robert C. Martin',      '9780000000008', 'Tecnologia',        2008, 2, 1),
    ('Algoritmos: Teoria e Prática', 'Thomas H. Cormen',    '9780000000009', 'Tecnologia',        2009, 1, 1),
    ('Sapiens',                    'Yuval Noah Harari',     '9780000000010', 'História',          2011, 2, 2);

INSERT INTO leitor (nome, email, telefone, data_cadastro) VALUES
    ('Ana Souza',      'ana.souza@example.com',      '(53) 99999-0001', CURRENT_DATE - 120),
    ('Bruno Lima',     'bruno.lima@example.com',     '(53) 99999-0002', CURRENT_DATE - 100),
    ('Carla Mendes',   'carla.mendes@example.com',   '(53) 99999-0003', CURRENT_DATE - 80),
    ('Diego Ferreira', 'diego.ferreira@example.com', NULL,              CURRENT_DATE - 60),
    ('Elisa Rocha',    'elisa.rocha@example.com',    '(53) 99999-0005', CURRENT_DATE - 30);

-- Empréstimos: a coluna exemplares_disponiveis dos livros acima já considera os empréstimos ATIVOS.
INSERT INTO emprestimo (livro_id, leitor_id, data_emprestimo, data_prevista_devolucao, data_devolucao, renovacoes, status, multa) VALUES
    -- ativos, no prazo
    ((SELECT id FROM livro WHERE isbn = '9780000000001'), (SELECT id FROM leitor WHERE email = 'ana.souza@example.com'),
        CURRENT_DATE - 5,  CURRENT_DATE + 9,  NULL, 0, 'ATIVO', 0),
    ((SELECT id FROM livro WHERE isbn = '9780000000001'), (SELECT id FROM leitor WHERE email = 'elisa.rocha@example.com'),
        CURRENT_DATE - 3,  CURRENT_DATE + 11, NULL, 0, 'ATIVO', 0),
    ((SELECT id FROM livro WHERE isbn = '9780000000003'), (SELECT id FROM leitor WHERE email = 'elisa.rocha@example.com'),
        CURRENT_DATE - 1,  CURRENT_DATE + 13, NULL, 0, 'ATIVO', 0),
    ((SELECT id FROM livro WHERE isbn = '9780000000006'), (SELECT id FROM leitor WHERE email = 'bruno.lima@example.com'),
        CURRENT_DATE - 10, CURRENT_DATE + 4,  NULL, 0, 'ATIVO', 0),
    -- ativos, em atraso
    ((SELECT id FROM livro WHERE isbn = '9780000000007'), (SELECT id FROM leitor WHERE email = 'bruno.lima@example.com'),
        CURRENT_DATE - 20, CURRENT_DATE - 6,  NULL, 0, 'ATIVO', 0),
    ((SELECT id FROM livro WHERE isbn = '9780000000008'), (SELECT id FROM leitor WHERE email = 'carla.mendes@example.com'),
        CURRENT_DATE - 25, CURRENT_DATE - 11, NULL, 0, 'ATIVO', 0),
    -- devolvidos (um com multa, um dentro do prazo)
    ((SELECT id FROM livro WHERE isbn = '9780000000004'), (SELECT id FROM leitor WHERE email = 'diego.ferreira@example.com'),
        CURRENT_DATE - 40, CURRENT_DATE - 26, CURRENT_DATE - 24, 0, 'DEVOLVIDO', 2.00),
    ((SELECT id FROM livro WHERE isbn = '9780000000010'), (SELECT id FROM leitor WHERE email = 'ana.souza@example.com'),
        CURRENT_DATE - 30, CURRENT_DATE - 16, CURRENT_DATE - 18, 0, 'DEVOLVIDO', 0);
