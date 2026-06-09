package backend.domain;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class PlayerSession {

    private final String name;
    private final List<Card> hand;        // All cards in player's zone
    @Setter private boolean stood;        // Planted or frozen
    @Setter private boolean busted;
    private boolean hasSecondChance;
    private boolean hasMultiplier;
    private int adderBonus;               // Sum of all +X adder cards

    public PlayerSession(String name) {
        this.name = name;
        this.hand = new ArrayList<>();
        this.stood = false;
        this.busted = false;
        this.hasSecondChance = false;
        this.hasMultiplier = false;
        this.adderBonus = 0;
    }

    public boolean isActive() { return !stood && !busted; }

    /**
     * Adds a numeric card. Returns true if it caused a bust.
     * Second Chance absorbs the first duplicate if available.
     */
    public boolean addNumericCard(Card card) {
        boolean isDuplicate = hand.stream()
                .filter(Card::isNumeric)
                .anyMatch(c -> c.getValue() == card.getValue());

        hand.add(card);

        if (isDuplicate) {
            if (hasSecondChance) {
                // Use Second Chance: discard duplicate + second chance card
                hand.remove(hand.size() - 1); // remove the duplicate just added
                hasSecondChance = false;
                return false; // survived
            }
            this.busted = true;
            return true;
        }
        return false;
    }

    /**
     * Apply a self-applicable special card (SECOND_CHANCE, MULTIPLIER, ADDER).
     * Returns true if the card was kept, false if it needs to be transferred (2nd Second Chance).
     */
    public boolean applyKeepableCard(Card card) {
        switch (card.getType()) {
            case SECOND_CHANCE -> {
                if (!hasSecondChance) {
                    hasSecondChance = true;
                    hand.add(card);
                    return true;
                }
                return false; // must transfer to another player
            }
            case MULTIPLIER -> {
                hasMultiplier = true;
                hand.add(card);
                return true;
            }
            case ADDER -> {
                adderBonus += card.getValue();
                hand.add(card);
                return true;
            }
            default -> { return false; }
        }
    }

    /**
     * Score calculation — strict order per rules:
     * 1. Sum numeric cards
     * 2. Apply x2 multiplier
     * 3. Add Flip7 bonus (+15) and adder bonuses
     */
    public int getRoundScore() {
        if (busted) return 0;
        if (!stood) return 0;

        // Step 1: sum numeric cards
        int score = hand.stream()
                .filter(Card::isNumeric)
                .mapToInt(Card::getValue)
                .sum();

        // Step 2: x2 multiplier
        if (hasMultiplier) score *= 2;

        // Step 3: Flip7 bonus + adders
        if (hasFlip7()) score += 15;
        score += adderBonus;

        return Math.max(0, score);
    }

    public boolean hasFlip7() {
        long unique = hand.stream()
                .filter(Card::isNumeric)
                .mapToInt(Card::getValue)
                .distinct()
                .count();
        return unique >= 7;
    }

    public void reset() {
        hand.clear();
        stood = false;
        busted = false;
        hasSecondChance = false;
        hasMultiplier = false;
        adderBonus = 0;
    }
}
