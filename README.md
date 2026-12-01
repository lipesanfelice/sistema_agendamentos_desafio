# Agenda de Exames

API REST de agenda de exames para uma clínica fictícia de diagnóstico por imagem, que agenda pacientes em salas sem conflitos de horário.

## Pré-requisitos

- Java 21
- Docker (com Docker Compose)

O Maven não precisa estar instalado: o projeto usa o Maven Wrapper (`./mvnw`).

## Como subir o banco e rodar a aplicação

## Documentação da API (Swagger)

Com a aplicação rodando:

- **Swagger UI:** http://localhost:8080/swagger-ui.html. Cada rota tem descrição, parâmetros e todos os códigos de resposta possíveis. No "Try it out", os corpos de `POST /pacientes`, `POST /agendamentos` e `PATCH /agendamentos/{id}/status` trazem exemplos prontos com os cenários do enunciado.
- **OpenAPI (JSON):** http://localhost:8080/v3/api-docs

Esses dois caminhos são da ferramenta de documentação (springdoc), e não rotas de negócio. As rotas de negócio são exatamente as do enunciado: `/pacientes`, `/pacientes/{id}`, `/salas`, `/tipos-exame`, `/agendamentos`, `/agendamentos/{id}/status` e a agenda do dia em `GET /agendamentos`.

## Tela da agenda (frontend, opcional)

Uma tela em Angular com PrimeNG, na pasta [`frontend/`](frontend/README.md), mostra a agenda do dia e permite filtrar por sala e por status. Com o backend rodando:

```bash
cd frontend && npm install && npm start
```

Abra http://localhost:4200 e clique em "Ver dia de exemplo (10/12/2027)".

## Como rodar os testes

Há dois tipos de teste:

| Comando | O que roda | Precisa do banco? |
|---|---|---|
| `./mvnw test` | Testes unitários (`*Test.java`, JUnit 5 + Mockito e `@WebMvcTest`): regras de negócio, validações, controllers e tratamento de erros. | Não |
| `./mvnw verify` | Os unitários e depois os testes de integração (`*IT.java`), que sobem a aplicação inteira contra o PostgreSQL local, no banco `agenda_test`. | Sim |

Para os testes de integração, suba o banco antes:

```bash
docker compose up -d
./mvnw verify
```

Se o banco não estiver no ar, os testes de integração falham logo no início com a mensagem: "Os testes de integração precisam do PostgreSQL local em jdbc:postgresql://localhost:5432/agenda_test. Suba o banco com "docker compose up -d"...". O banco `agenda_test` é criado pelo `docker/init/01-create-test-db.sql` na primeira vez que o volume do Docker é criado. Se o volume já existia antes disso, recrie-o com `docker compose down -v && docker compose up -d`. A URL pode ser trocada pela variável de ambiente `DB_TEST_URL`.

Os testes de integração cobrem:

- **`CenariosEnunciadoIT`:** os 12 cenários do JSON de exemplo do enunciado, pela API HTTP, com o nome de cada cenário no `@DisplayName`.
- **`AgendamentoRepositoryIT`:** a regra de sobreposição no banco real (encostar não conflita, cancelado não conta, intervalos parciais, contidos e que contêm) e os filtros, a ordenação, os limites do dia e a paginação da agenda.
- **`RestricoesBancoIT`:** as `EXCLUDE` constraints barrando sobreposições gravadas direto pelo repositório, e requisições simultâneas para o mesmo horário (exatamente uma é criada; as outras recebem 409).

## Decisões

### Stack e infraestrutura

