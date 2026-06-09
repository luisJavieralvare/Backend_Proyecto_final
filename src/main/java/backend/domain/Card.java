package backend.domain;

import lombok.Getter;

@Getter
public class Card {

    public enum CardType {
        NUMERIC,
        FREEZE,        // Congela a otro jugador activo (lo pone inactivo)
        FLIP_THREE,    // El objetivo roba 3 cartas
        SECOND_CHANCE, // Defensiva: evita un bust
        MULTIPLIER,    // x2 a la suma de cartas numéricas
        ADDER          // +8 o +10 puntos fijos
    }

    private final int value;      // For NUMERIC: 0-12. For ADDER: 8 or 10. Others: 0.
    private final CardType type;

    // Numeric card
    public Card(int value) {
        this.value = value;
        this.type = CardType.NUMERIC;
    }

    // Special card without value
    public Card(CardType type) {
        this.value = 0;
        this.type = type;
    }

    // Adder card with value (+8 or +10)
    public Card(CardType type, int value) {
        this.value = value;
        this.type = type;
    }

    public boolean isNumeric() {
        return type == CardType.NUMERIC;
    }

    public boolean isSpecial() {
        return type != CardType.NUMERIC;
    }

    public boolean isTargetable() {
        // These must be assigned to a target player
        return type == CardType.FREEZE || type == CardType.FLIP_THREE;
    }

    public String getDisplayName() {
        return switch (type) {
            case FREEZE        -> "❄";
            case FLIP_THREE    -> "F3";
            case SECOND_CHANCE -> "2ND";
            case MULTIPLIER    -> "x2";
            case ADDER         -> "+" + value;
            default            -> String.valueOf(value);
        };
    }

    @Override
    public String toString() {
        return "Card(" + getDisplayName() + ")";
    }
}
