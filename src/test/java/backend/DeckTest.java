package backend;

import backend.domain.Card;
import backend.domain.Deck;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    @Test
    void deck_hasCorrectTotalSize() {
        Deck deck = new Deck();
        // 79 numeric (1x0, 1x1, 2x2 ... 12x12) + 9 special cards = 88 total
        assertEquals(88, deck.getRemainingCards());
    }

    @Test
    void deck_hasCorrectNumericDistribution() {
        Deck deck = new Deck();
        List<Card> all = new ArrayList<>();
        while (!deck.isEmpty()) all.add(deck.drawCard());

        Map<Integer, Long> freq = all.stream()
                .filter(Card::isNumeric)
                .collect(Collectors.groupingBy(Card::getValue, Collectors.counting()));

        assertEquals(1, freq.get(0));
        assertEquals(1, freq.get(1));
        assertEquals(2, freq.get(2));
        assertEquals(3, freq.get(3));
        assertEquals(4, freq.get(4));
        assertEquals(5, freq.get(5));
        assertEquals(6, freq.get(6));
        assertEquals(7, freq.get(7));
        assertEquals(8, freq.get(8));
        assertEquals(9, freq.get(9));
        assertEquals(10, freq.get(10));
        assertEquals(11, freq.get(11));
        assertEquals(12, freq.get(12));
    }

    @Test
    void deck_hasCorrectNumericCount() {
        Deck deck = new Deck();
        List<Card> all = new ArrayList<>();
        while (!deck.isEmpty()) all.add(deck.drawCard());
        long numericCount = all.stream().filter(Card::isNumeric).count();
        assertEquals(79, numericCount);
    }

    @Test
    void deck_hasCorrectSpecialCards() {
        Deck deck = new Deck();
        List<Card> all = new ArrayList<>();
        while (!deck.isEmpty()) all.add(deck.drawCard());

        long freeze       = all.stream().filter(c -> c.getType() == Card.CardType.FREEZE).count();
        long flipThree    = all.stream().filter(c -> c.getType() == Card.CardType.FLIP_THREE).count();
        long secondChance = all.stream().filter(c -> c.getType() == Card.CardType.SECOND_CHANCE).count();
        long multiplier   = all.stream().filter(c -> c.getType() == Card.CardType.MULTIPLIER).count();
        long adder        = all.stream().filter(c -> c.getType() == Card.CardType.ADDER).count();

        assertEquals(2, freeze);
        assertEquals(2, flipThree);
        assertEquals(2, secondChance);
        assertEquals(1, multiplier);
        assertEquals(2, adder); // +8 and +10
    }

    @Test
    void deck_resetRestoresFullDeck() {
        Deck deck = new Deck();
        while (!deck.isEmpty()) deck.drawCard();
        assertTrue(deck.isEmpty());
        deck.reset();
        assertEquals(88, deck.getRemainingCards());
    }

    @Test
    void deck_drawCard_removesCard() {
        Deck deck = new Deck();
        int before = deck.getRemainingCards();
        deck.drawCard();
        assertEquals(before - 1, deck.getRemainingCards());
    }

    @Test
    void deck_drawFromEmpty_throwsException() {
        Deck deck = new Deck();
        while (!deck.isEmpty()) deck.drawCard();
        assertThrows(IllegalStateException.class, deck::drawCard);
    }

    @Test
    void deck_isEmpty_returnsFalse_whenHasCards() {
        Deck deck = new Deck();
        assertFalse(deck.isEmpty());
    }
}