- **Java 21 (LTS) e Spring Boot 3.5.x.** O enunciado aceita Java 17/21/25 e Spring Boot 3 ou 4; escolhi a combinação mais madura.
- **Sem Lombok e sem MapStruct** (opcionais no enunciado): DTOs são `record`s e os mappers são escritos à mão, para que todo o código seja explícito.
- **Schema só pelas migrations do Flyway**, com `spring.jpa.hibernate.ddl-auto=validate`: o Hibernate não cria nem altera tabelas, apenas confere se as entidades batem com o banco.
- **Massa inicial separada do schema** (`db/seed`), para poder ser desligada em produção trocando `spring.flyway.locations`. Após os inserts com id explícito, as sequences são ajustadas para que o próximo paciente e o próximo agendamento recebam id 5, como os cenários esperam.
- **A data/hora atual vem de um bean `Clock`** no fuso `America/Sao_Paulo`, nunca de `LocalDateTime.now()` direto. Isso deixa o "não agendar no passado" testável com relógio fixo e independe do fuso do servidor.

### Modelagem

- **Conflito de horário validado em duas camadas.** O service consulta os conflitos antes de gravar e devolve a mensagem detalhada. O banco tem duas `EXCLUDE` constraints parciais (por sala e por paciente, ignorando cancelados), com `tsrange(inicio, fim, '[)')`, que garantem a regra mesmo com duas requisições simultâneas.
- **Intervalo semiaberto `[inicio, fim)`**: um exame que termina às 09:15 não conflita com outro que começa às 09:15.
- **Nome de sala único sem diferenciar maiúsculas/minúsculas** (índice único em `lower(nome)`).

### Erros

- **Formato único: `ProblemDetail` (RFC 9457)**, com as propriedades extras `codigo` (identificador estável para quem consome a API), `timestamp` e, nas validações, `erros: [{campo, mensagem}]`.
- **Status HTTP:**
  - 400: requisição mal formada ou com campo/parâmetro inválido.
  - 404: recurso inexistente.
  - 409: conflito com dados existentes (CPF ou nome de sala duplicado, sobreposição de horário).
  - 422: requisição bem formada que viola uma regra de negócio (sala inativa, agendamento no passado, transição de status inválida).
  - 500: erro inesperado, com mensagem genérica e sem detalhes internos; o stack trace vai só para o log.
- **`type` do ProblemDetail** é a URI `https://agenda-exames/erros/<codigo>`. Usei uma URI própria em vez de `about:blank` porque a RFC recomenda que, com `about:blank`, o `title` seja a frase padrão do HTTP em inglês, e aqui os títulos estão em português.
- **Uma exceção por categoria, não por regra:** `RecursoNaoEncontradoException` (404), `ConflitoException` (409) e `RegraNegocioException` (422), todas filhas de `NegocioException`, que é `sealed`. O campo `codigo` diferencia cada regra.
- **404 com concordância de gênero:** em vez de um construtor genérico `(recurso, id)`, há fábricas por recurso (`RecursoNaoEncontradoException.sala(9)` gera "Sala 9 não encontrada.").
- **Mensagens de Bean Validation sempre explícitas em português** (`message = "..."`). As mensagens padrão do Hibernate Validator dependem do locale da JVM, e o servidor costuma rodar em inglês.
- **Um item por campo em `erros`**, em ordem alfabética. Se o mesmo campo tiver dois erros, as mensagens são unidas no mesmo item.
- **Violação de constraint no banco vira 409** com mensagem traduzida pelo nome da constraint. O Hibernate 6.6 não extrai o nome em violações de `EXCLUDE` (SQLState 23P01), então nesse caso o nome é procurado na mensagem do PostgreSQL.
- **O `codigo` dessas violações é sempre `CONFLITO`**, mesmo quando o service, no caminho normal, usaria um código específico para o mesmo problema. Esse caminho só acontece em corrida entre requisições simultâneas, e o `status` 409 e o `detail` continuam dizendo o que houve.
- **Corpo com valor de tipo errado:** para enum, a mensagem lista os valores aceitos; para data, informa o formato esperado; para os demais tipos (ex.: `"pacienteId": "abc"`), informa o valor e o campo (`"Valor 'abc' inválido para pacienteId."`). JSON quebrado ou corpo ausente recebem a mensagem genérica "Corpo da requisição ausente ou malformado.".
- **Exceções do Spring MVC sem tradução própria** (ex.: 415, tipo de conteúdo não suportado) também recebem `codigo` (`REQUISICAO_INVALIDA` para 4xx) e `timestamp`, mantendo o formato único.

