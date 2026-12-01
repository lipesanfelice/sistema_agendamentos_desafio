# Agenda do dia (frontend)

Tela em Angular 21 com PrimeNG 21 que mostra a agenda do dia da API e permite filtrar por sala (e por status).

## Pré-requisitos

- Node.js LTS (testado com o Node 22 e o npm 10)
- O backend rodando em http://localhost:8080 (veja o README da raiz: `docker compose up -d` e `./mvnw spring-boot:run`)

## Como rodar

```bash
npm install
```

```bash
npm start
```

Abra http://localhost:4200 e clique em **"Ver dia de exemplo (10/12/2027)"** para ver a massa inicial do enunciado.

O `npm start` usa o `proxy.conf.json`: as chamadas a `/agendamentos` feitas pela tela são encaminhadas ao backend em `http://localhost:8080`.

## Testes e build

```bash
npm test -- --watch=false
```

```bash
npm run build
```

Os testes usam Vitest (o executor padrão do Angular 21) e não precisam do backend.
