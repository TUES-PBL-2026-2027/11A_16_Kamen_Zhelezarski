package bg.tues.echo12.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import bg.tues.echo12.DatabaseTest;

@DatabaseTest
class RoomApiTest {

    @Autowired
    private MockMvc api;

    @Test
    void listsRoomsFromTheDatabase() throws Exception {
        api.perform(get("/api/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Ехо"))
                .andExpect(jsonPath("$[0].completed").value(false));
    }
}