### Pacientes

- **Rotas:** `POST /pacientes` (201 com header `Location` e o paciente no corpo) e `GET /pacientes/{id}` (200). Não há listagem, alteração nem exclusão, porque o enunciado não pede.
- **CPF:** a normalização remove só pontos e hífen. Se sobrar qualquer outro caractere (letra, espaço interno, barra), o CPF é inválido. Também são recusados CPFs com menos ou mais de 11 dígitos, com todos os dígitos iguais ou com dígito verificador errado. É gravado só com os números, e a unicidade é sobre os números (`168.995.350-09` é o mesmo CPF que `16899535009`).
- **`@CpfValido` aceita nulo/em branco**, porque quem cuida do obrigatório é o `@NotBlank`. Assim, um CPF vazio gera uma mensagem só ("O CPF é obrigatório."), e não duas.
- **"Data de nascimento não pode estar no futuro" usa o relógio da aplicação.** O `@PastOrPresent` usaria o relógio e o fuso da JVM; um `ValidationConfigurationCustomizer` faz o Bean Validation usar o bean `Clock` (fuso da clínica). Hoje é permitido.
- **Normalização dos textos:** o nome perde os espaços das pontas; telefone e e-mail em branco viram `null`, já que são opcionais. O e-mail, se informado, só precisa ter formato válido; o telefone é texto livre de até 20 caracteres.
- **Mappers como classes `final` com métodos estáticos:** são funções puras, sem estado nem dependências, então não precisam ser beans do Spring.

### Salas e tipos de exame

- **Rotas:** só `POST /salas` e `POST /tipos-exame` (201), porque o enunciado não pede leitura, alteração nem exclusão desses recursos.
- **Nome da sala único sem diferenciar maiúsculas/minúsculas e sem os espaços das pontas:** `"  sala rx 1 "` conflita com `"Sala RX 1"` (409, `SALA_DUPLICADA`). O nome é gravado sem os espaços das pontas, para que o índice único do banco (`lower(nome)`) e a checagem do service (`existsByNomeIgnoreCase`) comparem a mesma coisa. Espaços internos não são alterados.
- **`ativa` é opcional no cadastro e vale `true` se omitida:** quem cadastra uma sala normalmente vai usá-la; criar uma sala inativa é o caso especial e precisa ser dito explicitamente (`"ativa": false`).
- **Nome do tipo de exame obrigatório e sem unicidade**, porque o enunciado não pede. A duração positiva é garantida em três lugares: no DTO (`@Positive`, 400 com mensagem clara), na entidade (`IllegalArgumentException`, para que nunca exista em memória um tipo de exame inválido) e no banco (`CHECK`).
- **Header `Location` em todo 201, mesmo sem rota de leitura.** `POST /salas` devolve `Location: /salas/{id}` e `POST /tipos-exame` devolve `Location: /tipos-exame/{id}`, embora não exista `GET` para eles. Pela RFC 9110, o `Location` de um 201 *identifica* o recurso criado, não promete que ele pode ser lido. Sem o header, a RFC diz que o recurso criado seria a própria URI da requisição (`/salas`), o que seria incorreto. Assim todo `POST` da API se comporta igual. Se um dia houver `GET /salas/{id}`, o link passa a funcionar sem mudar o contrato.

### Criação de agendamentos

