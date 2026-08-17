import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * All of the rules of Fives, with no user interface attached.
 *
 * The engine is driven one turn at a time: call {@link #beginTurn()} to handle
 * the empty-hand draw and the win check, then {@link #takeTurn} to play a card
 * and resolve a guess. Nothing here prints or reads anything, so the same rules
 * back the GUI and any other front end.
 */
public class GameEngine {

    public static final int START_LIFE = 5;
    public static final int START_HAND = 5;
    /** The life pile is a buffer, not a growing resource - the bonus cannot push past this. */
    public static final int LIFE_CAP = 5;

    public enum Status { PLAYING, WON, LOST }

    /** Everything that happened during one resolved turn, for display and logging. */
    public static class TurnResult {
        public final Card played;
        public final boolean higher;
        public final int guess;
        public final int actual;
        public final boolean correct;
        /** The whole field as it looked the moment it was flipped, before any removals. */
        public final List<Card> revealed;
        /** The subset of {@link #revealed} that the correct guess cleared away. */
        public final List<Card> cleared;
        public final int milled;
        public final boolean gainedLife;
        public final Card lifeLost;
        public final String log;

        TurnResult(Card played, boolean higher, int guess, int actual, boolean correct,
                   List<Card> revealed, List<Card> cleared, int milled,
                   boolean gainedLife, Card lifeLost, String log) {
            this.played = played;
            this.higher = higher;
            this.guess = guess;
            this.actual = actual;
            this.correct = correct;
            this.revealed = Collections.unmodifiableList(revealed);
            this.cleared = Collections.unmodifiableList(cleared);
            this.milled = milled;
            this.gainedLife = gainedLife;
            this.lifeLost = lifeLost;
            this.log = log;
        }
    }

    private final Deck deck = new Deck();
    private final List<Card> life = new ArrayList<>();
    private final List<Card> hand = new ArrayList<>();
    private final Field field = new Field();
    private Status status = Status.PLAYING;

    public GameEngine() {
        this.deck.shuffle();
        for (int i = 0; i < START_LIFE; i++) {
            this.life.add(this.deck.draw());
        }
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

    public int getLifeCount() {
        return this.life.size();
    }

    public int getDeckCount() {
        return this.deck.size();
    }

    public int getDiscardCount() {
        return this.deck.discardSize();
    }

    // ------------------------------------------------------------------
    // Turn flow
    // ------------------------------------------------------------------

    /**
     * Prepares the next turn: draws a card if the hand is empty, and declares a
     * win if the deck is empty too. Returns a message, or null if nothing
     * noteworthy happened.
     */
    public String beginTurn() {
        if (this.status != Status.PLAYING || !this.hand.isEmpty()) {
            return null;
        }
        Card drawn = this.deck.draw();
        if (drawn == null) {
            this.status = Status.WON;
            return "Deck and hand are both empty. You win!";
        }
        this.hand.add(drawn);
        return "Hand was empty - drew " + drawn + " from the deck.";
    }

    /**
     * Plays the card at {@code handIndex}, resolves the guess, and advances the
     * game. The returned result carries the revealed field for display.
     */
    public TurnResult takeTurn(int handIndex, boolean higher, int guess) {
        if (this.status != Status.PLAYING) {
            throw new IllegalStateException("The game is already over.");
        }
        Card played = this.hand.remove(handIndex);
        StringBuilder log = new StringBuilder();
        log.append("Played ").append(played).append(" under the field.\n");

        // An empty field can only happen once the deck has run dry, so there is
        // nothing to guess against - the card is simply spent.
        if (this.field.isEmpty()) {
            this.deck.discard(played);
            log.append("The field is empty - ").append(played).append(" goes to the discard pile.");
            return new TurnResult(played, higher, guess, 0, true,
                    new ArrayList<>(), new ArrayList<>(), 0, false, null, log.toString());
        }

        this.field.flipAll();
        List<Card> revealed = this.field.allCards();

        int actual = this.field.countMatching(played, higher);
        boolean correct = actual == guess;
        List<Card> cleared = new ArrayList<>();
        int milled = 0;
        boolean gainedLife = false;
        Card lifeLost = null;

        if (correct) {
            Field.Removal removal = this.field.removeMatching(played, higher);
            cleared = removal.cards;
            this.deck.discardAll(cleared);
            this.deck.discard(played);
            log.append("Correct - ").append(describe(actual, higher))
               .append(". Cleared ").append(cleared).append(".\n");

            if (removal.faceDownCount > 0) {
                milled = this.deck.mill(removal.faceDownCount);
                log.append("Milled ").append(milled).append(" card(s) from the deck.\n");
            }

            // Sweeping the field - clearing every card with one guess - is the
            // hardest play available, so it is what pays a life back.
            boolean swept = this.field.isEmpty();
            if (swept && getLifeCount() >= LIFE_CAP) {
                // Nothing to heal, so the reward is progress instead: a sweep is
                // never wasted.
                int extra = this.deck.mill(1);
                milled += extra;
                log.append(extra > 0
                        ? "Swept the field at full life - milled an extra card.\n"
                        : "Swept the field, but the deck is empty.\n");
            } else if (swept) {
                Card bonus = this.deck.draw();
                if (bonus != null) {
                    this.life.add(bonus);
                    gainedLife = true;
                    log.append("Swept the field - you gain a life! (")
                       .append(getLifeCount()).append(" now)\n");
                }
            }

            this.field.refill(this.deck);
        } else {
            this.deck.discard(played);
            log.append("Wrong - there ").append(wasWere(actual)).append(" actually ")
               .append(describe(actual, higher)).append(".\n");
            lifeLost = this.life.remove(this.life.size() - 1);
            this.hand.add(lifeLost);
            log.append("Took ").append(lifeLost).append(" from the life pile into your hand. (")
               .append(getLifeCount()).append(" left)\n");
        }

        // Survivors go back face down, so every turn starts with a fully hidden field.
        this.field.hideAll();

        if (this.life.isEmpty()) {
            this.status = Status.LOST;
            log.append("Your life pile is empty. You lose.");
        }

        return new TurnResult(played, higher, guess, actual, correct,
                revealed, cleared, milled, gainedLife, lifeLost, log.toString().trim());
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
