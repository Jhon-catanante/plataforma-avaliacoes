package br.com.plataformaavaliacoes;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@TesteDeIntegracao
class BancoDeDadosIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCriaOSchemaDaAplicacaoEAplicaAsMigracoes() {
        Integer migracoesAplicadas = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM avaliacoes.flyway_schema_history WHERE success", Integer.class);

        assertThat(migracoesAplicadas).isGreaterThanOrEqualTo(2);
    }

    @Test
    void conexaoUsaOSchemaDaAplicacaoPorPadrao() {
        String schemaAtual = jdbcTemplate.queryForObject("SELECT current_schema()", String.class);

        assertThat(schemaAtual).isEqualTo("avaliacoes");
    }

    @Test
    void todasAsTabelasDaAplicacaoTemRowLevelSecurityAtivo() {
        Integer tabelasSemRls = jdbcTemplate.queryForObject("""
                SELECT count(*) FROM pg_tables
                 WHERE schemaname = 'avaliacoes' AND tablename <> 'flyway_schema_history' AND NOT rowsecurity
                """, Integer.class);

        assertThat(tabelasSemRls).isZero();
    }
}