- **O fim é sempre calculado no servidor** (início + duração do tipo de exame); o request não tem campo `fim`. Todo agendamento nasce `AGENDADO`: a única forma de criar um é a fábrica `Agendamento.agendar(...)`, que não recebe status.
- **Datas sem fuso (`LocalDateTime`), interpretadas no horário da clínica** (`America/Sao_Paulo`). Segundos e frações do início são descartados (`08:30:45` vira `08:30:00`). Todas as validações usam o horário já truncado, que é o que será gravado.
- **"Não agendar no passado" é regra de negócio (422), validada no service com o `Clock`**, e não com `@Future` no DTO, para ter código e status próprios. Começar exatamente no instante atual é permitido.
- **Ordem das validações:**
  1. Paciente, sala e tipo de exame existem (404).
  2. A sala está ativa (422).
  3. O início não está no passado (422).
  4. Não há conflito na sala (409).
  5. Não há conflito do paciente (409).

  As validações baratas e que só dependem do próprio pedido vêm antes das que consultam outros agendamentos. Em conflito, só o primeiro problema é informado.
- **Sobreposição:** dois intervalos semiabertos `[inicio, fim)` se sobrepõem quando `existente.inicio < novo.fim` e `existente.fim > novo.inicio`. Encostar (`fim == inicio`) não é conflito, e agendamentos cancelados não contam. Quando há mais de um conflito, a mensagem cita o de início mais cedo.
- **Conflito do paciente em qualquer sala:** a mensagem cita a sala do outro exame ("...entre 09:00 e 09:30 na Sala US 1.").
- **Concorrência:** a checagem do service não impede que duas requisições simultâneas passem juntas. As `EXCLUDE` constraints do banco garantem a regra, e a violação vira 409 (`CONFLITO`). O service grava com `saveAndFlush`, para que essa violação aconteça dentro do método e da transação.

### Status do agendamento

- **Rota:** `PATCH /agendamentos/{id}/status` com `{"status": "...", "motivoCancelamento": "..."}`. Responde 200 com o agendamento completo: o exemplo do enunciado mostra só `id` e `status`, e a resposta completa contém os dois e evita uma segunda chamada.
- **Máquina de estados no enum `StatusAgendamento`:** `AGENDADO -> CONFIRMADO | CANCELADO`, `CONFIRMADO -> REALIZADO | CANCELADO`; `REALIZADO` e `CANCELADO` são finais. A regra de transição mora na entidade (`Agendamento.alterarStatus`), não no service.
- **Transição para o mesmo status é recusada** (ex.: `AGENDADO -> AGENDADO`), como qualquer transição fora da lista.
- **Status final tem mensagem própria:** tentar sair de `CANCELADO` ou `REALIZADO` responde "Não é possível alterar o status: CANCELADO é um status final." (`STATUS_FINAL`), e não uma "transição inválida" genérica (`TRANSICAO_INVALIDA`, que lista os destinos permitidos).
- **Motivo:** obrigatório ao cancelar (nulo ou em branco é recusado) e gravado sem os espaços das pontas. Informar um motivo numa transição que não seja para `CANCELADO` é recusado (`MOTIVO_NAO_PERMITIDO`); motivo em branco nesse caso é tratado como ausente.
- **Todas essas recusas são 422** (pedido bem formado que viola uma regra). Status ausente ou com valor desconhecido é 400.
- **Cancelar libera o horário** para novos agendamentos. A mudança de status não verifica conflitos, porque nenhuma transição reativa um agendamento cancelado.
- **Sem regras de data na mudança de status:** o enunciado não pede, então é possível, por exemplo, marcar `REALIZADO` antes do horário do exame (ver "O que eu faria com mais tempo").

### Agenda do dia

