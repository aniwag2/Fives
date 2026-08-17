/**
 * A single playing card from a standard 52-card deck.
 * Rank is 1..13 where 1 = Ace (low) and 13 = King (high).
 */
public class Card {

    public enum Suit {
        CLUBS('C'), DIAMONDS('D'), HEARTS('H'), SPADES('S');

        private final char symbol;

        Suit(char symbol) {
            this.symbol = symbol;
        }

        public char getSymbol() {
            return this.symbol;
        }
    }

    // Unicode escapes rather than literal pips, so the file compiles the same
    // way whatever source encoding javac picks up.
    private static final String[] SUIT_GLYPHS = {"\u2663", "\u2666", "\u2665", "\u2660"};

    private static final String[] RANK_NAMES = {
        "", "A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"
    };

    private final int rank;
    private final Suit suit;

    public Card(int rank, Suit suit) {
        if (rank < 1 || rank > 13) {
            throw new IllegalArgumentException("Rank must be between 1 and 13, got: " + rank);
        }
        this.rank = rank;
        this.suit = suit;
    }

    public int getRank() {
        return this.rank;
    }

    public Suit getSuit() {
        return this.suit;
    }

    /** Diamonds and hearts, i.e. the suits drawn in red. */
    public boolean isRed() {
        return this.suit == Suit.DIAMONDS || this.suit == Suit.HEARTS;
    }

    /** The rank on its own, e.g. "10" or "K". */
    public String getRankName() {
        return RANK_NAMES[this.rank];
    }

    /** The suit as a pip character, e.g. "♥". */
    public String getSuitGlyph() {
        return SUIT_GLYPHS[this.suit.ordinal()];
    }

    /** True if this card outranks the other. Suits are never compared. */
    public boolean isHigherThan(Card other) {
        return this.rank > other.rank;
    }

    /** True if this card is outranked by the other. Suits are never compared. */
    public boolean isLowerThan(Card other) {
        return this.rank < other.rank;
    }

    @Override
    public String toString() {
        return RANK_NAMES[this.rank] + getSuitGlyph();
    }
}
