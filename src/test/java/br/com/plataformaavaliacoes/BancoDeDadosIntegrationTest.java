package br.com.plataformaavaliacoes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class BancoDeDadosIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCriaOSchemaDaAplicacaoEAplicaAsMigracoes() {
        Integer migracoesAplicadas = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM avaliacoes.flyway_schema_history WHERE success", Integer.class);

        assertThat(migracoesAplicadas).isPositive();
    }

    @Test
    void conexaoUsaOSchemaDaAplicacaoPorPadrao() {
        String schemaAtual = jdbcTemplate.queryForObject("SELECT current_schema()", String.class);

        assertThat(schemaAtual).isEqualTo("avaliacoes");
    }
}