- **Rota:** `GET /agendamentos?data=2027-12-10&salaId=1&status=AGENDADO&page=0&size=20`. A `data` é obrigatória (400 se ausente); `salaId` e `status` são filtros opcionais.
- **"Do dia"** é `inicio >= data 00:00` e `inicio < data+1 00:00`. Compara a coluna diretamente com os dois limites, o que permite usar os índices em `(inicio)` e `(sala_id, inicio)`. Converter `inicio` para data no SQL impediria isso.
- **Sem filtro de status, todos os status aparecem, inclusive `CANCELADO`** (como no cenário 12 do enunciado).
- **Ordenação fixa por início e, no empate, por id**, para a paginação ser estável. O cliente escolhe só a página e o tamanho: a rota não recebe um `Pageable`, porque ele aceitaria `sort` de fora (um `?sort=` é ignorado).
- **Paginação:** `page` padrão 0 (mínimo 0), `size` padrão 20 (mínimo 1, máximo 100). Valores fora dos limites são recusados com 400, e não ajustados em silêncio.
- **`salaId` inexistente devolve página vazia (200)**, e não 404: é um filtro, não a busca de uma sala.
- **Filtros com JPA Specifications** (`AgendamentoSpecs`): cada filtro só entra no `WHERE` quando é informado, em vez de uma consulta fixa com `(:salaId IS NULL OR ...)`.
- **Sem N+1:** paciente, sala e tipo de exame vêm no mesmo `SELECT` da página (`@EntityGraph`), e a contagem para o total roda separada e sem joins (e só quando necessária).

### Documentação OpenAPI

- **springdoc-openapi 2.10.0:** a linha 2.x é a do Spring Boot 3 (a 3.x é para o Spring Boot 4), e a 2.10.0 é construída contra o Spring Boot 3.5.16, a mesma versão do projeto. Preferi a 2.10.0 à 2.10.1 por ser mais antiga e já testada (a 2.10.1 tinha dias de publicação).
- **A documentação fica em interfaces (`PacienteApi`, `SalaApi`, `TipoExameApi`, `AgendamentoApi`) implementadas pelos controllers**, para não poluir os controllers com dezenas de linhas de anotações. Essas interfaces são o contrato HTTP de cada recurso: além da documentação, declaram a validação de entrada (`@Valid` nos corpos, `@Min`/`@Max` em `page` e `size`). A validação precisa ficar ali porque, pela especificação do Bean Validation, um método que implementa outro não pode acrescentar restrições nem `@Valid` aos parâmetros (o Hibernate Validator recusa com o erro HV000151). Os controllers ficam só com o mapeamento das rotas e a chamada ao service.
- **O schema `ProblemDetail` da documentação foi reescrito** (`OpenApiConfig`) para mostrar o JSON real dos erros (`codigo`, `timestamp` e `erros` no nível de cima). O schema gerado automaticamente mostraria um objeto aninhado `properties`, que não existe na resposta.

### Tela (frontend)

- **Angular 21 + PrimeNG 21 (e não as versões 22 mais recentes).** A partir da versão 22, o PrimeNG deixou de ser MIT e passou a exigir uma chave de licença PrimeUI (gratuita para pessoa física, mas com cadastro e renovação anual; sem a chave, pode exibir um aviso de licença). O PrimeNG 21, o tema `@primeuix/themes` 2 e o `primeicons` 7 continuam MIT, e o PrimeNG 21 exige o Angular 21, que segue com suporte (LTS). Assim, quem clonar o repositório roda a tela sem cadastro nem chave.
- **Nenhuma rota nova no backend para a tela.** Sem `GET /salas`, as opções do filtro de sala são as salas distintas dos agendamentos do dia: ao trocar a data, a tela chama `GET /agendamentos?data=...&size=100` sem filtros e monta a lista (em ordem alfabética). Ao escolher uma sala, quem filtra é a API (`salaId`). Limitação: salas sem agendamento no dia não aparecem no filtro (o que é coerente, já que não haveria o que mostrar), e um dia com mais de 100 agendamentos mostraria só as salas dos 100 primeiros.
- **Proxy do servidor de desenvolvimento em vez de CORS:** o `npm start` encaminha `/agendamentos` para `http://localhost:8080`. Para o navegador, a tela e a API estão na mesma origem (`localhost:4200`), então não há requisição entre origens e o backend não precisa liberar CORS. Em produção, o mesmo efeito vem de servir a tela e a API atrás do mesmo domínio (ex.: um proxy reverso).
- **Horários exibidos direto da string da API**, sem converter para `Date`: `new Date("2027-12-10T08:00:00")` seria interpretado no fuso do navegador, e `new Date("2027-12-10")` seria meia-noite UTC (21:00 do dia anterior no Brasil). A data escolhida no calendário vira `yyyy-MM-dd` pelos campos locais, e não por `toISOString()`, que converte para UTC.
- **Paginação e ordenação pela API:** a tabela é "lazy" (cada troca de página chama a API); as colunas não são ordenáveis, porque a ordem (horário de início) é regra da API.
- **Orçamento do bundle** ajustado para 1,2 MB (aviso) e 1,5 MB (erro): o padrão do Angular (500 kB/1 MB) é estourado pela tabela e pelo tema do PrimeNG, que gera o CSS em tempo de execução. Comprimido, o pacote inicial tem cerca de 190 kB.

