# 📚 Sistema de Biblioteca

[![CI](https://github.com/iagobraatz/sistema-biblioteca/actions/workflows/ci.yml/badge.svg)](https://github.com/iagobraatz/sistema-biblioteca/actions/workflows/ci.yml)

Aplicação web para gerenciar o acervo de uma biblioteca: cadastro de **livros** e **leitores**, **empréstimos**, **renovações** e **devoluções**, com controle de estoque, atrasos e multa, e **login com dois papéis** (administrador e leitor).

Projeto de portfólio feito com **Java 21**, **Spring Boot 4**, **Spring Security**, **Spring Data JPA**, **Thymeleaf** e **PostgreSQL** (migrations com **Flyway**).

## Telas

### Administrador (bibliotecário)

**Painel:** totais do acervo, empréstimos ativos e em atraso (com a multa já calculada) e os últimos movimentos.

![Painel do administrador](docs/painel-admin.png)

**Empréstimos:** filtros por situação (todos, ativos, atrasados, devolvidos), busca por livro ou leitor, paginação e ações de renovar e devolver.

![Lista de empréstimos](docs/emprestimos-admin.png)

**Leitores:** busca, liberação de acesso e botão para ativar/desativar a conta de cada leitor.

![Lista de leitores](docs/leitores-admin.png)

**Livros:** cadastro, edição e controle de exemplares disponíveis.

![Lista de livros](docs/livros-admin.png)

### Leitor

**Catálogo:** o botão **Reservar** aparece nos livros sem exemplar livre (aqui, *A Hora da Estrela* está com 0 de 1 disponível).

![Catálogo do leitor](docs/catalogo-leitor.png)

**Meus empréstimos:** prazos, dias restantes, atraso, multa estimada e renovação.

![Meus empréstimos](docs/meus-emprestimos.png)

### Acesso

| Login | Cadastro de leitor |
|---|---|
| ![Tela de login](docs/login.png) | ![Cadastro de leitor](docs/cadastro.png) |

> Os dados que aparecem nas telas são de exemplo (criados pela migration `V2`).

## Papéis e permissões

| Recurso | Administrador (bibliotecário) | Leitor |
|---|---|---|
| Catálogo de livros (consulta e busca) | ✅ | ✅ |
| Cadastrar, editar e excluir livros | ✅ | ❌ |
| Gerenciar leitores, liberar acessos e ativar/desativar contas | ✅ | ❌ |
| Registrar empréstimos, renovações e devoluções | ✅ | ❌ |
| Buscar e filtrar todos os empréstimos | ✅ | ❌ |
| Painel geral (atrasos, totais) | ✅ | ❌ |
| Ver os **próprios** empréstimos, prazos, atraso e multa estimada | ❌ | ✅ |
| Renovar os próprios empréstimos | ❌ | ✅ |
| Reservar livros sem exemplar livre e cancelar as **próprias** reservas | ❌ | ✅ |
| Acompanhar e cancelar as reservas de qualquer leitor | ✅ | ❌ |
| Alterar a própria senha | ✅ | ✅ |

- O **administrador inicial** é criado na primeira execução, com a senha definida em `local.properties` (veja abaixo).
- O **leitor** pode se cadastrar sozinho em `/cadastro` ou receber o acesso do administrador (Leitores → **Acesso**).
- Se o administrador **desativa** o acesso de um leitor, ele é desconectado na próxima requisição (um filtro confere a conta a cada acesso) e não consegue mais entrar até ser reativado. Leitores com histórico, que não podem ser excluídos, podem ser bloqueados assim.
- As senhas são guardadas com **BCrypt**; os formulários têm proteção **CSRF**; o leitor só acessa os próprios dados (o id vem da sessão, nunca da URL).

## Funcionalidades

- **Livros:** cadastro, edição, exclusão e busca por título, autor, ISBN ou categoria; controle de exemplares totais e disponíveis.
- **Leitores:** cadastro, edição, exclusão e busca por nome ou e-mail.
- **Empréstimos:** novo empréstimo, renovação, devolução, filtros (todos, ativos, atrasados, devolvidos), **busca** por livro, nome ou e-mail do leitor e **paginação**.
- **Reservas:** fila por livro quando não há exemplar livre; o exemplar devolvido fica separado para o primeiro da fila por alguns dias.
- **Painel do administrador:** totais do acervo, empréstimos ativos, atrasados e últimos movimentos.
- **Área do leitor:** "Meus empréstimos" (data de devolução, dias restantes, atraso, multa estimada e renovação) e "Minhas reservas" (posição na fila, prazo para retirar e cancelamento).
- **Login:** autenticação por e-mail e senha, cadastro de leitor, troca de senha e acesso liberado pelo administrador.

## Regras de negócio

| Regra | Valor padrão |
|---|---|
| Prazo do empréstimo | 14 dias |
| Máximo de empréstimos ativos por leitor | 3 |
| Renovações por empréstimo | 1 (soma 14 dias à data de devolução prevista; não vale para empréstimo em atraso) |
| Multa por dia de atraso | R$ 1,00 (cobrada na devolução) |

Também vale:

- Não é possível emprestar um livro sem exemplar disponível.
- Um leitor não pode pegar o mesmo livro duas vezes ao mesmo tempo.
- Leitor com empréstimo em atraso não pode retirar novos livros.
- Empréstimo em atraso não pode ser renovado (só devolvido).
- Livro ou leitor com empréstimo ativo **ou** com histórico de empréstimos não pode ser excluído.
- ISBN e e-mail são únicos.
- Ao alterar o total de exemplares de um livro, os que estão emprestados são preservados.
- Concorrência: o empréstimo trava as linhas do livro e do leitor no banco (`PESSIMISTIC_WRITE`), evitando que dois empréstimos simultâneos levem o mesmo último exemplar ou furem o limite por leitor. O livro funciona como "fechadura" de registrar, devolver e renovar (é travado antes de o empréstimo ser lido, então quem chega depois já enxerga o estado atualizado). Mudanças simultâneas no cadastro usam controle otimista (`@Version`), e um índice único parcial impede dois empréstimos ativos do mesmo livro para o mesmo leitor. Conflitos aparecem como uma mensagem amigável, não como erro 500.
- A busca trata `%` e `_` digitados pelo usuário como texto comum.

Os valores padrão ficam em `src/main/resources/application.properties` e são lidos por classes tipadas (`@ConfigurationProperties` com validação): `biblioteca.emprestimo.*` (`RegrasEmprestimo`) e `biblioteca.reserva.*` (`RegrasReserva`). Um valor sem sentido (por exemplo, prazo 0) impede a aplicação de subir, com uma mensagem clara.

### Reservas

| Regra | Valor padrão |
|---|---|
| Prazo para retirar o livro depois que o exemplar é separado | 3 dias |
| Reservas abertas por leitor | 3 |

- Só se reserva livro **sem exemplar livre**; havendo exemplar, o empréstimo é feito no balcão. Um exemplar que está na estante, mas já foi separado para a fila, não conta como livre.
- Cada livro tem uma fila (ordem de chegada). Quando sobra exemplar (devolução, reserva cancelada ou expirada, mais exemplares cadastrados), a primeira reserva da fila vira **"pronta para retirada"** e o exemplar fica separado para esse leitor.
- Enquanto o exemplar está separado, **só quem reservou** consegue retirá-lo no balcão; a reserva vira "atendida" quando o empréstimo é feito.
- Livro com **gente na fila** de reservas não pode ser renovado: o exemplar tem de voltar na data prevista.
- Mudar o total de exemplares de um livro também move a fila: exemplares novos vão para quem está esperando, e não dá para reduzir o total abaixo de emprestados + separados para reservas.
- Passado o prazo sem retirada, a reserva **expira** e a vez passa para a próxima da fila. Uma rotina agendada (de hora em hora) mantém as filas em dia mesmo quando ninguém mexe no livro.
- O leitor não reserva livro que já está lendo, nem tendo empréstimo em atraso, nem a mesma obra duas vezes. Excluir um livro ou leitor remove as reservas dele.

Regras de acesso:

- Só existe conta de leitor ligada a um leitor cadastrado (um leitor tem, no máximo, uma conta).
- Se o e-mail de um leitor é alterado, o login dele acompanha.
- Excluir um leitor remove também a conta de acesso (desde que não haja empréstimos ativos nem histórico).

## Como rodar

### Pré-requisitos

- JDK 21
- PostgreSQL (e, opcionalmente, o pgAdmin)

### 1. Banco de dados

Crie um banco vazio (o projeto assume o banco `postgres`, usuário `postgres`, porta `5432`). Se preferir um banco próprio, crie-o e ajuste a URL no passo 2.

### 2. Senhas (arquivo local, fora do Git)

Copie o arquivo de exemplo e preencha:

```bash
cp local.properties.example local.properties
```

```properties
spring.datasource.password=SENHA_DO_POSTGRES
biblioteca.admin.senha=SENHA_DO_ADMIN   # mínimo de 8 caracteres
# opcional, se o banco não for o "postgres":
# spring.datasource.url=jdbc:postgresql://localhost:5432/biblioteca
```

O `local.properties` está no `.gitignore` e **não deve ser commitado**. Alternativa: variáveis de ambiente (`SPRING_DATASOURCE_PASSWORD` e `BIBLIOTECA_ADMIN_SENHA`).

#### Alternativa: PostgreSQL com Docker Compose

Se preferir não instalar o PostgreSQL, o `compose.yaml` sobe um banco pronto na porta **5433**:

```bash
docker compose up -d
```

e no `local.properties` use a URL `jdbc:postgresql://localhost:5433/biblioteca`, usuário `biblioteca` e senha `biblioteca` (veja o `local.properties.example`).

### 3. Subir a aplicação

```bash
./mvnw spring-boot:run          # Linux/macOS
.\mvnw.cmd spring-boot:run      # Windows (PowerShell)
```

Acesse **http://localhost:8080** e entre com:

- **login:** `admin@biblioteca.local` (configurável em `biblioteca.admin.email`)
- **senha:** a que você definiu em `biblioteca.admin.senha`

O administrador só é criado se ainda **não existir nenhum** (a senha do arquivo não é reaplicada depois). Se esquecer a senha do admin, apague a linha dele (`DELETE FROM usuario WHERE papel = 'ADMIN';`) e reinicie a aplicação.

**Testando o perfil de leitor:** entre como admin, abra *Leitores*, clique em **Acesso** em um leitor dos dados de exemplo e defina uma senha. Saia e entre com o e-mail dele. Ou crie uma conta nova em `/cadastro`.

Na primeira execução o Flyway cria as tabelas (`V1`), insere dados de exemplo (`V2`: 10 livros, 5 leitores e alguns empréstimos, inclusive atrasados), cria a tabela de usuários (`V3`), adiciona o controle de concorrência e as restrições extras (`V4`) e cria a tabela de reservas (`V5`). Se não quiser os dados de exemplo, apague `V2__dados_de_exemplo.sql` **antes** da primeira execução.

### Testes

```bash
./mvnw test
```

- Testes de `model` e `service` são unitários e não precisam de banco.
- `SegurancaWebTest` sobe só a camada web com o Spring Security (serviços simulados) e confere as regras por papel: visitante vai para o login, leitor recebe 403 nas áreas do administrador, o leitor só renova o que é dele, o CSRF está ativo, entre outros.
- `BibliotecaApplicationTests` (`contextLoads`) sobe a aplicação inteira e por isso precisa do PostgreSQL configurado.

### Integração contínua

A cada `push` e a cada *pull request*, o GitHub Actions (`.github/workflows/ci.yml`) compila o projeto e roda todos os testes contra um PostgreSQL 18 de verdade, o que também valida as migrations do Flyway.

## Estrutura

```
src/main/java/com/biblioteca
├── config/        # regras tipadas (@ConfigurationProperties) e beans (Clock)
├── controller/    # camada web (Spring MVC + Thymeleaf)
├── security/      # Spring Security: regras de acesso, usuário logado, admin inicial, desconexão de contas desativadas
├── dto/           # formulários e objetos de visualização
├── exception/     # exceções de negócio e tratamento global
├── model/         # entidades JPA (Livro, Leitor, Emprestimo, Reserva, Usuario)
├── repository/    # Spring Data JPA
├── service/       # regras de negócio e transações
└── util/          # formatação de datas e moeda para os templates
src/main/resources
├── db/migration/  # migrations do Flyway
├── static/css/    # estilos
└── templates/     # páginas Thymeleaf (Bootstrap 5 via CDN)
```

## Ideias para evoluir

- Paginação também nas listas de livros e leitores.
- Avisar o leitor por e-mail quando a reserva ficar pronta para retirada.
- Testes de integração com Testcontainers.
- Cadastro de outros administradores pela interface e recuperação de senha por e-mail.
- Histórico de multas e pagamento.

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE).

Feito por [Iago Kainan Bubolz Braatz](https://github.com/iagobraatz).
