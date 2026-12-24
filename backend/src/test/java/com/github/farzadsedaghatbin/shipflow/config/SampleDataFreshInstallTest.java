package com.github.farzadsedaghatbin.shipflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Boots the application on an empty database with sample data on, as a new demo install does: the
 * default admin exists before the seeder runs and nothing else does.
 *
 * <p>H2 builds its schema from the entities, so it does not enforce the {@code NOT NULL} that the
 * Flyway migrations put on {@code tasks.project_id}; that is asserted here by query instead.
 */
@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:sampledata;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
      "app.sample-data.enabled=true",
      "app.admin.auto-create=true"
    })
@ActiveProfiles("test")
class SampleDataFreshInstallTest {

  @Autowired private SampleDataInitializer initializer;
  @Autowired private JdbcTemplate jdbc;

  // Embeds a whole book, which this test has no use for.
  @MockBean private KnowledgeSeeder knowledgeSeeder;

  @Test
  void seedsTheWholeDataSetOnceAndOnlyOnce() {
    assertThat(jdbc.queryForList("select project_key from projects", String.class))
        .containsExactlyInAnyOrder("MBA", "DVP", "MAS", "TPL");
    assertThat(count("pitches")).isPositive();
    assertThat(jdbc.queryForObject("select count(*) from tasks where project_id is null", Long.class))
        .isZero();

    Map<String, Long> seeded = counts();
    initializer.run();

    assertThat(counts()).isEqualTo(seeded);
  }

  private Map<String, Long> counts() {
    Map<String, Long> counts = new LinkedHashMap<>();
    for (String table :
        new String[] {"users", "persons", "projects", "cycles", "pitches", "tasks", "work_logs"}) {
      counts.put(table, count(table));
    }
    return counts;
  }

  private long count(String table) {
    return jdbc.queryForObject("select count(*) from " + table, Long.class);
  }
}
