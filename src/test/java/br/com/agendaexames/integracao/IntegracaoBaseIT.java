package br.com.agendaexames.integracao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Base dos testes de integração: aplicação inteira (@SpringBootTest) contra o PostgreSQL LOCAL,
 * no banco agenda_test (perfil "it"). Rodam com "./mvnw verify" (failsafe, classes *IT).
 *
 * PRÉ-REQUISITO: o banco precisa estar no ar ANTES de rodar: "docker compose up -d".
 * Sem ele, o @BeforeAll abaixo falha logo de início com uma mensagem dizendo isso.
 *
 * ISOLAMENTO: o enunciado diz que cada cenário parte da massa inicial, sem depender dos anteriores.
 * Por isso, antes de CADA teste, o schema é apagado e recriado pelas migrations (clean + migrate).
 * - Custo: algumas dezenas de milissegundos por teste, aceitável com 4 tabelas e uma massa pequena.
 * - Por que não @Transactional com rollback: os cenários dependem dos ids (o próximo paciente e o próximo
 *   agendamento devem ser 5), e o rollback não devolve os valores já consumidos das sequences. Além disso,
 *   o teste de concorrência precisa de commits de verdade.
 * - Alternativa com schema grande: TRUNCATE ... RESTART IDENTITY das tabelas e reinserção da massa,
 *   evitando recriar tabelas, índices e constraints a cada teste.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("it")
@Import(RelogioFixoIT.class)
public abstract class IntegracaoBaseIT {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private Flyway flyway;

    @BeforeAll
    static void exigirBancoNoAr() {
        String url = System.getenv().getOrDefault("DB_TEST_URL", "jdbc:postgresql://localhost:5432/agenda_test");
        String usuario = System.getenv().getOrDefault("DB_USERNAME", "agenda");
        String senha = System.getenv().getOrDefault("DB_PASSWORD", "agenda");
        try (Connection conexao = DriverManager.getConnection(url, usuario, senha)) {
            // Conectou: o banco está no ar.
        } catch (SQLException e) {
            throw new IllegalStateException("Os testes de integração precisam do PostgreSQL local em " + url
                    + ". Suba o banco com \"docker compose up -d\" e rode \"./mvnw verify\" de novo."
                    + " (Para rodar só os testes unitários, sem banco: \"./mvnw test\".)", e);
        }
    }

    @BeforeEach
    void recriarBancoComAMassaInicial() {
        flyway.clean();
        flyway.migrate();
    }
}
