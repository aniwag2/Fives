import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.UIManager;

/**
 * The Fives table: field, hand, and the two-step guess controls.
 * Owns no rules - every decision is delegated to {@link GameEngine}.
 */
public class FivesFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** How long the flipped field stays up before the turn moves on. */
    private static final int REVEAL_SECONDS = 5;

    private static final Color FELT = new Color(0x35654D);
    private static final Color FELT_DARK = new Color(0x2A5140);
    private static final Color TEXT = new Color(0xF5F7FA);
    private static final Color ACCENT = new Color(0xF1C40F);

    /** Where we are within a turn. */
    private enum Phase { CHOOSE_CARD, CHOOSE_DIRECTION, CHOOSE_COUNT, REVEAL, OVER }

    private GameEngine engine;
    private Phase phase;
    private int selectedHandIndex = -1;
    private Boolean chosenDirection;
    private GameEngine.TurnResult pending;

    private final CardView[] fieldViews = new CardView[Field.MAX_SIZE];
    /** The hand row is laid out by hand, so it can fan when it gets crowded. */
    private static final int HAND_ROW_SLOTS = 8;
    private static final int HAND_ROW_WIDTH = HAND_ROW_SLOTS * (CardView.WIDTH + 8) + 16;
    /** Never overlap so far that a card is hard to click. */
    private static final int MIN_CARD_STEP = 22;

    private final List<CardView> handViews = new ArrayList<>();
    private final JPanel handPanel = new JPanel((java.awt.LayoutManager) null);
    private final CardView playedView = new CardView();

    private final JLabel statusLabel = new JLabel();
    private final JButton wonButton = new JButton("View won pile");
    private final JLabel promptLabel = new JLabel();
    private final JButton higherButton = new JButton("Higher");
    private final JButton lowerButton = new JButton("Lower");
    private final JButton[] countButtons = new JButton[Field.MAX_SIZE];
    private final JButton continueButton = new JButton("Continue");
    private final JTextArea log = new JTextArea(7, 60);

    private final Timer revealTimer = new Timer(1000, e -> tickReveal());
    private int secondsLeft;

    public FivesFrame() {
        super("Fives");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setJMenuBar(buildMenuBar());
        add(buildTable(), BorderLayout.CENTER);
        add(buildLogPane(), BorderLayout.SOUTH);
        // Deal before packing, so the hand row is measured with cards in it.
        newGame();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------
    // Construction
    // ------------------------------------------------------------------

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu gameMenu = new JMenu("Game");
        // Ctrl+N on Windows and Linux, Cmd+N on a Mac.
        int shortcut = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenuItem newItem = new JMenuItem("New game");
        newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcut));
        newItem.addActionListener(e -> confirmNewGame());

        JMenuItem wonItem = new JMenuItem("View won pile");
        wonItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_W, shortcut));
        wonItem.addActionListener(e -> showWonPile());

        JMenuItem rulesItem = new JMenuItem("How to play");
        rulesItem.addActionListener(e -> showRules());
        JMenuItem quitItem = new JMenuItem("Quit");
        quitItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, shortcut));
        quitItem.addActionListener(e -> dispose());
        gameMenu.add(newItem);
        gameMenu.add(wonItem);
        gameMenu.add(rulesItem);
        gameMenu.addSeparator();
        gameMenu.add(quitItem);
        bar.add(gameMenu);
        return bar;
    }

    private JComponent buildTable() {
        JPanel table = new JPanel();
        table.setLayout(new BoxLayout(table, BoxLayout.Y_AXIS));
        table.setBackground(FELT);
        table.setBorder(BorderFactory.createEmptyBorder(10, 16, 12, 16));

        statusLabel.setForeground(TEXT);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        statusRow.add(statusLabel);
        wonButton.addActionListener(e -> showWonPile());
        statusRow.add(wonButton);
        table.add(statusRow);
        table.add(Box.createVerticalStrut(10));

        table.add(sectionLabel("FIELD"));
        JPanel fieldPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        fieldPanel.setOpaque(false);
        for (int i = 0; i < fieldViews.length; i++) {
            fieldViews[i] = new CardView();
            fieldPanel.add(fieldViews[i]);
        }
        fieldPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        table.add(fieldPanel);

        table.add(Box.createVerticalStrut(6));
        table.add(sectionLabel("YOU PLAYED"));
        JPanel playedPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        playedPanel.setOpaque(false);
        playedPanel.add(playedView);
        playedPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        table.add(playedPanel);

        table.add(Box.createVerticalStrut(6));
        promptLabel.setForeground(ACCENT);
        promptLabel.setFont(promptLabel.getFont().deriveFont(Font.BOLD, 15f));
        promptLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        promptLabel.setHorizontalAlignment(SwingConstants.CENTER);
        table.add(promptLabel);
        table.add(Box.createVerticalStrut(6));
        table.add(buildControls());

        table.add(Box.createVerticalStrut(8));
        table.add(sectionLabel("YOUR HAND"));
        handPanel.setOpaque(false);
        handPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        // Reserve a full row so the window never resizes as the hand grows or shrinks.
        Dimension handSize = new Dimension(HAND_ROW_WIDTH, CardView.HEIGHT + 12);
        handPanel.setPreferredSize(handSize);
        handPanel.setMinimumSize(handSize);
        handPanel.setMaximumSize(handSize);
        table.add(handPanel);

        return table;
    }

    private JComponent buildControls() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        controls.setOpaque(false);
        controls.setAlignmentX(Component.CENTER_ALIGNMENT);

        higherButton.addActionListener(e -> chooseDirection(true));
        lowerButton.addActionListener(e -> chooseDirection(false));
        controls.add(higherButton);
        controls.add(lowerButton);
        controls.add(Box.createHorizontalStrut(12));

        for (int i = 0; i < countButtons.length; i++) {
            final int count = i + 1;
            countButtons[i] = new JButton(String.valueOf(count));
            countButtons[i].addActionListener(e -> chooseCount(count));
            controls.add(countButtons[i]);
        }

        controls.add(Box.createHorizontalStrut(12));
        continueButton.addActionListener(e -> finishTurn());
        controls.add(continueButton);
        return controls;
    }

    private JComponent buildLogPane() {
        log.setEditable(false);
        log.setFont(new Font("Monospaced", Font.PLAIN, 12));
        log.setBackground(FELT_DARK);
        log.setForeground(TEXT);
        log.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane pane = new JScrollPane(log);
        pane.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, FELT_DARK));
        pane.setPreferredSize(new Dimension(640, 96));
        return pane;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(0xBFD8CB));
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    // ------------------------------------------------------------------
    // Game flow
    // ------------------------------------------------------------------

    /**
     * Deals a new game, checking first if one is already under way. The reveal
     * countdown is deliberately left running while the prompt is up, so this
     * cannot be used to freeze a flipped field and study it.
     */
    private void confirmNewGame() {
        boolean underway = engine != null
                && engine.getStatus() == GameEngine.Status.PLAYING
                && engine.getDiscardCount() > 0;
        if (underway) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Abandon this game and deal a new one?", "New game",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        newGame();
    }

    private void newGame() {
        stopRevealCountdown();
        this.engine = new GameEngine();
        this.pending = null;
        this.selectedHandIndex = -1;
        this.chosenDirection = null;
        log.setText("");
        append("New game. Win every card into your won pile; don't run out of hand.");
        startTurn();
    }

    private void startTurn() {
        this.pending = null;
        this.selectedHandIndex = -1;
        this.chosenDirection = null;
        playedView.showEmpty();

        if (engine.getStatus() != GameEngine.Status.PLAYING) {
            this.phase = Phase.OVER;
            refresh();
            announceEnd();
            return;
        }
        this.phase = Phase.CHOOSE_CARD;
        refresh();
    }

    private void selectHandCard(int index) {
        if (phase != Phase.CHOOSE_CARD && phase != Phase.CHOOSE_DIRECTION
                && phase != Phase.CHOOSE_COUNT) {
            return;
        }
        // Re-picking a card resets the rest of the guess.
        this.selectedHandIndex = index;
        this.chosenDirection = null;
        this.phase = Phase.CHOOSE_DIRECTION;
        refresh();
    }

    private void chooseDirection(boolean higher) {
        if (phase != Phase.CHOOSE_DIRECTION && phase != Phase.CHOOSE_COUNT) {
            return;
        }
        this.chosenDirection = higher;
        this.phase = Phase.CHOOSE_COUNT;
        refresh();
    }

    private void chooseCount(int count) {
        if (phase != Phase.CHOOSE_COUNT || count > engine.getField().size()) {
            return;
        }
        this.pending = engine.takeTurn(selectedHandIndex, chosenDirection, count);
        this.phase = Phase.REVEAL;
        append(pending.log);
        refresh();
        // The field is only yours to study for a few seconds - no memorising it
        // at leisure. The last reveal of a game waits for a click instead.
        if (engine.getStatus() == GameEngine.Status.PLAYING) {
            startRevealCountdown();
        }
    }

    private void startRevealCountdown() {
        this.secondsLeft = REVEAL_SECONDS;
        continueButton.setText("Continue (" + secondsLeft + ")");
        revealTimer.restart();
    }

    private void stopRevealCountdown() {
        revealTimer.stop();
        continueButton.setText("Continue");
    }

    private void tickReveal() {
        if (phase != Phase.REVEAL) {
            stopRevealCountdown();
            return;
        }
        this.secondsLeft--;
        if (secondsLeft <= 0) {
            finishTurn();
        } else {
            continueButton.setText("Continue (" + secondsLeft + ")");
        }
    }

    private void finishTurn() {
        if (phase != Phase.REVEAL) {
            return;
        }
        stopRevealCountdown();
        if (engine.getStatus() != GameEngine.Status.PLAYING) {
            this.phase = Phase.OVER;
            refresh();
            announceEnd();
            return;
        }
        startTurn();
    }

    private void announceEnd() {
        boolean won = engine.getStatus() == GameEngine.Status.WON;
        String message = won
                ? "You cleared the deck and discard pile. You win!"
                : "Your hand is empty. You lose.";
        int choice = JOptionPane.showConfirmDialog(this, message + "\n\nPlay again?",
                won ? "You win" : "You lose", JOptionPane.YES_NO_OPTION,
                won ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            newGame();
        }
    }

    /**
     * Lays the won pile out face up, sorted by rank. The rules let you read this
     * pile to inform a guess; the discard pile is face down and has no viewer.
     */
    private void showWonPile() {
        List<Card> discarded = engine.getWonSorted();
        JPanel grid = new JPanel(new java.awt.GridLayout(0, 9, 6, 6));
        grid.setBackground(FELT);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        if (discarded.isEmpty()) {
            JLabel empty = new JLabel("You have not won any cards yet.");
            empty.setForeground(TEXT);
            JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 30));
            wrapper.setBackground(FELT);
            wrapper.add(empty);
            JOptionPane.showMessageDialog(this, wrapper, "Won pile",
                    JOptionPane.PLAIN_MESSAGE);
            return;
        }

        for (Card card : discarded) {
            CardView view = new CardView();
            view.showCard(card);
            grid.add(view);
        }

        JScrollPane pane = new JScrollPane(grid);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        pane.setPreferredSize(new Dimension(
                Math.min(9, discarded.size()) * (CardView.WIDTH + 6) + 40,
                Math.min(4, (discarded.size() + 8) / 9) * (CardView.HEIGHT + 6) + 40));
        JOptionPane.showMessageDialog(this, pane,
                "Won pile - " + discarded.size() + " card"
                        + (discarded.size() == 1 ? "" : "s"),
                JOptionPane.PLAIN_MESSAGE);
    }

    private void showRules() {
        JOptionPane.showMessageDialog(this,
                "Play a card from your hand, then guess how many of the five field\n"
              + "cards are higher (or lower) than it. Cards of equal rank count as\n"
              + "neither.\n\n"
              + "Guess exactly right and the matching cards join your won pile along\n"
              + "with the card you played, and you draw " + GameEngine.DRAW_ON_CORRECT + " cards.\n"
              + "Guess wrong and the card you played is discarded face down.\n\n"
              + "Either way the rest of the field is discarded and five fresh cards\n"
              + "are dealt face down, so every turn faces five unknowns.\n\n"
              + "When the deck runs out the discard pile is shuffled back into it, so\n"
              + "the only way a card leaves for good is by being won.\n\n"
              + "Your won pile stays face up and you may read it any time to work out\n"
              + "what is left. The discard pile is face down and stays that way.\n\n"
              + "Win by clearing the deck and discard pile both to zero. Lose if your\n"
              + "hand runs out.",
                "How to play", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------
    // Rendering
    // ------------------------------------------------------------------

    private void refresh() {
        // The discard recycles into the deck, so the two are one pool and their
        // sum is the number that has to reach zero.
        int left = engine.getDeckCount() + engine.getDiscardCount();
        statusLabel.setText(String.format(
                "Hand  %d          Left to clear  %d          Won  %d",
                engine.getHand().size(), left, engine.getWonCount()));
        statusLabel.setToolTipText(String.format(
                "%d in the deck, %d in the discard pile (which reshuffles when the deck runs out)",
                engine.getDeckCount(), engine.getDiscardCount()));

        renderField();
        renderHand();
        renderControls();
    }

    private void renderField() {
        Field field = engine.getField();
        for (int i = 0; i < fieldViews.length; i++) {
            CardView view = fieldViews[i];
            view.resetMarks();
            if (pending != null) {
                // Freeze the flipped field so the player can read the outcome.
                if (i < pending.revealed.size()) {
                    Card card = pending.revealed.get(i);
                    view.showCard(card);
                    boolean wasCleared = pending.correct && pending.cleared.contains(card);
                    view.setCleared(wasCleared);
                    // Only fade survivors when there is something to contrast them against.
                    view.setDimmed(!pending.cleared.isEmpty() && !wasCleared);
                } else {
                    view.showEmpty();
                }
            } else if (i < field.size()) {
                Card visible = field.visibleCardAt(i);
                if (visible == null) {
                    view.showBack();
                } else {
                    view.showCard(visible);
                }
            } else {
                view.showEmpty();
            }
        }
        if (pending != null) {
            playedView.showCard(pending.played);
        } else if (selectedHandIndex >= 0 && selectedHandIndex < engine.getHand().size()) {
            // Preview the card you are about to commit.
            playedView.showCard(engine.getHand().get(selectedHandIndex));
        } else {
            playedView.showEmpty();
        }
    }

    private void renderHand() {
        List<Card> hand = engine.getHand();
        while (handViews.size() < hand.size()) {
            final int index = handViews.size();
            CardView view = new CardView();
            view.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (index < engine.getHand().size()) {
                        selectHandCard(index);
                    }
                }
            });
            handViews.add(view);
            handPanel.add(view);
        }
        // A correct guess nets a card, so the hand can outgrow the row. Once it
        // does, fan the cards so they overlap rather than spilling out of view.
        int count = hand.size();
        int width = handPanel.getWidth() > 0 ? handPanel.getWidth() : HAND_ROW_WIDTH;
        int step = CardView.WIDTH + 8;
        if (count > 1) {
            int fitted = (width - CardView.WIDTH - 16) / (count - 1);
            step = Math.max(MIN_CARD_STEP, Math.min(step, fitted));
        }
        int spread = CardView.WIDTH + (count - 1) * step;
        int x = Math.max(8, (width - spread) / 2);

        for (int i = 0; i < handViews.size(); i++) {
            CardView view = handViews.get(i);
            view.resetMarks();
            if (i < count) {
                view.showCard(hand.get(i));
                view.setSelected(i == selectedHandIndex && pending == null);
                view.setVisible(true);
                view.setBounds(x + i * step, 4, CardView.WIDTH, CardView.HEIGHT);
                // Later cards sit on top, so the fan reads left to right and a
                // click in an overlap lands on the card you can actually see.
                handPanel.setComponentZOrder(view, count - 1 - i);
                view.setCursor(java.awt.Cursor.getPredefinedCursor(
                        phase == Phase.REVEAL || phase == Phase.OVER
                                ? java.awt.Cursor.DEFAULT_CURSOR
                                : java.awt.Cursor.HAND_CURSOR));
            } else {
                view.setVisible(false);
            }
        }
        handPanel.revalidate();
        handPanel.repaint();
    }

    private void renderControls() {
        boolean choosingDirection = phase == Phase.CHOOSE_DIRECTION || phase == Phase.CHOOSE_COUNT;
        higherButton.setEnabled(choosingDirection);
        lowerButton.setEnabled(choosingDirection);
        markDirection(higherButton, Boolean.TRUE.equals(chosenDirection));
        markDirection(lowerButton, Boolean.FALSE.equals(chosenDirection));

        int fieldSize = engine.getField().size();
        for (int i = 0; i < countButtons.length; i++) {
            countButtons[i].setEnabled(phase == Phase.CHOOSE_COUNT && (i + 1) <= fieldSize);
        }
        continueButton.setEnabled(phase == Phase.REVEAL);

        switch (phase) {
            case CHOOSE_CARD:
                promptLabel.setText("Choose a card from your hand.");
                break;
            case CHOOSE_DIRECTION:
                promptLabel.setText("Higher or lower than "
                        + engine.getHand().get(selectedHandIndex) + "?");
                break;
            case CHOOSE_COUNT:
                promptLabel.setText("How many of the " + fieldSize + " field cards are "
                        + GameEngine.direction(chosenDirection) + " than "
                        + engine.getHand().get(selectedHandIndex) + "?");
                break;
            case REVEAL:
                promptLabel.setText(pending.correct
                        ? "Correct - " + GameEngine.describe(pending.actual, pending.higher) + "."
                        : "Wrong - there " + GameEngine.wasWere(pending.actual) + " "
                                + GameEngine.describe(pending.actual, pending.higher) + ".");
                break;
            case OVER:
            default:
                promptLabel.setText(engine.getStatus() == GameEngine.Status.WON
                        ? "You win!" : "You lose.");
                break;
        }
    }

    /** Rings the chosen direction so the guess reads back at a glance. */
    private void markDirection(JButton button, boolean chosen) {
        button.setBorder(chosen
                ? BorderFactory.createLineBorder(ACCENT, 2)
                : UIManager.getBorder("Button.border"));
    }

    private void append(String text) {
        log.append(text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }
}
