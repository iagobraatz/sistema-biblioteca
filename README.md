# 📚 Sistema de Biblioteca

Aplicação web para gerenciar o acervo de uma biblioteca: cadastro de **livros** e **leitores**, **empréstimos**, **renovações** e **devoluções**, com controle de estoque, atrasos e multa.

Projeto de portfólio feito com **Java 21**, **Spring Boot 4**, **Spring Data JPA**, **Thymeleaf** e **PostgreSQL** (migrations com **Flyway**).

## Funcionalidades

- **Livros:** cadastro, edição, exclusão e busca por título, autor, ISBN ou categoria; controle de exemplares totais e disponíveis.
- **Leitores:** cadastro, edição, exclusão e busca por nome ou e-mail.
- **Empréstimos:** novo empréstimo, renovação, devolução e filtros (todos, ativos, atrasados, devolvidos).
- **Painel inicial:** totais do acervo, empréstimos ativos, atrasados e últimos movimentos.

## Regras de negócio

| Regra | Valor padrão |
|---|---|
| Prazo do empréstimo | 14 dias |
| Máximo de empréstimos ativos por leitor | 3 |
| Renovações por empréstimo | 1 (reinicia o prazo de 14 dias a partir do dia da renovação) |
| Multa por dia de atraso | R$ 1,00 (cobrada na devolução) |

Também vale:

- Não é possível emprestar um livro sem exemplar disponível.
- Um leitor não pode pegar o mesmo livro duas vezes ao mesmo tempo.
- Leitor com empréstimo em atraso não pode retirar novos livros.
- Empréstimo em atraso não pode ser renovado (só devolvido).
- Livro ou leitor com empréstimo ativo **ou** com histórico de empréstimos não pode ser excluído.
- ISBN e e-mail são únicos.
- Ao alterar o total de exemplares de um livro, os que estão emprestados são preservados.
- O empréstimo trava a linha do livro no banco (`PESSIMISTIC_WRITE`), evitando que dois empréstimos simultâneos levem o mesmo último exemplar.

Os valores padrão ficam em `src/main/resources/application.properties` (`biblioteca.emprestimo.*`).

## Como rodar

### Pré-requisitos

- JDK 21
- PostgreSQL (e, opcionalmente, o pgAdmin)

### 1. Banco de dados

Crie um banco vazio (o projeto assume o banco `postgres`, usuário `postgres`, porta `5432`). Se preferir um banco próprio, crie-o e ajuste a URL no passo 2.

### 2. Senha do banco (arquivo local, fora do Git)

Copie o arquivo de exemplo e preencha a senha:

```bash
cp local.properties.example local.properties
```

```properties
spring.datasource.password=SUA_SENHA
# opcional, se o banco não for o "postgres":
# spring.datasource.url=jdbc:postgresql://localhost:5432/biblioteca
```

O `local.properties` está no `.gitignore` e **não deve ser commitado**. Alternativa: definir a variável de ambiente `SPRING_DATASOURCE_PASSWORD`.

### 3. Subir a aplicação

```bash
./mvnw spring-boot:run          # Linux/macOS
.\mvnw.cmd spring-boot:run      # Windows (PowerShell)
```

Acesse **http://localhost:8080**.

Na primeira execução o Flyway cria as tabelas (`V1`) e insere dados de exemplo (`V2`: 10 livros, 5 leitores e alguns empréstimos, inclusive atrasados). Se não quiser os dados de exemplo, apague `V2__dados_de_exemplo.sql` **antes** da primeira execução.

### Testes

```bash
./mvnw test
```

Os testes de `model` e `service` são unitários e não precisam de banco. O `BibliotecaApplicationTests` (`contextLoads`) sobe a aplicação inteira e por isso precisa do PostgreSQL configurado.

## Estrutura

```
src/main/java/com/biblioteca
├── config/        # beans de configuração (Clock)
├── controller/    # camada web (Spring MVC + Thymeleaf)
├── dto/           # formulários e objetos de visualização
├── exception/     # exceções de negócio e tratamento global
├── model/         # entidades JPA (Livro, Leitor, Emprestimo)
├── repository/    # Spring Data JPA
├── service/       # regras de negócio e transações
└── util/          # formatação de datas e moeda para os templates
src/main/resources
├── db/migration/  # migrations do Flyway
├── static/css/    # estilos
└── templates/     # páginas Thymeleaf (Bootstrap 5 via CDN)
```

## Ideias para evoluir

- Login e perfis (Spring Security) para bibliotecários.
- Paginação nas listagens.
- Reserva de livros sem exemplar disponível.
- Testes de integração com Testcontainers.
- Docker Compose para subir o PostgreSQL.
