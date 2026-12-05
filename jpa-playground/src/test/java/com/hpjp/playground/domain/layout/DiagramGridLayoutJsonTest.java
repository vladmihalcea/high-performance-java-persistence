package com.hpjp.playground.domain.layout;

import static org.assertj.core.api.Assertions.assertThat;

import com.hpjp.playground.TestcontainersConfiguration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class DiagramGridLayoutJsonTest {

    @Autowired
    private DiagramGridLayoutJsonRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcClient jdbcClient;

    @Test
    void insertThenReadJsonbLayout() {
        GridLayout layout = new GridLayout(
            1,
            List.of(
                new DiagramLayout("sales-by-region", 0, 0, 1, 2),
                new DiagramLayout("orders-per-day", 1, 0, 1, 1)
            )
        );

        UUID id = repository.saveAndFlush(new DiagramGridLayoutJson(layout)).getId();
        // Vide le contexte de persistance : la relecture passe vraiment par la base
        entityManager.clear();

        DiagramGridLayoutJson reloaded = repository.findById(id).orElseThrow();

        assertThat(reloaded.getLayout()).isEqualTo(layout);

        // Vérifie que PostgreSQL stocke bien du jsonb, interrogeable en SQL
        String columnType = jdbcClient.sql("""
                SELECT jsonb_typeof(layout -> 'diagrams')
                FROM diagram_grid_layout_json
                WHERE id = :id
                """)
            .param("id", id)
            .query(String.class)
            .single();
        assertThat(columnType).isEqualTo("array");
    }
}
