package backend.dto;

import backend.domain.Card;
import backend.domain.GameSession;
import backend.domain.PlayerSession;
import lombok.Getter;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Getter
public class GameStateResponse {

    private final Long gameId;
    private final int currentRound;
    private final List<PlayerInfo> players;
    private final int activePlayerIndex;
    private final String activePlayerName;
    private final List<CardInfo> activePlayerHand;
    private final boolean gameOver;
    private final boolean pendingTarget;
    private final boolean pendingTransfer;
    private final String pendingSpecial;
    private final String winner;
    private final String message;
    private final String lastDrawnCardType;

    public GameStateResponse(Long gameId, GameSession session) {
        this.gameId = gameId;
        this.currentRound = session.getCurrentRound();
        this.activePlayerIndex = session.getActivePlayerIndex();
        this.activePlayerName = session.isFinished() ? null : session.getActivePlayer().getName();
        this.activePlayerHand = session.isFinished() ? List.of()
                : session.getActivePlayer().getHand().stream()
                .map(CardInfo::new).collect(Collectors.toList());
        this.gameOver = session.isFinished();
        this.pendingTarget = session.isPendingTarget();
        this.pendingTransfer = session.isPendingTransfer();
        this.pendingSpecial = session.getPendingSpecial() != null
                ? session.getPendingSpecial().name() : null;
        this.winner = session.getWinnerName();
        this.message = session.getMessage();
        this.lastDrawnCardType = session.getLastDrawnCard() != null
                ? session.getLastDrawnCard().getType().name() : null;

        List<PlayerSession> ps = session.getPlayers();
        int[] cum = session.getCumulativeScores();

        this.players = IntStream.range(0, ps.size())
                .mapToObj(i -> new PlayerInfo(
                        ps.get(i).getName(),
                        ps.get(i).getHand().stream().map(CardInfo::new).collect(Collectors.toList()),
                        ps.get(i).isStood(),
                        ps.get(i).isBusted(),
                        ps.get(i).getRoundScore(),
                        cum[i],
                        ps.get(i).isHasSecondChance(),
                        ps.get(i).isHasMultiplier(),
                        ps.get(i).getAdderBonus()
                ))
                .collect(Collectors.toList());
    }

    @Getter
    public static class CardInfo {
        private final int value;
        private final String type;
        private final String display;
        private final boolean special;

        public CardInfo(Card card) {
            this.value = card.getValue();
            this.type = card.getType().name();
            this.display = card.getDisplayName();
            this.special = card.isSpecial();
        }
    }

    @Getter
    public static class PlayerInfo {
        private final String name;
        private final List<CardInfo> hand;
        private final boolean stood;
        private final boolean busted;
        private final int roundScore;
        private final int totalScore;
        private final boolean hasSecondChance;
        private final boolean hasMultiplier;
        private final int adderBonus;

        public PlayerInfo(String name, List<CardInfo> hand, boolean stood, boolean busted,
                          int roundScore, int totalScore, boolean hasSecondChance,
                          boolean hasMultiplier, int adderBonus) {
            this.name = name;
            this.hand = hand;
            this.stood = stood;
            this.busted = busted;
            this.roundScore = roundScore;
            this.totalScore = totalScore;
            this.hasSecondChance = hasSecondChance;
            this.hasMultiplier = hasMultiplier;
            this.adderBonus = adderBonus;
        }
    }
}