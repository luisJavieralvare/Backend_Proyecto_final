package backend.domain;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class GameSession {

    public enum Status { IN_PROGRESS, PENDING_TARGET, PENDING_SECOND_CHANCE_TRANSFER, FINISHED }

    private final Long gameId;
    private final List<PlayerSession> players;
    private final Deck deck;

    private int currentRound;
    private int firstPlayerIndex;
    private int activePlayerIndex;
    private Status status;
    private String message;
    private final int[] cumulativeScores;

    private Card.CardType pendingSpecial;
    private Card pendingTransferCard;
    private Card lastDrawnCard;

    public GameSession(Long gameId, List<String> playerNames) {
        if (playerNames == null || playerNames.size() < 4)
            throw new IllegalArgumentException("At least 4 players are required");

        this.gameId = gameId;
        this.players = new ArrayList<>();
        for (String name : playerNames) this.players.add(new PlayerSession(name));

        this.deck = new Deck();
        this.cumulativeScores = new int[playerNames.size()];
        this.currentRound = 1;
        this.firstPlayerIndex = 0;
        this.activePlayerIndex = 0;
        this.status = Status.IN_PROGRESS;

        dealFirstCards();
        this.message = "Round 1 started. " + activeName() + "'s turn.";
    }

    // ── Initial deal ──────────────────────────────────────────────────────────

    private void dealFirstCards() {
        for (PlayerSession player : players) {
            if (deck.isEmpty()) deck.reset();
            Card card = deck.drawCard();

            if (card.isTargetable()) {
                if (card.getType() == Card.CardType.FREEZE) {
                    player.setStood(true);
                } else if (card.getType() == Card.CardType.FLIP_THREE) {
                    drawFlipThreeCards(player);
                }
            } else if (card.isSpecial()) {
                player.applyKeepableCard(card);
            } else {
                player.addNumericCard(card);
            }
        }
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    /**
     * Active player draws ONE card, then turn passes to next player automatically.
     */
    public Card hit() {
        assertInProgress();
        PlayerSession active = getActivePlayer();
        if (!active.isActive()) throw new IllegalStateException("Player is not active");

        if (deck.isEmpty()) deck.reset();
        Card card = deck.drawCard();

        lastDrawnCard = card;

        // Targetable cards: player chooses who receives the effect
        if (card.isTargetable()) {
            pendingSpecial = card.getType();
            status = Status.PENDING_TARGET;
            String cardName = card.getType() == Card.CardType.FREEZE ? "FREEZE ❄" : "FLIP THREE 🔄";
            message = active.getName() + " drew " + cardName + "! Choose a target player.";
            return card;
        }

        // Keepable specials: apply to self, then advance
        if (card.isSpecial()) {
            boolean kept = active.applyKeepableCard(card);
            if (!kept && card.getType() == Card.CardType.SECOND_CHANCE) {
                pendingTransferCard = card;
                status = Status.PENDING_SECOND_CHANCE_TRANSFER;
                message = active.getName() + " already has Second Chance! Choose a player to give it to.";
                return card;
            }
            message = active.getName() + " received " + card.getDisplayName() + "!";
            // Special card received — still advance to next player
            advanceToNextActivePlayer();
            checkRoundEnd();
            return card;
        }

        // Numeric card — resolve then ALWAYS advance to next player
        return resolveNumericCard(card, active);
    }

    public void stand() {
        assertInProgress();
        PlayerSession active = getActivePlayer();
        if (!active.isActive()) throw new IllegalStateException("Player is not active");

        active.setStood(true);
        int score = active.getRoundScore();
        message = active.getName() + " stood with " + score + " pts.";
        advanceToNextActivePlayer();
        checkRoundEnd();
    }

    /**
     * Apply FREEZE or FLIP_THREE to the chosen target, then advance turn.
     */
    public void applyToTarget(int targetIndex) {
        if (status != Status.PENDING_TARGET)
            throw new IllegalStateException("No targetable card pending");
        validateTargetIndex(targetIndex);

        PlayerSession target = players.get(targetIndex);
        if (!target.isActive())
            throw new IllegalArgumentException("Target player is not active");

        String casterName = getActivePlayer().getName();
        String targetName = target.getName();

        switch (pendingSpecial) {
            case FREEZE -> {
                target.setStood(true);
                message = casterName + " froze " + targetName + "! They are now inactive.";
            }
            case FLIP_THREE -> {
                StringBuilder sb = new StringBuilder(casterName + " sent FLIP THREE to " + targetName + "!");
                drawFlipThreeCardsWithLog(target, sb);
                message = sb.toString();
            }
        }

        pendingSpecial = null;
        status = Status.IN_PROGRESS;

        // After resolving the special card, advance to next player
        advanceToNextActivePlayer();
        checkRoundEnd();
    }

    /**
     * Transfer a second Second Chance card to another active player, then advance turn.
     */
    public void transferSecondChance(int targetIndex) {
        if (status != Status.PENDING_SECOND_CHANCE_TRANSFER)
            throw new IllegalStateException("No Second Chance transfer pending");
        validateTargetIndex(targetIndex);
        if (targetIndex == activePlayerIndex)
            throw new IllegalArgumentException("Cannot transfer to yourself");

        PlayerSession target = players.get(targetIndex);
        if (!target.isActive())
            throw new IllegalArgumentException("Target is not active");

        boolean kept = target.applyKeepableCard(pendingTransferCard);
        if (!kept) {
            message = "Second Chance discarded — no eligible player.";
        } else {
            message = getActivePlayer().getName() + " gave Second Chance to " + target.getName() + "!";
        }

        pendingTransferCard = null;
        status = Status.IN_PROGRESS;

        advanceToNextActivePlayer();
        checkRoundEnd();
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private Card resolveNumericCard(Card card, PlayerSession active) {
        boolean busted = active.addNumericCard(card);

        if (busted) {
            message = active.getName() + " drew duplicate " + card.getValue() + " — BUSTED!";
        } else if (active.hasFlip7()) {
            active.setStood(true);
            message = active.getName() + " got FLIP 7! +15 bonus. Auto-standing.";
        } else {
            message = active.getName() + " drew " + card.getValue() + ".";
        }

        // ALWAYS advance to next player after drawing a card
        advanceToNextActivePlayer();
        checkRoundEnd();
        return card;
    }

    private void drawFlipThreeCards(PlayerSession target) {
        for (int i = 0; i < 3; i++) {
            if (deck.isEmpty()) deck.reset();
            Card next = deck.drawCard();
            if (next.isTargetable()) {
                if (next.getType() == Card.CardType.FREEZE) { target.setStood(true); break; }
            } else if (next.isSpecial()) {
                target.applyKeepableCard(next);
            } else {
                boolean busted = target.addNumericCard(next);
                if (busted) break;
                if (target.hasFlip7()) { target.setStood(true); break; }
            }
        }
    }

    private void drawFlipThreeCardsWithLog(PlayerSession target, StringBuilder sb) {
        for (int i = 0; i < 3; i++) {
            if (deck.isEmpty()) deck.reset();
            Card next = deck.drawCard();
            if (next.isTargetable()) {
                if (next.getType() == Card.CardType.FREEZE) {
                    target.setStood(true);
                    sb.append(" | Got FREEZE — frozen!");
                    break;
                }
            } else if (next.isSpecial()) {
                target.applyKeepableCard(next);
                sb.append(" | Got ").append(next.getDisplayName()).append(".");
            } else {
                boolean busted = target.addNumericCard(next);
                sb.append(" Drew ").append(next.getValue()).append(".");
                if (busted) { sb.append(" BUSTED!"); break; }
                if (target.hasFlip7()) { target.setStood(true); sb.append(" FLIP7!"); break; }
            }
        }
    }

    private void advanceToNextActivePlayer() {
        int size = players.size();
        int next = (activePlayerIndex + 1) % size;
        for (int i = 0; i < size; i++) {
            if (players.get(next).isActive()) {
                activePlayerIndex = next;
                return;
            }
            next = (next + 1) % size;
        }
        // No active players left — checkRoundEnd will handle it
    }

    private void checkRoundEnd() {
        boolean allDone = players.stream().noneMatch(PlayerSession::isActive);
        if (!allDone) return;

        for (int i = 0; i < players.size(); i++)
            cumulativeScores[i] += players.get(i).getRoundScore();

        boolean matchOver = false;
        for (int s : cumulativeScores) if (s >= 200) { matchOver = true; break; }

        if (matchOver) {
            status = Status.FINISHED;
            int winnerIdx = 0;
            for (int i = 1; i < cumulativeScores.length; i++)
                if (cumulativeScores[i] > cumulativeScores[winnerIdx]) winnerIdx = i;
            message = "GAME OVER! Winner: " + players.get(winnerIdx).getName()
                    + " with " + cumulativeScores[winnerIdx] + " points!";
        } else {
            startNewRound();
        }
    }

    private void startNewRound() {
        currentRound++;
        firstPlayerIndex = (firstPlayerIndex + 1) % players.size();
        activePlayerIndex = firstPlayerIndex;
        players.forEach(PlayerSession::reset);
        if (deck.isEmpty()) deck.reset();
        dealFirstCards();
        message = "Round " + currentRound + " started. " + activeName() + "'s turn.";
    }

    private void validateTargetIndex(int idx) {
        if (idx < 0 || idx >= players.size())
            throw new IllegalArgumentException("Invalid player index: " + idx);
    }

    public PlayerSession getActivePlayer() { return players.get(activePlayerIndex); }

    public String getWinnerName() {
        if (status != Status.FINISHED) return null;
        int winnerIdx = 0;
        for (int i = 1; i < cumulativeScores.length; i++)
            if (cumulativeScores[i] > cumulativeScores[winnerIdx]) winnerIdx = i;
        return players.get(winnerIdx).getName();
    }

    public boolean isFinished()       { return status == Status.FINISHED; }
    public boolean isPendingTarget()  { return status == Status.PENDING_TARGET; }
    public boolean isPendingTransfer(){ return status == Status.PENDING_SECOND_CHANCE_TRANSFER; }

    private String activeName() { return players.get(activePlayerIndex).getName(); }

    private void assertInProgress() {
        if (status == Status.FINISHED)
            throw new IllegalStateException("Game is already finished");
        if (status == Status.PENDING_TARGET)
            throw new IllegalStateException("Choose a target player first");
        if (status == Status.PENDING_SECOND_CHANCE_TRANSFER)
            throw new IllegalStateException("Transfer Second Chance first");
    }
}