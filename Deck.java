import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A standard 52-card draw pile plus the discard pile it feeds.
 * The deck is never reshuffled: running it out is how the game is won.
 */
public class Deck {

    private final List<Card> cards;
    private final List<Card> discard;
    private int reshuffles;

    public Deck() {
        this.cards = new ArrayList<>();
        this.discard = new ArrayList<>();
        build();
    }

    /** Fills the draw pile with all 52 distinct cards. */
    private void build() {
        this.cards.clear();
        for (Card.Suit suit : Card.Suit.values()) {
            for (int rank = 1; rank <= 13; rank++) {
                this.cards.add(new Card(rank, suit));
            }
        }
    }

    public void shuffle() {
        Collections.shuffle(this.cards);
    }

    public int size() {
        return this.cards.size();
    }

    public boolean isEmpty() {
        return this.cards.isEmpty();
    }

    public int discardSize() {
        return this.discard.size();
    }

    /**
     * Removes and returns the top card. If the deck has run out, the discard
     * pile is shuffled back in first; only when both are empty does this return
     * null. Cards therefore only leave circulation by being won.
     */
    public Card draw() {
        replenish();
        if (this.cards.isEmpty()) {
            return null;
        }
        return this.cards.remove(this.cards.size() - 1);
    }

    /** Turns the discard pile back into the deck once the deck is spent. */
    private void replenish() {
        if (!this.cards.isEmpty() || this.discard.isEmpty()) {
            return;
        }
        this.cards.addAll(this.discard);
        this.discard.clear();
        Collections.shuffle(this.cards);
        this.reshuffles++;
    }

    /** How many times the discard pile has been recycled this game. */
    public int getReshuffleCount() {
        return this.reshuffles;
    }

    /** True once neither the deck nor the discard pile has a card left. */
    public boolean isExhausted() {
        return this.cards.isEmpty() && this.discard.isEmpty();
    }

    public void discard(Card card) {
        this.discard.add(card);
    }

    public void discardAll(List<Card> cards) {
        this.discard.addAll(cards);
    }
}
