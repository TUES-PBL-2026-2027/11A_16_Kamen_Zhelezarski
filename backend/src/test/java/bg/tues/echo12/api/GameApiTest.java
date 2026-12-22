package bg.tues.echo12.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import bg.tues.echo12.DatabaseTest;

@DatabaseTest
class GameApiTest {

    @Autowired
    private MockMvc api;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void playsTheFirstRoomToTheEndAndKeepsTheDateOfTheFirstSolution() throws Exception {
        solveFirstRoom();
        api.perform(get("/api/rooms")).andExpect(jsonPath("$[0].completed").value(true));
        Object firstSolution = completionDate();

        solveFirstRoom();

        assertThat(completionDate()).isEqualTo(firstSolution);
    }

    @Test
    void refusesMoreEchoesThanTheRoomAllows() throws Exception {
        String game = enterFirstRoom();
        press(game, "UP");
        api.perform(post(game + "/echoes")).andExpect(status().isOk());
        press(game, "UP");

        api.perform(post(game + "/echoes")).andExpect(status().isConflict());
        api.perform(put(game + "/echoes/0")).andExpect(status().isOk());
        api.perform(delete(game + "/echoes/0")).andExpect(jsonPath("$.heroes.length()").value(1));
    }

    @Test
    void newCycleStartsFromTheBeginning() throws Exception {
        String game = enterFirstRoom();
        press(game, "UP");

        api.perform(post(game + "/cycles"))
                .andExpect(jsonPath("$.step").value(0))
                .andExpect(jsonPath("$.heroes[0].y").value(2));
    }

    @Test
    void rejectsUnknownKeysAndGames() throws Exception {
        String game = enterFirstRoom();

        api.perform(post(game + "/steps/JUMP")).andExpect(status().isBadRequest());
        api.perform(post("/api/games/00000000-0000-0000-0000-000000000000/steps/UP")).andExpect(status().isNotFound());
        api.perform(post("/api/rooms/99/games")).andExpect(status().isNotFound());
    }

    private void solveFirstRoom() throws Exception {
        String game = enterFirstRoom();
        press(game, "UP", "UP");
        api.perform(post(game + "/echoes")).andExpect(status().isOk());
        for (int step = 0; step < 8; step++) {
            press(game, "RIGHT").andExpect(jsonPath("$.solved").value(false));
        }
        press(game, "RIGHT").andExpect(jsonPath("$.solved").value(true));
    }

    private String enterFirstRoom() throws Exception {
        String response = api.perform(post("/api/rooms/1/games"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return "/api/games/" + JsonPath.read(response, "$.id");
    }

    private ResultActions press(String game, String... keys) throws Exception {
        ResultActions result = null;
        for (String key : keys) {
            result = api.perform(post(game + "/steps/" + key)).andExpect(status().isOk());
        }
        return result;
    }

    private Object completionDate() {
        return jdbc.sql("SELECT completed_at FROM room_progress WHERE room_id = 1").query().singleValue();
    }
}
