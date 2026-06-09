package backend.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {

    private List<Card> cards;

    public Deck() {
        this.cards = new ArrayList<>();
        initializeDeck();
        shuffle();
    }

    private void initializeDeck() {
        // Numeric: 1x0 (bonus card), 1x1, 2x2 ... 12x12 = 79 numeric cards
        cards.add(new Card(0));
        for (int value = 1; value <= 12; value++) {
            for (int count = 0; count < value; count++) {
                cards.add(new Card(value));
            }
        }
        // Special cards (based on official Flip7 deck)
        cards.add(new Card(Card.CardType.FREEZE));
        cards.add(new Card(Card.CardType.FREEZE));
        cards.add(new Card(Card.CardType.FLIP_THREE));
        cards.add(new Card(Card.CardType.FLIP_THREE));
        cards.add(new Card(Card.CardType.SECOND_CHANCE));
        cards.add(new Card(Card.CardType.SECOND_CHANCE));
        cards.add(new Card(Card.CardType.MULTIPLIER));   // x2
        cards.add(new Card(Card.CardType.ADDER, 8));     // +8
        cards.add(new Card(Card.CardType.ADDER, 10));    // +10
    }

    public void shuffle() {
        Collections.shuffle(this.cards);
    }

    public void reset() {
        this.cards = new ArrayList<>();
        initializeDeck();
        shuffle();
    }

    public Card drawCard() {
        if (cards.isEmpty()) throw new IllegalStateException("Deck is empty");
        return cards.remove(cards.size() - 1);
    }

    public boolean isEmpty() { return cards.isEmpty(); }

    public int getRemainingCards() { return cards.size(); }
}
