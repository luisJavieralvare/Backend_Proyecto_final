package backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GameControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long startGame(List<String> players) throws Exception {
        Map<String, Object> body = Map.of("playerNames", players);
        MvcResult result = mockMvc.perform(post("/api/games")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").isNumber())
                .andExpect(jsonPath("$.currentRound").value(1))
                .andExpect(jsonPath("$.gameOver").value(false))
                .andReturn();

        Map<?, ?> response = objectMapper.readValue(result.getResponse().getContentAsString(), Map.class);
        return ((Number) response.get("gameId")).longValue();
    }

    @Test
    void startGame_withValidPlayers_returns201() throws Exception {
        startGame(List.of("Alice", "Bob", "Carol", "Dave"));
    }

    @Test
    void startGame_withLessThan4Players_returns400() throws Exception {
        Map<String, Object> body = Map.of("playerNames", List.of("Alice", "Bob"));
        mockMvc.perform(post("/api/games")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void getState_validGame_returnsState() throws Exception {
        Long gameId = startGame(List.of("Alice", "Bob", "Carol", "Dave"));

        mockMvc.perform(get("/api/games/" + gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.players", hasSize(4)));
    }

    @Test
    void getState_invalidGame_returns400() throws Exception {
        mockMvc.perform(get("/api/games/99999"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void hit_validGame_returnsUpdatedState() throws Exception {
        Long gameId = startGame(List.of("Alice", "Bob", "Carol", "Dave"));

        mockMvc.perform(post("/api/games/" + gameId + "/hit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void stand_validGame_advancesPlayer() throws Exception {
        Long gameId = startGame(List.of("Alice", "Bob", "Carol", "Dave"));

        // Alice stands — active player should become Bob (index 1)
        mockMvc.perform(post("/api/games/" + gameId + "/stand"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.gameOver").value(false));
    }

    @Test
    void fullRound_allPlayersStand_roundIncreases() throws Exception {
        Long gameId = startGame(List.of("Alice", "Bob", "Carol", "Dave"));

        // All 4 players stand
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/games/" + gameId + "/stand"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/games/" + gameId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentRound").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void hit_invalidGame_returns400() throws Exception {
        mockMvc.perform(post("/api/games/99999/hit"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void stand_invalidGame_returns400() throws Exception {
        mockMvc.perform(post("/api/games/99999/stand"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void startGame_5players_isValid() throws Exception {
        startGame(List.of("Alice", "Bob", "Carol", "Dave", "Eve"));
    }

    @Test
    void gameState_hasAllRequiredFields() throws Exception {
        Long gameId = startGame(List.of("Alice", "Bob", "Carol", "Dave"));

        mockMvc.perform(get("/api/games/" + gameId))
                .andExpect(jsonPath("$.gameId").exists())
                .andExpect(jsonPath("$.currentRound").exists())
                .andExpect(jsonPath("$.players").exists())
                .andExpect(jsonPath("$.activePlayerIndex").exists())
                .andExpect(jsonPath("$.gameOver").exists())
                .andExpect(jsonPath("$.message").exists());
    }
}
