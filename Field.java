import java.util.ArrayList;
import java.util.List;

/**
 * The row of cards in front of the player. Holds up to {@link #MAX_SIZE} slots.
 * Cards arrive face down and are flipped face up when a guess is resolved;
 * survivors stay face up until they are cleared and replaced.
 */
public class Field {

    public static final int MAX_SIZE = 5;

    /** A field position: the card plus whether it is currently hidden. */
    private static class Slot {
        final Card card;
        boolean faceUp;
        /** Whether this slot was face down immediately before the last flip. */
        boolean wasFaceDown;

        Slot(Card card) {
            this.card = card;
            this.faceUp = false;
            this.wasFaceDown = true;
        }
    }

    /** The cards cleared by a correct guess, and how many of them were hidden. */
    public static class Removal {
        public final List<Card> cards;
        public final int faceDownCount;

        Removal(List<Card> cards, int faceDownCount) {
            this.cards = cards;
            this.faceDownCount = faceDownCount;
        }
    }

    private final List<Slot> slots = new ArrayList<>();

    public int size() {
        return this.slots.size();
    }

    public boolean isEmpty() {
        return this.slots.isEmpty();
    }

    /** The card at {@code index}, or null while it is still face down. */
    public Card visibleCardAt(int index) {
        Slot slot = this.slots.get(index);
        return slot.faceUp ? slot.card : null;
    }

    /** Every card in field order, hidden ones included. For post-flip display only. */
    public List<Card> allCards() {
        List<Card> cards = new ArrayList<>();
        for (Slot slot : this.slots) {
            cards.add(slot.card);
        }
        return cards;
    }

    /** Tops the field back up to {@link #MAX_SIZE} with face-down cards. */
    public void refill(Deck deck) {
        while (this.slots.size() < MAX_SIZE) {
            Card card = deck.draw();
            if (card == null) {
                return;
            }
            this.slots.add(new Slot(card));
        }
    }

    /**
     * Turns every surviving card back face down at the end of a turn, so the
     * player never gets a free look at a field they have already seen.
     */
    public void hideAll() {
        for (Slot slot : this.slots) {
            slot.faceUp = false;
        }
    }

    /** Reveals every card, remembering which ones had been hidden. */
    public void flipAll() {
        for (Slot slot : this.slots) {
            slot.wasFaceDown = !slot.faceUp;
            slot.faceUp = true;
        }
    }

    /**
     * Counts field cards strictly higher (or strictly lower) than the played
     * card. Equal ranks match neither direction.
     */
    public int countMatching(Card played, boolean higher) {
        int count = 0;
        for (Slot slot : this.slots) {
            if (matches(slot.card, played, higher)) {
                count++;
            }
        }
        return count;
    }

    /** Clears the cards that satisfied a correct guess off the field. */
    public Removal removeMatching(Card played, boolean higher) {
        List<Card> removed = new ArrayList<>();
        int faceDownCount = 0;
        List<Slot> survivors = new ArrayList<>();

        for (Slot slot : this.slots) {
            if (matches(slot.card, played, higher)) {
                removed.add(slot.card);
                if (slot.wasFaceDown) {
                    faceDownCount++;
                }
            } else {
                survivors.add(slot);
            }
        }

        this.slots.clear();
        this.slots.addAll(survivors);
        return new Removal(removed, faceDownCount);
    }

    private boolean matches(Card fieldCard, Card played, boolean higher) {
        return higher ? fieldCard.isHigherThan(played) : fieldCard.isLowerThan(played);
    }

    /** Renders the field, hiding face-down cards behind "??". */
    @Override
    public String toString() {
        if (this.slots.isEmpty()) {
            return "(empty)";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < this.slots.size(); i++) {
            Slot slot = this.slots.get(i);
            if (i > 0) {
                builder.append("  ");
            }
            builder.append(slot.faceUp ? slot.card.toString() : "??");
        }
        return builder.toString();
    }
}