### Testes

- **Testes de integração no PostgreSQL local** (banco `agenda_test` do mesmo `docker compose`), sem H2 nem Testcontainers, como o enunciado pede. Rodam com o `maven-failsafe-plugin` em `./mvnw verify`; o `./mvnw test` roda só os unitários e não precisa de banco.
- **Cada teste de integração parte da massa inicial:** antes de cada um, o schema é apagado e recriado pelas migrations (`flyway.clean()` + `flyway.migrate()`). O `clean` só é liberado no perfil de teste (`spring.flyway.clean-disabled=false` em `application-it.yml`). Custa algumas dezenas de milissegundos por teste, o que é aceitável com 4 tabelas. Não usei `@Transactional` com rollback porque os cenários dependem dos ids (o próximo paciente e o próximo agendamento são 5), e o rollback não devolve os valores consumidos das sequences; e o teste de concorrência precisa de commits de verdade. Com um schema grande, a alternativa seria `TRUNCATE ... RESTART IDENTITY` e reinserir a massa.
- **Relógio fixo nos testes de integração** (01/12/2026 10:00, horário da clínica): sem isso, a massa inicial (10/12/2027) deixaria de ser futura em 2028 e os cenários começariam a falhar sozinhos.

### Formatos e paginação

- **Datas na saída do JSON** com formato fixo em toda a API, configurado num único lugar (`FormatoDatasJsonModule`): `LocalDate` como `1990-05-05` e `LocalDateTime` como `2027-12-10T08:00:00`, sempre com segundos e sem fração. Na entrada, o JSON aceita o ISO padrão, e os parâmetros de query (`?data=2027-12-10`) usam `spring.mvc.format.date=iso`.
- **Paginação com `PaginaResponse<T>`** (`conteudo`, `pagina`, `tamanho`, `totalElementos`, `totalPaginas`) em vez de expor o `Page` do Spring, cujo JSON é detalhe interno do framework.

## O que eu faria com mais tempo

- **Regras de data na mudança de status**, que o enunciado não pede e por isso não implementei: só permitir `REALIZADO` depois do início do exame, e impedir cancelar ou confirmar um exame que já passou.
- **Controle de concorrência otimista (`@Version`) no agendamento:** hoje, duas mudanças de status simultâneas no mesmo agendamento (ex.: uma confirma e outra cancela) seguem a regra "a última gravação vence". Com `@Version`, a segunda receberia 409 e precisaria recarregar o agendamento.
- **Rota `GET /salas`** para o filtro de sala da tela listar todas as salas ativas, inclusive as sem agendamento no dia (hoje elas vêm dos agendamentos do dia, porque o enunciado lista exatamente as rotas a implementar).
- **Histórico das mudanças de status** (quem mudou, quando, de qual para qual status), para auditoria.

## Uso de IA
