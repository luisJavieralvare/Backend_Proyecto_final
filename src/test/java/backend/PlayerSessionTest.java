package backend;

import backend.domain.Card;
import backend.domain.PlayerSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerSessionTest {

    private PlayerSession player;

    @BeforeEach
    void setUp() {
        player = new PlayerSession("Alice");
    }

    @Test
    void player_startsActive() {
        assertTrue(player.isActive());
        assertFalse(player.isStood());
        assertFalse(player.isBusted());
    }

    @Test
    void addNumericCard_noDuplicate_returnsFalse() {
        boolean busted = player.addNumericCard(new Card(3));
        assertFalse(busted);
        assertFalse(player.isBusted());
    }

    @Test
    void addNumericCard_duplicate_bustsPlayer() {
        player.addNumericCard(new Card(5));
        boolean busted = player.addNumericCard(new Card(5));
        assertTrue(busted);
        assertTrue(player.isBusted());
        assertFalse(player.isActive());
    }

    @Test
    void roundScore_busted_isZero() {
        player.addNumericCard(new Card(7));
        player.addNumericCard(new Card(7));
        assertEquals(0, player.getRoundScore());
    }

    @Test
    void roundScore_stood_sumsCards() {
        player.addNumericCard(new Card(3));
        player.addNumericCard(new Card(5));
        player.setStood(true);
        assertEquals(8, player.getRoundScore());
    }

    @Test
    void roundScore_notStood_isZero() {
        player.addNumericCard(new Card(3));
        player.addNumericCard(new Card(5));
        assertEquals(0, player.getRoundScore());
    }

    @Test
    void roundScore_flip7Bonus_adds15() {
        int[] values = {0, 1, 2, 3, 4, 5, 6};
        int sum = 0;
        for (int v : values) {
            player.addNumericCard(new Card(v));
            sum += v;
        }
        player.setStood(true);
        assertEquals(sum + 15, player.getRoundScore());
    }

    @Test
    void hasFlip7_with7UniqueCards_returnsTrue() {
        int[] values = {0, 1, 2, 3, 4, 5, 6};
        for (int v : values) player.addNumericCard(new Card(v));
        assertTrue(player.hasFlip7());
    }

    @Test
    void hasFlip7_withLessThan7_returnsFalse() {
        player.addNumericCard(new Card(1));
        player.addNumericCard(new Card(2));
        assertFalse(player.hasFlip7());
    }

    @Test
    void reset_clearsHand() {
        player.addNumericCard(new Card(3));
        player.setStood(true);
        player.reset();
        assertTrue(player.getHand().isEmpty());
        assertFalse(player.isStood());
        assertTrue(player.isActive());
    }

    // ── Special cards ────────────────────────────────────────────────────────

    @Test
    void secondChance_absorbs_firstDuplicate() {
        player.applyKeepableCard(new Card(Card.CardType.SECOND_CHANCE));
        player.addNumericCard(new Card(4));
        boolean busted = player.addNumericCard(new Card(4)); // duplicate — should survive
        assertFalse(busted);
        assertFalse(player.isBusted());
        assertFalse(player.isHasSecondChance()); // consumed
    }

    @Test
    void secondChance_applied_twice_returnsFalse() {
        player.applyKeepableCard(new Card(Card.CardType.SECOND_CHANCE));
        boolean second = player.applyKeepableCard(new Card(Card.CardType.SECOND_CHANCE));
        assertFalse(second); // second one needs to be transferred
    }

    @Test
    void multiplier_doublesNumericSum() {
        player.applyKeepableCard(new Card(Card.CardType.MULTIPLIER));
        player.addNumericCard(new Card(3));
        player.addNumericCard(new Card(5));
        player.setStood(true);
        assertEquals(16, player.getRoundScore()); // (3+5)*2
    }

    @Test
    void adder_addsFixedBonus() {
        player.applyKeepableCard(new Card(Card.CardType.ADDER, 8));
        player.addNumericCard(new Card(3));
        player.setStood(true);
        assertEquals(11, player.getRoundScore()); // 3 + 8
    }

    @Test
    void multiplierAndAdder_orderIsCorrect() {
        // multiply first, then add
        player.applyKeepableCard(new Card(Card.CardType.MULTIPLIER));
        player.applyKeepableCard(new Card(Card.CardType.ADDER, 10));
        player.addNumericCard(new Card(4));
        player.setStood(true);
        assertEquals(18, player.getRoundScore()); // 4*2 + 10
    }

    @Test
    void isActive_returnsFalse_whenStood() {
        player.setStood(true);
        assertFalse(player.isActive());
    }
}