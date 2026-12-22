package bg.tues.echo12.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import bg.tues.echo12.DatabaseTest;

@DatabaseTest
class RoomApiTest {

    @Autowired
    private MockMvc api;

    @Autowired
    private DataSource connections;

    @Test
    void listsAllRoomsInPlayingOrder() throws Exception {
        api.perform(get("/api/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].title").value("Ехо"))
                .andExpect(jsonPath("$[9].echoLimit").value(2));
    }

    @Test
    void describesARoomWithoutRevealingItsHints() throws Exception {
        api.perform(get("/api/rooms/1"))
                .andExpect(jsonPath("$.width").value(10))
                .andExpect(jsonPath("$.hintCount").value(3))
                .andExpect(jsonPath("$.hints").doesNotExist());
    }

    /** The tests have two connections. If a room needed both, a few open lobbies would block each other. */
    @Test
    void readsARoomThroughOneConnection() throws Exception {
        try (Connection busy = connections.getConnection()) {
            api.perform(get("/api/rooms/1")).andExpect(status().isOk());
            assertThat(busy.isValid(1)).isTrue();
        }
    }

    @Test
    void opensHintsOneByOne() throws Exception {
        api.perform(get("/api/rooms/1/hints/1")).andExpect(jsonPath("$.text").isNotEmpty());
        api.perform(get("/api/rooms/1/hints/4")).andExpect(status().isNotFound());
        api.perform(get("/api/rooms/99/hints/1")).andExpect(status().isNotFound());
    }
}
