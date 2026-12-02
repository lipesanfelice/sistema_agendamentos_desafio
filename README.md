# Mini agenda de exames

API REST de agenda de exames para uma clínica fictícia de diagnóstico por imagem.
Cadastra pacientes, salas e tipos de exame, e agenda exames sem conflito de horário por sala nem por paciente.

## Stack

| Item | Versão |
|---|---|
| Java | 21 (LTS) |
| Spring Boot (Web, Data JPA, Validation) | 3.5.16 (Spring Framework 6.2, Hibernate 6.6, Hibernate Validator 8.0) |
| PostgreSQL | 16 (imagem `postgres:16-alpine`, via Docker Compose) |
| Flyway | 11.7 |
| Maven | 3.9.11 (Maven Wrapper incluído) |
| Testes | JUnit 5.12, Mockito 5.17, AssertJ, MockMvc |
| Documentação | springdoc-openapi 2.10.0 (OpenAPI 3 + Swagger UI) |
| Tela (opcional) | Angular 21.2, PrimeNG 21.1, Vitest 4 |

Não usa Lombok nem MapStruct (ver [Decisões](#decisões)).

## Como subir o banco e rodar a aplicação

### Atalho: preparação automática

Os scripts abaixo verificam as versões instaladas, preparam o banco e baixam as dependências do projeto de uma vez. Eles fazem o mesmo que os passos manuais das próximas seções, que continuam valendo.

**Windows:** dê dois cliques em `preparar-ambiente.cmd`, ou rode no terminal:

```bash
.\preparar-ambiente.cmd
```

O script, nesta ordem:

1. Verifica o Java 21 (e o `JAVA_HOME`), o banco e o Node.js. O que faltar, ele instala pelo `winget`, perguntando antes de cada instalação.
2. Prepara o banco: sobe o container, se o banco for o Docker Desktop, ou cria o usuário e os bancos, se for o PostgreSQL instalado. Se a virtualização estiver desligada na BIOS, ele detecta e indica a opção B.
3. Baixa as dependências do Maven e do npm e compila o projeto.
4. Mostra um resumo do que está pronto e do que ficou pendente.

Opções:
- `-SomenteVerificar`: só confere, sem instalar nem alterar nada.
- `-Banco docker` ou `-Banco postgres`: escolhe a opção de banco sem perguntar.
- `-Sim`: confirma todas as instalações sem perguntar.

O `.cmd` chama o PowerShell ignorando a política de execução de scripts do Windows, então não é preciso mudar essa configuração.

**Mac/Linux:** faz as mesmas verificações, sobe o banco com o Docker e baixa as dependências. Ele não instala programas: se faltar algum, mostra o comando para instalar.

```bash
./preparar-ambiente.sh
```

Para só conferir:

```bash
./preparar-ambiente.sh --somente-verificar
```

### 1. Programas necessários

| Programa | Para quê | Obrigatório? |
|---|---|---|
| **Java 21** (JDK) | compilar e rodar a API | Sim |
| **PostgreSQL 16**, por uma das duas opções abaixo | banco de dados | Sim |
| ↳ Opção A: **Docker Desktop** (recomendada) | sobe o PostgreSQL num container, já configurado | uma das duas |
| ↳ Opção B: **PostgreSQL instalado na máquina** | quando o Docker não puder ser usado (ex.: virtualização desligada) | uma das duas |
| **Node.js LTS** | só para a tela em Angular (`frontend/`) | Não |

O Maven **não** precisa ser instalado: o Maven Wrapper (`mvnw`) baixa o Maven e todas as bibliotecas do projeto na primeira execução, e o `npm install` faz o mesmo para a tela.

**No Windows, dá para instalar tudo pelo terminal com o `winget`** (um comando por programa; depois de instalar, feche e abra de novo o terminal e o VS Code, para eles enxergarem os novos programas):

```bash
winget install EclipseAdoptium.Temurin.21.JDK
```

Opção A, Docker Desktop:

```bash
winget install Docker.DockerDesktop
```

Opção B, PostgreSQL. O `--interactive` abre o instalador para você definir a senha do usuário `postgres`; mantenha a porta 5432:

```bash
winget install PostgreSQL.PostgreSQL.16 --interactive
```

Só para a tela:

```bash
winget install OpenJS.NodeJS.LTS
```

No Mac e no Linux, use os instaladores oficiais: [JDK 21 (Adoptium)](https://adoptium.net/), [Docker Desktop](https://www.docker.com/products/docker-desktop/), [PostgreSQL](https://www.postgresql.org/download/) e [Node.js](https://nodejs.org/).

### 2a. Banco pela opção A: Docker Desktop (recomendada)

Abra o Docker Desktop e espere aparecer **"Engine running"**. Na pasta do projeto, suba o PostgreSQL (container `agenda-exames-db`, porta 5432, banco/usuário/senha `agenda`; o banco `agenda_test`, dos testes de integração, é criado junto):

```bash
docker compose up -d
```

Para recriar o banco do zero e voltar à massa inicial (o `-v` apaga os dados):

```bash
docker compose down -v
```

```bash
docker compose up -d
```

O Docker Desktop no Windows exige a **virtualização ligada na BIOS/UEFI** do computador (Intel VT-x ou AMD-V/SVM). Sem ela, use a opção B.

### 2b. Banco pela opção B: PostgreSQL instalado na máquina

Com o PostgreSQL 16 instalado na porta 5432, abra o **SQL Shell (psql)** (no Windows, pelo menu Iniciar), entre com o usuário `postgres` e a senha definida na instalação, e crie o usuário e os bancos do projeto:

```sql
CREATE USER agenda WITH PASSWORD 'agenda';
CREATE DATABASE agenda OWNER agenda;
CREATE DATABASE agenda_test OWNER agenda;
```

Pronto: a aplicação já usa esses valores por padrão, sem nenhuma configuração extra. As tabelas e a massa inicial são criadas pela própria aplicação ao subir. Para recriar o banco do zero, ainda no psql como `postgres` (com a aplicação parada):

```sql
DROP DATABASE agenda;
CREATE DATABASE agenda OWNER agenda;
```

### 3. Rodar a aplicação

Mac/Linux:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell ou CMD):

```bash
.\mvnw.cmd spring-boot:run
```

Quando aparecer `Started AgendaExamesApplication`, a API está em http://localhost:8080 (documentação interativa em http://localhost:8080/swagger-ui.html). Na subida, o Flyway cria o schema (`src/main/resources/db/migration`) e carrega a massa inicial do enunciado (`src/main/resources/db/seed`): 4 pacientes, 4 salas (a Sala RX 2 inativa), 3 tipos de exame e 4 agendamentos em 10/12/2027.

**Variáveis de ambiente aceitas** (todas opcionais; os valores padrão funcionam com as duas opções acima):

| Variável | Padrão | Uso |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/agenda` | URL do banco da aplicação |
| `DB_USERNAME` | `agenda` | usuário do banco |
| `DB_PASSWORD` | `agenda` | senha do banco |
| `DB_PORT` | `5432` | porta publicada pelo `docker compose` (se a 5432 estiver ocupada) |
| `DB_TEST_URL` | `jdbc:postgresql://localhost:5432/agenda_test` | URL do banco dos testes de integração |

**Rodar sem a massa inicial** (num banco novo): o Flyway lê o schema e a massa de pastas separadas, então basta apontar só para a do schema (Mac/Linux; no PowerShell, defina antes `$env:SPRING_FLYWAY_LOCATIONS="classpath:db/migration"`):

```bash
SPRING_FLYWAY_LOCATIONS=classpath:db/migration ./mvnw spring-boot:run
```

Num banco que já recebeu a massa, os dados dela continuam lá (o Flyway não desfaz migrations já aplicadas); para começar sem dados, recrie o banco antes.

### 4. Tela da agenda (opcional)

Uma tela em Angular + PrimeNG mostra a agenda do dia e filtra por sala e por status. Com a API rodando num terminal, abra **outro terminal** e rode:

```bash
cd frontend
```

```bash
npm install
```

```bash
npm start
```

Abra http://localhost:4200 e clique em "Ver dia de exemplo (10/12/2027)". Detalhes em [`frontend/README.md`](frontend/README.md).

### Problemas comuns

| Erro | Causa e solução |
|---|---|
| `failed to connect to the docker API ... dockerDesktopLinuxEngine` | O Docker Desktop não está aberto. Abra-o e espere o "Engine running". |
| Docker Desktop: "Virtualization is disabled in firmware" | Ligue a virtualização na BIOS/UEFI (Intel VT-x ou AMD-V/SVM) ou use a opção B. |
| `./mvnw` não é reconhecido no Windows | No PowerShell e no CMD, use `.\mvnw.cmd`. |
| `release version 21 not supported` ou `JAVA_HOME` não definido | Instale o JDK 21 e reabra o terminal; confira com `java -version`. |
| `password authentication failed for user "agenda"` | Outro PostgreSQL já usa a porta 5432 e a aplicação está falando com ele. Crie o usuário e os bancos nele (opção B) ou suba o do Docker em outra porta (`DB_PORT=5433`) e aponte `DB_URL` para ela. |
| `npm` não é reconhecido | Instale o Node.js LTS e reabra o VS Code. |
| `npm.ps1 não pode ser carregado ... execução de scripts foi desabilitada` | Rode `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` uma vez, ou use `npm.cmd install` e `npm.cmd start`. |

## Como rodar os testes

| Comando | O que roda | Precisa do banco? |
|---|---|---|
| `./mvnw test` | 166 testes unitários (`*Test.java`) | Não |
| `./mvnw verify` | Os unitários e depois 36 testes de integração (`*IT.java`), no banco `agenda_test` | Sim: o PostgreSQL da opção A ou B precisa estar no ar |

Só os unitários (não precisa de banco):

```bash
./mvnw test
```

Unitários e integração, com o banco no ar (`docker compose up -d` na opção A, ou o PostgreSQL da opção B rodando):

```bash
./mvnw verify
```

**O que cada suíte cobre:**

- **Unitários** (JUnit 5 + Mockito, sem banco):
  - Regras de negócio: validação de CPF, máquina de estados do status, regras da entidade `Agendamento` e services com repositórios mockados. A criação de agendamento é testada com relógio fixo: passado, sala inativa, conflitos e cálculo do fim.
  - Validação dos DTOs.
  - Controllers com `@WebMvcTest`: status HTTP, header `Location` e JSON de resposta.
  - Tratamento global de erros: todos os tipos de erro e o formato `ProblemDetail`.
- **Integração** (`@SpringBootTest` contra o PostgreSQL local; cada teste parte da massa inicial):
  - `CenariosEnunciadoIT`: os **12 cenários do JSON de exemplo do enunciado**, pela API HTTP.
  - `AgendamentoRepositoryIT`: a regra de sobreposição no SQL real (encostar não conflita, cancelado não conta, intervalos parciais, contidos e que contêm), os filtros, a ordenação, os limites do dia e a paginação da agenda.
  - `RestricoesBancoIT`: as constraints `EXCLUDE` do banco barrando sobreposições, inclusive com requisições simultâneas (exatamente uma é criada; as outras recebem 409).
  - `OpenApiIT`: a documentação expõe exatamente as rotas de negócio do enunciado.

### Exemplos de testes unitários

| Teste | O que verifica |
|---|---|
| `CpfTest.aceitaCpfsValidosComESemMascara` | `52998224725` e `168.995.350-09` são aceitos, com ou sem máscara |
| `CpfTest.recusaCpfsInvalidos` | Recusa dígito verificador errado (`529.982.247-26`), todos os dígitos iguais (`111.111.111-11`), 10 ou 12 dígitos, letra, espaço ou barra, nulo e vazio |
| `StatusAgendamentoTest.podeTransicionarPara` | As 16 combinações de status de origem x destino; só 4 são permitidas |
| `AgendamentoTest.canceladoEFinal` | `CANCELADO -> CONFIRMADO` é recusado com "CANCELADO é um status final", e o agendamento não muda |
| `AgendamentoTest.cancelarSemMotivo` | Cancelar com motivo nulo, vazio ou só com espaços é recusado (`MOTIVO_OBRIGATORIO`) |
| `AgendamentoServiceTest.calculaOFimNasceAgendadoEGrava` | 08:30 + Raio-X de 15 min termina às 08:45; o agendamento nasce `AGENDADO` |
| `AgendamentoServiceTest.truncaOsSegundosDoInicio` | Início `08:30:45` é gravado como `08:30:00` |
| `AgendamentoServiceTest.umMinutoAntesDeAgoraEPassado` / `exatamenteAgoraEPermitido` | Com o relógio fixo em 01/12/2026 10:00: 09:59 é recusado como passado; 10:00 é aceito |
| `AgendamentoServiceTest.conflitoNaSala` | Recusa com "A Sala RX 1 já tem um exame entre 08:00 e 08:15." e não grava nada |
| `AgendamentoServiceTest.conflitoDoPacienteCitaASalaDoOutroExame` | A mensagem cita a sala do outro exame ("...entre 09:00 e 09:30 na Sala US 1.") |
| `PacienteServiceTest.recusaCpfDuplicadoMesmoComMascara` | `168.995.350-09` conflita com o `16899535009` já cadastrado (409) |
| `SalaServiceTest.recusaNomeDuplicadoComCaixaDiferente` | `"  sala rx 1 "` conflita com `"Sala RX 1"` |
| `AgendamentoControllerTest.criarDevolve201ComLocationECorpoNoFormatoDoEnunciado` | O JSON de resposta é exatamente o do enunciado (comparação estrita, campo a campo) |
| `AgendamentoControllerTest.agendaDoDiaComTamanhoForaDosLimitesDevolve400` | `size=0` e `size=101` devolvem 400 com a lista de erros |
| `GlobalExceptionHandlerTest.erroInesperadoVira500SemVazarDetalhes` | Um erro inesperado vira 500 com mensagem genérica, sem detalhes internos na resposta |

Exemplo de código (`CpfTest`): um teste parametrizado roda o mesmo teste para cada valor da lista.

```java
@ParameterizedTest
@NullAndEmptySource
@ValueSource(strings = {
        "529.982.247-26", // dígito verificador errado (o certo é 25)
        "111.111.111-11", // todos os dígitos iguais
        "1234567890",     // 10 dígitos
        "529.982.247-2A", // letra
        " " })
void recusaCpfsInvalidos(String cpf) {
    assertThat(Cpf.isValido(cpf)).isFalse();
}
```

### Exemplos de testes de integração

**`CenariosEnunciadoIT`** tem um teste para cada cenário do JSON de exemplo do enunciado. O nome de cada teste (`@DisplayName`) é o nome do cenário:

1. Agendar no horário de um agendamento cancelado: 201, id 5, fim 08:45
2. Conflito de horário na mesma sala: 409
3. Paciente com dois exames ao mesmo tempo em salas diferentes: 409
4. Agendar em sala inativa: 422
5. Agendar no passado: 422
6. Cadastrar paciente com CPF inválido: 400
7. Cadastrar paciente com CPF já existente (com máscara): 409
8. Cadastrar paciente válido: 201, e o CPF foi gravado só com números no banco
9. Confirmar um agendamento: 200, e o status mudou no banco
10. Transição de status inválida: 422
11. Cancelar sem motivo: 422
12. Agenda do dia na Sala RX 1: 200, ids 1, 2 e 4, com o JSON inteiro igual ao do enunciado

Exemplo de código (cenário 4): a requisição passa pela API inteira, até o PostgreSQL.

```java
@Test
@DisplayName("Agendar em sala inativa")
void cenario04() throws Exception {
    post("/agendamentos", """
            { "pacienteId": 1, "salaId": 4, "tipoExameId": 1, "inicio": "2027-12-10T10:00:00" }""")
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.codigo").value("SALA_INATIVA"))
            .andExpect(jsonPath("$.detail").value("A Sala RX 2 está inativa."));
}
```

Outros exemplos:

| Teste | O que verifica no banco real |
|---|---|
| `AgendamentoRepositoryIT.buscarConflitosNaSala` | Na Sala RX 1 (08:00–08:15, 08:15–08:30 e o cancelado 08:30–08:45): 07:45–08:00 (encosta antes) não conflita; 08:30–08:45 (horário do cancelado) não conflita; 08:10–08:25 conflita com os dois primeiros; 07:00–10:00 conflita com todos, menos o cancelado |
| `AgendamentoRepositoryIT.exameCanceladoDoPacienteNaoConta` | O exame cancelado de um paciente não impede outro exame dele no mesmo horário |
| `AgendamentoRepositoryIT.limitesDoDiaIncluemAMeiaNoiteDoDiaEExcluemADoDiaSeguinte` | Um exame às 00:00 de 10/12 aparece na agenda do dia 10; um às 00:00 de 11/12, não |
| `AgendamentoRepositoryIT.mesmoInicioEmSalasDiferentesDesempataPeloId` | Exames no mesmo horário em salas diferentes saem ordenados pelo id |
| `RestricoesBancoIT.sobreposicaoNaMesmaSalaViolaAConstraintDaSala` | Gravando direto no repositório, sem passar pelo service, o banco barra a sobreposição (`ex_agendamento_sala_sobreposicao`) |
| `RestricoesBancoIT.sobreposicaoComUmCanceladoEPermitida` | O banco aceita um agendamento no horário de um cancelado |
| `RestricoesBancoIT.requisicoesSimultaneasParaOMesmoHorarioCriamUmaSo` | 4 requisições ao mesmo tempo para o mesmo horário: exatamente 1 criada (201) e 3 recusadas (409) |
| `OpenApiIT.documentaAsRotasDoEnunciado` | A documentação Swagger tem exatamente as 7 rotas de negócio |

### Como rodar um teste específico

Uma classe de testes unitários:

```bash
./mvnw test -Dtest=CpfTest
```

Uma classe de testes de integração, sem rodar os unitários (com o banco no ar):

```bash
./mvnw verify -Dtest=nenhum -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=CenariosEnunciadoIT
```

No PowerShell, coloque cada parâmetro `-D...` entre aspas, porque o PowerShell separa o texto no ponto; por exemplo: `.\mvnw.cmd test "-Dtest=CpfTest"`. Para ver o relatório de cada teste, abra os arquivos em `target/surefire-reports` (unitários) e `target/failsafe-reports` (integração).

No Windows, use `.\mvnw.cmd test` e `.\mvnw.cmd verify`. Se o banco não estiver no ar, os testes de integração falham logo no início com a mensagem "Os testes de integração precisam do PostgreSQL local em ...". O banco `agenda_test` vem da opção B (comandos acima) ou, na opção A, do script `docker/init/01-create-test-db.sql`, que roda quando o volume do Docker é criado (se o volume já existia antes desse script, recrie-o com `docker compose down -v`).

Os testes da tela ficam em `frontend/` (`npm test -- --watch=false`).

## Endpoints

| Método | Rota | O que faz | Sucesso | Erros |
|---|---|---|---|---|
| `POST` | `/pacientes` | Cadastra paciente | 201 + `Location` | 400, 409 |
| `GET` | `/pacientes/{id}` | Busca paciente | 200 | 400, 404 |
| `POST` | `/salas` | Cadastra sala | 201 + `Location` | 400, 409 |
| `POST` | `/tipos-exame` | Cadastra tipo de exame | 201 + `Location` | 400 |
| `POST` | `/agendamentos` | Cria agendamento | 201 + `Location` | 400, 404, 409, 422 |
| `PATCH` | `/agendamentos/{id}/status` | Muda o status | 200 | 400, 404, 422 |
| `GET` | `/agendamentos?data=2027-12-10&salaId=1&status=AGENDADO&page=0&size=20` | Agenda do dia (paginada) | 200 | 400 |

**Exemplos.** Como no enunciado, cada exemplo parte da massa inicial: rodados em sequência, um altera o resultado do outro (ex.: depois do cenário 1, a agenda da Sala RX 1 também traz o novo agendamento, id 5). Para voltar à massa inicial, recrie o banco com `docker compose down -v` e `docker compose up -d` e reinicie a aplicação.

Cenário 1, agendar no horário de um agendamento cancelado (201, `id` 5, fim 08:45 calculado pelo servidor):

```bash
curl -i -X POST localhost:8080/agendamentos -H 'Content-Type: application/json' -d '{"pacienteId":3,"salaId":1,"tipoExameId":1,"inicio":"2027-12-10T08:30:00"}'
```

Cenário 2, conflito de horário na mesma sala (409, "A Sala RX 1 já tem um exame entre 08:00 e 08:15."):

```bash
curl -i -X POST localhost:8080/agendamentos -H 'Content-Type: application/json' -d '{"pacienteId":4,"salaId":1,"tipoExameId":1,"inicio":"2027-12-10T08:10:00"}'
```

Cenário 8, cadastrar paciente com CPF mascarado (201, CPF gravado só com números):

```bash
curl -i -X POST localhost:8080/pacientes -H 'Content-Type: application/json' -d '{"nome":"Elisa Martins Costa","cpf":"905.127.386-02","dataNascimento":"1990-05-05","telefone":"(11) 90000-0005"}'
```

Cenário 9, confirmar um agendamento (200):

```bash
curl -i -X PATCH localhost:8080/agendamentos/1/status -H 'Content-Type: application/json' -d '{"status":"CONFIRMADO"}'
```

Cancelar com motivo (200; o horário fica livre para novos agendamentos):

```bash
curl -i -X PATCH localhost:8080/agendamentos/3/status -H 'Content-Type: application/json' -d '{"status":"CANCELADO","motivoCancelamento":"Paciente desmarcou"}'
```

Cenário 12, agenda do dia na Sala RX 1 (200; ids 1, 2 e 4, inclusive o cancelado):

```bash
curl -s 'localhost:8080/agendamentos?data=2027-12-10&salaId=1&page=0&size=20'
```

**Documentação interativa:** com a aplicação rodando, o **Swagger UI** fica em http://localhost:8080/swagger-ui.html e o JSON OpenAPI em http://localhost:8080/v3/api-docs. No "Try it out", os corpos trazem exemplos prontos com os cenários do enunciado. Esses dois caminhos são da ferramenta de documentação (springdoc), e não rotas de negócio: as rotas de negócio são exatamente as 7 da tabela acima.

## Formato de erro

Todo erro segue o `ProblemDetail` (RFC 9457), com as propriedades extras `codigo` (identificador estável para quem consome a API), `timestamp` e, nos erros de validação, `erros`:

```json
{
  "type": "https://agenda-exames/erros/validacao",
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/pacientes",
  "codigo": "VALIDACAO",
  "timestamp": "2026-12-01T10:00:00-03:00",
  "erros": [
    { "campo": "cpf", "mensagem": "CPF inválido." }
  ]
}
```

| Status | Quando | `codigo` possíveis |
|---|---|---|
| 400 | Requisição mal formada ou com campo/parâmetro inválido | `VALIDACAO`, `CORPO_INVALIDO`, `PARAMETRO_OBRIGATORIO`, `PARAMETRO_INVALIDO`, `REQUISICAO_INVALIDA` |
| 404 | Recurso ou rota inexistente | `PACIENTE_NAO_ENCONTRADO`, `SALA_NAO_ENCONTRADA`, `TIPO_EXAME_NAO_ENCONTRADO`, `AGENDAMENTO_NAO_ENCONTRADO`, `ROTA_NAO_ENCONTRADA` |
| 405 | Método HTTP não aceito na rota | `METODO_NAO_PERMITIDO` |
| 409 | Conflito com dados existentes | `CPF_DUPLICADO`, `SALA_DUPLICADA`, `CONFLITO_SALA`, `CONFLITO_PACIENTE`, `CONFLITO` (violação de constraint do banco, em requisições simultâneas) |
| 422 | Requisição bem formada que viola uma regra de negócio | `SALA_INATIVA`, `AGENDAMENTO_NO_PASSADO`, `STATUS_FINAL`, `TRANSICAO_INVALIDA`, `MOTIVO_OBRIGATORIO`, `MOTIVO_NAO_PERMITIDO` |
| 500 | Erro inesperado (mensagem genérica, sem detalhes internos; o erro completo vai para o log) | `ERRO_INTERNO` |

## Decisões

Quando o enunciado deixava algo em aberto, decidi e registrei aqui, com o motivo.

### Stack e arquitetura

- **Java 21 e Spring Boot 3.5:** o enunciado aceita Java 17/21/25 e Spring Boot 3 ou 4; escolhi a combinação LTS mais madura.
- **Sem Lombok e sem MapStruct:** DTOs são `record`s e os mappers são escritos à mão, para que todo o código seja explícito e fácil de explicar.
- **Camadas:**
  - `controller`: HTTP.
  - `service`: regras que dependem de outros dados, e transações.
  - `domain`: entidades com as regras que dependem só delas mesmas, como a transição de status e o cálculo do fim.
  - `repository`, `dto`, `mapper`, `exception` e `config` completam a estrutura.
  - A API nunca expõe entidades JPA, só DTOs.
- **Schema só pelas migrations do Flyway**, com `ddl-auto=validate`: o Hibernate não cria nem altera tabelas, só confere se as entidades batem com o banco (e a aplicação não sobe se divergirem).
- **`open-in-view` desligado:** o acesso ao banco fica dentro das transações do service; as respostas são montadas lá dentro.
- **Mappers como classes com métodos estáticos:** são funções puras, sem estado nem dependências.

### Rotas e HTTP

- **Métodos HTTP** (o enunciado deixa a critério):
  - `POST` para criar, com 201 e header `Location`.
  - `GET` para buscar e listar.
  - `PATCH` em `/agendamentos/{id}/status`, porque altera só uma parte do recurso.
- **`Location` em todo 201, mesmo sem rota de leitura** (salas, tipos e agendamentos): pela RFC 9110, ele *identifica* o recurso criado; sem ele, o recurso criado seria a própria URI da requisição, o que seria incorreto.
- **409 x 422:** 409 quando o pedido conflita com dados existentes (CPF ou nome de sala duplicado, horário ocupado), ou seja, mudando os dados o mesmo pedido passaria; 422 quando o pedido bem formado viola uma regra de negócio (sala inativa, passado, transição de status).
- **Erros no formato `ProblemDetail` (RFC 9457)**, um padrão suportado pelo Spring; o `codigo` permite ao cliente decidir sem comparar textos.
  - O `type` é `https://agenda-exames/erros/<codigo>`, porque com `about:blank` a RFC pede o título padrão em inglês.
- **Uma exceção por categoria** (404, 409, 422), filhas de uma `NegocioException` selada (`sealed`); o `codigo` diferencia as regras, em vez de dezenas de classes quase vazias.
- **Mensagens de validação sempre explícitas em português**, porque as padrão do Hibernate Validator dependem do idioma da JVM.
- **Violação de constraint do banco vira 409 com `codigo` `CONFLITO`**, mesmo quando o caminho normal (pelo service) usaria um código específico: isso só acontece em requisições simultâneas, e o `detail` continua explicando o problema.

### Datas e horários

- **A data/hora atual vem de um bean `Clock` no fuso `America/Sao_Paulo`**, nunca de `LocalDateTime.now()` direto: deixa "não agendar no passado" testável com relógio fixo e independe do fuso do servidor. O Bean Validation (`@PastOrPresent`) usa o mesmo relógio.
- **Datas sem fuso (`LocalDateTime`/`TIMESTAMP`), interpretadas no horário da clínica:** o enunciado usa horários locais sem fuso, e a clínica tem um só local.
- **Segundos e frações do início são descartados** (`08:30:45` vira `08:30:00`), e todas as validações usam o horário já truncado, que é o que será gravado.
- **Formato fixo das datas no JSON** (`1990-05-05` e `2027-12-10T08:00:00`, sempre com segundos), configurado num único lugar (`FormatoDatasJsonModule`).

### Pacientes

- **CPF:**
  - Aceita com ou sem máscara: a normalização remove só pontos e hífen.
  - É recusado se sobrar outro caractere (letra, espaço interno, barra), se tiver menos **ou mais** de 11 dígitos, se tiver todos os dígitos iguais ou se o dígito verificador estiver errado. Regras extras ao enunciado, para não aceitar entradas ambíguas.
  - É gravado só com os números, e a unicidade é sobre os números.
- **CPF em branco gera uma mensagem só** ("O CPF é obrigatório."): o validador de CPF aceita nulo/vazio e deixa o obrigatório para o `@NotBlank`.
- **Nome sem os espaços das pontas; telefone e e-mail em branco viram `null`;** e-mail, se informado, precisa ter formato válido; telefone é texto livre de até 20 caracteres.

### Salas e tipos de exame

- **Nome de sala único sem diferenciar maiúsculas/minúsculas e sem os espaços das pontas** (`" sala rx 1 "` conflita com `"Sala RX 1"`): para quem usa, é a mesma sala. Garantido no service e por um índice único em `lower(nome)`.
- **`ativa` é opcional e vale `true` se omitida:** cadastrar uma sala normalmente é para usá-la; criar uma inativa precisa ser explícito.
- **Tipo de exame sem nome único:** o enunciado não pede.
- **Duração maior que zero garantida no DTO (400), na entidade e no banco (`CHECK`).**

### Agendamentos

- **O fim é sempre calculado no servidor** (início + duração), e todo agendamento nasce `AGENDADO`: a única forma de criar um é a fábrica `Agendamento.agendar(...)`, que não recebe status nem fim.
- **Ordem das validações:** existência (404) → sala ativa (422) → passado (422) → conflito na sala (409) → conflito do paciente (409). As baratas e que dependem só do pedido vêm antes das que consultam o banco.
- **"Não agendar no passado" é validado no service (422), e não com `@Future` (400):** é regra de negócio, com código próprio. Começar exatamente agora é permitido.
- **Sobreposição em intervalos semiabertos `[inicio, fim)`:** conflita quando `existente.inicio < novo.fim` e `existente.fim > novo.inicio`; encostar não conflita, e cancelados não contam. A mensagem cita o primeiro conflito (e, para o paciente, a sala do outro exame).
- **Concorrência resolvida no banco com duas constraints `EXCLUDE`** (por sala e por paciente, ignorando cancelados, com `tsrange` e `btree_gist`): a checagem do service não impede que duas requisições simultâneas passem juntas; o banco barra a segunda, e a violação vira 409.

### Status

- **Máquina de estados no enum `StatusAgendamento` e regra na entidade** (`Agendamento.alterarStatus`): nenhum código consegue deixar um agendamento num estado inválido.
- **Transição para o mesmo status é recusada** (ex.: `AGENDADO -> AGENDADO`): não está entre as permitidas, e aceitá-la responderia "sucesso" sem mudar nada.
- **Status final tem mensagem própria** ("CANCELADO é um status final"), mais clara que uma "transição inválida" genérica.
- **Motivo obrigatório ao cancelar, e recusado nas demais transições** (`MOTIVO_NAO_PERMITIDO`): um motivo numa confirmação indica erro de quem chamou.
- **O PATCH devolve o agendamento completo**, e não só `id` e `status` como no exemplo do enunciado: contém os dois campos e evita uma segunda chamada.
- **Sem regras de data na mudança de status** (ex.: marcar `REALIZADO` antes do horário): o enunciado não pede.

### Agenda do dia

- **`data` obrigatória** (400 se ausente). "Do dia" é `inicio >= data 00:00` e `inicio < data+1 00:00`, o que permite usar os índices em `(inicio)` e `(sala_id, inicio)`.
- **Sem filtro de status, todos aparecem, inclusive `CANCELADO`** (como no cenário 12).
- **Ordenação fixa por início e, no empate, por id:** a rota não aceita `sort` do cliente, porque a ordem é regra do enunciado, e o desempate deixa a paginação estável.
- **Paginação:** `page` padrão 0 (mínimo 0) e `size` padrão 20 (mínimo 1, **máximo 100**); valores fora dos limites dão 400, em vez de serem ajustados em silêncio.
- **`salaId` inexistente devolve página vazia (200):** é um filtro, não a busca de uma sala.
- **Página própria (`PaginaResponse`)** com os campos do enunciado, em vez de expor o `Page` do Spring. Filtros com JPA Specifications e relações carregadas no mesmo `SELECT` (sem N+1).

### Banco, massa e testes

- **Massa inicial separada do schema** (`db/seed`), para poder desligá-la sem mexer em código. Após os inserts com id explícito, as sequences são ajustadas, para o próximo paciente e o próximo agendamento receberem id 5, como os cenários esperam.
- **Testes de integração no PostgreSQL local** (banco `agenda_test` do mesmo `docker compose`), sem H2 nem Testcontainers, como o enunciado pede ("PostgreSQL local"); o H2 nem suportaria as constraints `EXCLUDE`.
- **Cada teste de integração parte da massa inicial** (`flyway.clean()` + `flyway.migrate()` antes de cada um, com o `clean` liberado só no perfil de teste); `@Transactional` com rollback não serviria, porque não devolve os valores das sequences.
- **Relógio fixo nos testes de integração**, para a massa de 2027 não "vencer" com o tempo.

### Documentação e tela

- **springdoc-openapi 2.10.0** (a linha 2.x é a do Spring Boot 3). A documentação fica em interfaces (`*Api`) implementadas pelos controllers, que também declaram a validação de entrada, porque o Bean Validation não permite acrescentar restrições num método que implementa outro.
- **Angular 21 + PrimeNG 21** (e não 22): a partir da versão 22 o PrimeNG exige uma chave de licença; a 21 é MIT.
- **Filtro de salas da tela sem `GET /salas`:** as opções são as salas distintas dos agendamentos do dia (uma chamada à agenda com `size=100`), e quem filtra é a API. Limitação: salas sem agendamento no dia não aparecem. Assim o backend tem exatamente as rotas do enunciado.
- **Proxy do `npm start` em vez de CORS:** para o navegador, tela e API ficam na mesma origem.

## O que eu faria com mais tempo

- **Rotas de consulta e manutenção** de salas, tipos de exame e pacientes (listar, editar, desativar), incluindo um `GET /salas` para o filtro da tela.
- **Regras de data na mudança de status:** só permitir `REALIZADO` depois do início do exame; impedir confirmar ou cancelar um exame que já passou.
- **Horário de funcionamento da clínica** (e de cada sala) como regra de agendamento.
- **Remarcação** como operação própria, mantendo o histórico, em vez de cancelar e criar outro agendamento.
- **Concorrência otimista (`@Version`) no agendamento:** hoje, duas mudanças de status simultâneas no mesmo agendamento seguem "a última gravação vence".
- **Histórico e auditoria das mudanças de status** (quem, quando, de qual para qual status).
- **Autenticação e autorização** (ex.: Spring Security com JWT).
- **CI no GitHub Actions** rodando `./mvnw verify` com um PostgreSQL como serviço, e **Testcontainers** para os testes de integração não dependerem de um banco já no ar.
- **Imagem Docker da aplicação** e um `docker compose` que suba banco, API e tela juntos.
- **Observabilidade:** Spring Boot Actuator (health check e métricas) e logs estruturados.

## Uso de IA

Utilizei ferramentas de IA como apoio de desenvolvimento durante a construção do projeto, sempre mantendo a autoria das decisões arquiteturais, a revisão do código gerado e a validação do comportamento da aplicação.

- **Separação de problemas, pastas e divisão de arquivos:** a IA ajudou a estruturar e refinar a organização em camadas (`controller`, `service`, `domain`, `repository`, `dto`, `mapper`, `exception`, `validation` e `config`), bem como a separação entre migrations, seed do Flyway e suítes de testes (`*Test` e `*IT`), buscando manter cada responsabilidade bem delimitada e legível.
- **Partes da programação:** contei com o apoio da IA na escrita de trechos repetitivos ou estruturais, na implementação de validações (como normalização e validação de CPF), na montagem de consultas/especificações, na configuração de serialização de datas e no tratamento padronizado de erros (`ProblemDetail`), sempre ajustando os pontos em que preferi outra abordagem ou regra específica.
- **Testes:** a IA aajudou na estruturação e na criação de cenários de testes unitários com JUnit 5, Mockito e de testes de integração com o PostgreSQL para validar regras de conflito, paginação, constraints de banco e contratos da API.
- **Em resumo:** A IA me ajudou na parte da organização e estruturação das camadas do projeto, na parte do código ela me ajudou a gerar testes unitários e de integração e também na parte que envolviam trechos repetitivos, validação de erros tudo de acordo com o que eu ia desenvolvendo.
- **Revisão e responsabilidade:** todo código sugerido foi lido, revisado e testado na prática (com execução das suítes de testes, chamadas HTTP e conferência das regras do enunciado).

## Estrutura do projeto

```
.
├── docker-compose.yml          PostgreSQL 16 (bancos agenda e agenda_test)
├── docker/init/                script que cria o banco agenda_test
├── pom.xml / mvnw              build Maven (com o Maven Wrapper)
├── preparar-ambiente.cmd/.sh   preparação automática do ambiente (Windows / Mac e Linux)
├── scripts/                    script PowerShell usado pelo preparar-ambiente.cmd
├── src/main/java/br/com/agendaexames/
│   ├── controller/             rotas HTTP e interfaces *Api (documentação OpenAPI + validação de entrada)
│   ├── service/                regras que dependem de outros dados e transações
│   ├── domain/                 entidades JPA, StatusAgendamento (máquina de estados) e Cpf
│   ├── repository/             Spring Data JPA, consultas de conflito e Specifications da agenda
│   ├── dto/                    records de request e response
│   ├── mapper/                 conversão entidade <-> DTO
│   ├── exception/              exceções de negócio e o handler global (ProblemDetail)
│   ├── validation/             anotação @CpfValido
│   └── config/                 Clock, formato das datas, Bean Validation e OpenAPI
├── src/main/resources/
│   ├── application.yml
│   ├── db/migration/           schema (Flyway)
│   └── db/seed/                massa inicial do enunciado (Flyway)
├── src/test/java/br/com/agendaexames/
│   ├── ...                     testes unitários (*Test), no mesmo pacote do código testado
│   └── integracao/             testes de integração (*IT) com o PostgreSQL local
└── frontend/                   tela Angular + PrimeNG (agenda do dia)
```
