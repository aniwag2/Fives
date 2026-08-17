import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Fives - a single-player card game played with a standard 52-card deck.
 *
 * Each turn you play a card under the field, guess how many field cards beat it
 * (or fall short of it), then flip the field to find out. Exact guesses clear
 * cards and burn the deck down; wrong guesses cost you a life.
 *
 * You win by emptying the deck and your hand. You lose when the life pile runs out.
 *
 * Entry point only - the rules live in {@link GameEngine} and the table is
 * drawn by {@link FivesFrame}.
 */
public class game {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // The cross-platform look and feel is a perfectly good fallback.
            }
            new FivesFrame().setVisible(true);
        });
    }
}
