import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * All of the rules of Fives, with no user interface attached.
 *
 * Play a card under the field and guess how many of the five face-down cards
 * beat it. Guess right and those cards join your won pile and you draw two;
 * guess wrong and the whole field is discarded. Either way the field is swept
 * and dealt fresh, so every turn faces five unknowns.
 *
 * The discard pile is shuffled back in whenever the deck runs out, so the only
 * way a card leaves circulation for good is by being won. Winning means getting
 * every last card into your won pile and hand; losing means running out of hand.
 *
 * The engine prints and reads nothing, so the same rules back the GUI and any
 * other front end.
 */
public class GameEngine {

    public static final int START_HAND = 5;
    /**
     * Cards drawn for a correct guess. This is the difficulty dial: the deck
     * empties as you play, and emptying it is how you win, so a bigger number
     * is both a faster game and a more forgiving one.
     */
    public static final int DRAW_ON_CORRECT = 2;

    public enum Status { PLAYING, WON, LOST }

    /** Everything that happened during one resolved turn, for display and logging. */
    public static class TurnResult {
        public final Card played;
        public final boolean higher;
        public final int guess;
        public final int actual;
        public final boolean correct;
        /** The whole field as it looked the moment it was flipped. */
        public final List<Card> revealed;
        /** The subset of {@link #revealed} that a correct guess won. */
        public final List<Card> cleared;
        /** Cards swept off the field into the face-down discard pile. */
        public final List<Card> discarded;
        public final int drawn;
        /** True if the discard pile was shuffled back into the deck this turn. */
        public final boolean reshuffled;
        public final String log;

        TurnResult(Card played, boolean higher, int guess, int actual, boolean correct,
                   List<Card> revealed, List<Card> cleared, List<Card> discarded,
                   int drawn, boolean reshuffled, String log) {
            this.played = played;
            this.higher = higher;
            this.guess = guess;
            this.actual = actual;
            this.correct = correct;
            this.revealed = Collections.unmodifiableList(revealed);
            this.cleared = Collections.unmodifiableList(cleared);
            this.discarded = Collections.unmodifiableList(discarded);
            this.drawn = drawn;
            this.reshuffled = reshuffled;
            this.log = log;
        }
    }

    private final Deck deck = new Deck();
    private final List<Card> hand = new ArrayList<>();
    private final List<Card> won = new ArrayList<>();
    private final Field field = new Field();
    private Status status = Status.PLAYING;

    public GameEngine() {
        this.deck.shuffle();
        this.field.refill(this.deck);
        for (int i = 0; i < START_HAND; i++) {
            this.hand.add(this.deck.draw());
        }
    }

    // ------------------------------------------------------------------
    // State, read-only
    // ------------------------------------------------------------------

    public Status getStatus() {
        return this.status;
    }

    public List<Card> getHand() {
        return Collections.unmodifiableList(this.hand);
    }

    public Field getField() {
        return this.field;
    }

    public int getDeckCount() {
        return this.deck.size();
    }

    public int getWonCount() {
        return this.won.size();
    }

    public int getDiscardCount() {
        return this.deck.discardSize();
    }

    /**
     * The won pile sorted by rank, for the player to review. The discard pile is
     * face down and deliberately has no equivalent - what you buried is meant to
     * be forgotten.
     */
    public List<Card> getWonSorted() {
        List<Card> sorted = new ArrayList<>(this.won);
        sorted.sort(Comparator.comparingInt(Card::getRank).thenComparing(Card::getSuit));
        return sorted;
    }

    // ------------------------------------------------------------------
    // Turns
    // ------------------------------------------------------------------

    /**
     * Plays the card at {@code handIndex}, resolves the guess, sweeps and deals
     * a fresh field, then settles the game if the deck or the hand has run out.
     */
    public TurnResult takeTurn(int handIndex, boolean higher, int guess) {
        if (this.status != Status.PLAYING) {
            throw new IllegalStateException("The game is already over.");
        }
        Card played = this.hand.remove(handIndex);
        StringBuilder log = new StringBuilder();
        log.append("Played ").append(played).append(" under the field.\n");

        this.field.flipAll();
        List<Card> revealed = this.field.allCards();

        int actual = this.field.countMatching(played, higher);
        boolean correct = actual == guess;
        List<Card> cleared = new ArrayList<>();
        int drawn = 0;

        if (correct) {
            cleared = this.field.removeMatching(played, higher);
            this.won.addAll(cleared);
            this.won.add(played);
            log.append("Correct - ").append(describe(actual, higher))
               .append(". Won ").append(cleared).append(" and ").append(played).append(".\n");
        } else {
            this.deck.discard(played);
            log.append("Wrong - there ").append(wasWere(actual)).append(" actually ")
               .append(describe(actual, higher)).append(".\n");
        }

        // Whatever is left on the field is discarded face down, either way.
        List<Card> discarded = this.field.clear();
        this.deck.discardAll(discarded);
        if (!discarded.isEmpty()) {
            log.append("Discarded ").append(discarded.size()).append(" card")
               .append(discarded.size() == 1 ? "" : "s").append(" face down.\n");
        }

        int reshufflesBefore = this.deck.getReshuffleCount();

        if (correct) {
            for (int i = 0; i < DRAW_ON_CORRECT; i++) {
                Card card = this.deck.draw();
                if (card == null) {
                    break;
                }
                this.hand.add(card);
                drawn++;
            }
            if (drawn > 0) {
                log.append("Drew ").append(drawn).append(" card")
                   .append(drawn == 1 ? "" : "s").append(".\n");
            }
        }

        this.field.refill(this.deck);

        boolean reshuffled = this.deck.getReshuffleCount() > reshufflesBefore;
        if (reshuffled) {
            log.append("The deck ran out - the discard pile was shuffled back in.\n");
        }

        // Winning means deck and discard are both gone, which can only happen by
        // funnelling every card into the won pile and your hand.
        if (this.deck.isExhausted()) {
            this.status = Status.WON;
            log.append("Deck and discard are both empty. You win!");
        } else if (this.hand.isEmpty()) {
            this.status = Status.LOST;
            log.append("Your hand is empty. You lose.");
        }

        return new TurnResult(played, higher, guess, actual, correct,
                revealed, cleared, discarded, drawn, reshuffled, log.toString().trim());
    }

    public static String direction(boolean higher) {
        return higher ? "higher" : "lower";
    }

    /** e.g. "1 card higher" or "3 cards lower". */
    public static String describe(int count, boolean higher) {
        return count + (count == 1 ? " card " : " cards ") + direction(higher);
    }

    public static String wasWere(int count) {
        return count == 1 ? "was" : "were";
    }
}
