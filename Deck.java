import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * A standard 52-card draw pile plus the discard pile it feeds.
 * The deck is never reshuffled: running it out is how the game is won.
 */
public class Deck {

    private final List<Card> cards;
    private final List<Card> discard;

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

    /** The discard pile in the order cards were thrown, oldest first. */
    public List<Card> getDiscard() {
        return Collections.unmodifiableList(this.discard);
    }

    /** The discard pile sorted by rank then suit, for scanning what is gone. */
    public List<Card> getDiscardSorted() {
        List<Card> sorted = new ArrayList<>(this.discard);
        sorted.sort(Comparator.comparingInt(Card::getRank).thenComparing(Card::getSuit));
        return sorted;
    }

    /** Removes and returns the top card, or null if the deck is exhausted. */
    public Card draw() {
        if (this.cards.isEmpty()) {
            return null;
        }
        return this.cards.remove(this.cards.size() - 1);
    }

    /**
     * Moves up to {@code count} cards from the top of the deck straight to the
     * discard pile. Returns how many were actually milled, which can be fewer
     * than requested if the deck runs dry.
     */
    public int mill(int count) {
        int milled = 0;
        for (int i = 0; i < count; i++) {
            Card card = draw();
            if (card == null) {
                break;
            }
            this.discard.add(card);
            milled++;
        }
        return milled;
    }

    public void discard(Card card) {
        this.discard.add(card);
    }

    public void discardAll(List<Card> cards) {
        this.discard.addAll(cards);
    }
}
