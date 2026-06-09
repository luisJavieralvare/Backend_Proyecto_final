package backend.services;

import backend.domain.GameSession;
import backend.domain.PlayerSession;
import backend.dto.GameStateResponse;
import backend.dto.StartGameRequest;
import backend.entities.Game;
import backend.entities.Player;
import backend.entities.Round;
import backend.entities.RoundScore;
import backend.repositories.GameRepository;
import backend.repositories.PlayerRepository;
import backend.repositories.RoundRepository;
import backend.repositories.RoundScoreRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {

    private final GameRepository gameRepository;
    private final PlayerRepository playerRepository;
    private final RoundRepository roundRepository;
    private final RoundScoreRepository roundScoreRepository;

    private final Map<Long, GameSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<Long, Integer> lastSavedRound = new ConcurrentHashMap<>();

    public GameService(GameRepository gameRepository, PlayerRepository playerRepository,
                       RoundRepository roundRepository, RoundScoreRepository roundScoreRepository) {
        this.gameRepository = gameRepository;
        this.playerRepository = playerRepository;
        this.roundRepository = roundRepository;
        this.roundScoreRepository = roundScoreRepository;
    }

    public GameStateResponse startGame(StartGameRequest request) {
        List<String> names = request.getPlayerNames();
        if (names == null || names.size() < 4)
            throw new IllegalArgumentException("At least 4 player names are required");

        Game game = gameRepository.save(new Game());
        Long gameId = game.getId();

        names.forEach(name -> playerRepository.findByName(name)
                .orElseGet(() -> playerRepository.save(new Player(null, name, null))));

        GameSession session = new GameSession(gameId, names);
        activeSessions.put(gameId, session);
        lastSavedRound.put(gameId, 0);
        return new GameStateResponse(gameId, session);
    }

    public GameStateResponse hit(Long gameId) {
        GameSession session = getSession(gameId);
        int roundBefore = session.getCurrentRound();
        session.hit();
        handleRoundTransition(gameId, session, roundBefore);
        handleGameOver(gameId, session);
        return new GameStateResponse(gameId, session);
    }

    public GameStateResponse stand(Long gameId) {
        GameSession session = getSession(gameId);
        int roundBefore = session.getCurrentRound();
        session.stand();
        handleRoundTransition(gameId, session, roundBefore);
        handleGameOver(gameId, session);
        return new GameStateResponse(gameId, session);
    }

    public GameStateResponse applyTarget(Long gameId, int targetIndex) {
        GameSession session = getSession(gameId);
        int roundBefore = session.getCurrentRound();
        session.applyToTarget(targetIndex);
        handleRoundTransition(gameId, session, roundBefore);
        handleGameOver(gameId, session);
        return new GameStateResponse(gameId, session);
    }

    public GameStateResponse transferSecondChance(Long gameId, int targetIndex) {
        GameSession session = getSession(gameId);
        session.transferSecondChance(targetIndex);
        return new GameStateResponse(gameId, session);
    }

    public GameStateResponse getState(Long gameId) {
        return new GameStateResponse(gameId, getSession(gameId));
    }

    private void handleRoundTransition(Long gameId, GameSession session, int roundBefore) {
        int roundAfter = session.getCurrentRound();
        boolean roundEnded = roundAfter > roundBefore || session.isFinished();
        if (!roundEnded) return;

        int completedRound = roundBefore;
        if (lastSavedRound.getOrDefault(gameId, 0) >= completedRound) return;

        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found"));
        Round round = roundRepository.save(new Round(null, game, completedRound));

        session.getPlayers().forEach(ps ->
                playerRepository.findByName(ps.getName()).ifPresent(dbPlayer ->
                        roundScoreRepository.save(new RoundScore(null, round, dbPlayer, ps.getRoundScore()))
                )
        );
        lastSavedRound.put(gameId, completedRound);
    }

    private void handleGameOver(Long gameId, GameSession session) {
        if (!session.isFinished()) return;
        Game game = gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found"));
        if ("FINISHED".equals(game.getStatus())) return;
        Player winner = playerRepository.findByName(session.getWinnerName()).orElse(null);
        game.setStatus("FINISHED");
        game.setWinner(winner);
        gameRepository.save(game);
        activeSessions.remove(gameId);
        lastSavedRound.remove(gameId);
    }

    private GameSession getSession(Long gameId) {
        GameSession session = activeSessions.get(gameId);
        if (session == null) throw new IllegalArgumentException("No active game with id: " + gameId);
        return session;
    }
}
