package app.shiftboard.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import javax.sql.DataSource;

import app.shiftboard.IntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Runs V18 in a schema of its own, on events stored before it. */
class MessageTextMigrationTests extends IntegrationTest {

    static final String SCHEMA = "message_text_migration";

    static final String START = "{\"agencyId\":\"a\",\"fromWorker\":true,\"shiftId\":null";

    @Autowired
    DataSource dataSource;

    @Test
    void removesOnlyTheTextOfStoredMessages() {
        migrateTo("17");
        var plain = store(MessageSent.class.getName(), START + ",\"body\":\"Hallo\"}");
        var escaped = store(MessageSent.class.getName(),
                START + ",\"body\":\"Er sagte \\\"ja\\\",\\n{\\\"body\\\":\\\"x\\\"} C:\\\\\"}");
        var other = store("app.shiftboard.Other", START + ",\"body\":\"bleibt\"}");

        migrateTo("18");

        assertThat(stored(plain)).isEqualTo(START + "}");
        assertThat(stored(escaped)).isEqualTo(START + "}");
        assertThat(stored(other)).isEqualTo(START + ",\"body\":\"bleibt\"}");
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(dataSource).schemas(SCHEMA).target(version).load().migrate();
    }

    private UUID store(String type, String event) {
        var id = UUID.randomUUID();
        jdbc.sql("insert into " + SCHEMA + ".event_publication"
                        + " (id, listener_id, event_type, serialized_event, publication_date)"
                        + " values (:id, 'listener', :type, :event, now())")
                .param("id", id).param("type", type).param("event", event).update();
        return id;
    }

    private String stored(UUID id) {
        return jdbc.sql("select serialized_event from " + SCHEMA + ".event_publication where id = :id")
                .param("id", id).query(String.class).single();
    }
}
