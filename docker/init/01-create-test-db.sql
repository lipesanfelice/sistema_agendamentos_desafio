-- Executado pelo entrypoint do PostgreSQL apenas na primeira inicialização do volume.
-- Cria o banco usado pelos testes de integração (mvn verify), separado do banco da aplicação.
CREATE DATABASE agenda_test OWNER agenda;
