package backend.controllers;

import backend.dto.GameStateResponse;
import backend.dto.StartGameRequest;
import backend.services.GameService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/games")
@CrossOrigin(origins = "*")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping
    public ResponseEntity<GameStateResponse> startGame(@RequestBody StartGameRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gameService.startGame(request));
    }

    @GetMapping("/{gameId}")
    public ResponseEntity<GameStateResponse> getState(@PathVariable Long gameId) {
        return ResponseEntity.ok(gameService.getState(gameId));
    }

    @PostMapping("/{gameId}/hit")
    public ResponseEntity<GameStateResponse> hit(@PathVariable Long gameId) {
        return ResponseEntity.ok(gameService.hit(gameId));
    }

    @PostMapping("/{gameId}/stand")
    public ResponseEntity<GameStateResponse> stand(@PathVariable Long gameId) {
        return ResponseEntity.ok(gameService.stand(gameId));
    }

    /** Apply FREEZE or FLIP_THREE to chosen target */
    @PostMapping("/{gameId}/target/{playerIndex}")
    public ResponseEntity<GameStateResponse> applyTarget(
            @PathVariable Long gameId, @PathVariable int playerIndex) {
        return ResponseEntity.ok(gameService.applyTarget(gameId, playerIndex));
    }

    /** Transfer a second Second Chance card to chosen active player */
    @PostMapping("/{gameId}/transfer/{playerIndex}")
    public ResponseEntity<GameStateResponse> transferSecondChance(
            @PathVariable Long gameId, @PathVariable int playerIndex) {
        return ResponseEntity.ok(gameService.transferSecondChance(gameId, playerIndex));
    }
}
