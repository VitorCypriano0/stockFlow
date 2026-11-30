package br.com.stockflow.infra;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class UnicidadePorEmpresaMigration implements ApplicationRunner {

    private static final String POSTGRESQL = "PostgreSQL";

    private final JdbcTemplate jdbcTemplate;

    public UnicidadePorEmpresaMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String databaseProduct = jdbcTemplate.execute(
                (ConnectionCallback<String>) connection -> connection.getMetaData().getDatabaseProductName()
        );
        if (!POSTGRESQL.equalsIgnoreCase(databaseProduct)) {
            return;
        }

        migrarRestricao("itens", "codigo", "uk_itens_empresa_codigo");
        migrarRestricao("fornecedores", "cnpj", "uk_fornecedores_empresa_cnpj");
    }

    private void migrarRestricao(String tabela, String coluna, String nomeRestricaoComposta) {
        removerUnicidadeGlobal(tabela, coluna);
        if (!existeUnicidadeComposta(tabela, coluna)) {
            jdbcTemplate.execute("ALTER TABLE " + identificador(tabela)
                    + " ADD CONSTRAINT " + identificador(nomeRestricaoComposta)
                    + " UNIQUE (\"empresa_id\", " + identificador(coluna) + ")");
        }
    }

    private void removerUnicidadeGlobal(String tabela, String coluna) {
        List<String> restricoes = jdbcTemplate.query("""
                SELECT tc.constraint_name
                FROM information_schema.table_constraints tc
                JOIN information_schema.key_column_usage kcu
                  ON tc.constraint_catalog = kcu.constraint_catalog
                 AND tc.constraint_schema = kcu.constraint_schema
                 AND tc.constraint_name = kcu.constraint_name
                 AND tc.table_catalog = kcu.table_catalog
                 AND tc.table_schema = kcu.table_schema
                 AND tc.table_name = kcu.table_name
                WHERE tc.constraint_schema = current_schema()
                  AND tc.table_name = ?
                  AND tc.constraint_type = 'UNIQUE'
                GROUP BY tc.constraint_name
                HAVING COUNT(*) = 1 AND MAX(kcu.column_name) = ?
                """, (resultado, linha) -> resultado.getString("constraint_name"), tabela, coluna);

        for (String restricao : restricoes) {
            jdbcTemplate.execute("ALTER TABLE " + identificador(tabela)
                    + " DROP CONSTRAINT " + identificador(restricao));
        }
    }

    private boolean existeUnicidadeComposta(String tabela, String coluna) {
        Boolean existe = jdbcTemplate.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                    FROM information_schema.table_constraints tc
                    JOIN information_schema.key_column_usage kcu
                      ON tc.constraint_catalog = kcu.constraint_catalog
                     AND tc.constraint_schema = kcu.constraint_schema
                     AND tc.constraint_name = kcu.constraint_name
                     AND tc.table_catalog = kcu.table_catalog
                     AND tc.table_schema = kcu.table_schema
                     AND tc.table_name = kcu.table_name
                    WHERE tc.constraint_schema = current_schema()
                      AND tc.table_name = ?
                      AND tc.constraint_type = 'UNIQUE'
                    GROUP BY tc.constraint_name
                    HAVING COUNT(*) = 2
                       AND COUNT(*) FILTER (WHERE kcu.column_name = 'empresa_id') = 1
                       AND COUNT(*) FILTER (WHERE kcu.column_name = ?) = 1
                )
                """, Boolean.class, tabela, coluna);
        return Boolean.TRUE.equals(existe);
    }

    private String identificador(String valor) {
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
