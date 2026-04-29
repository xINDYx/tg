package com.messenger.client.ui;

import com.messenger.client.model.ChatMessage;
import com.messenger.client.model.ChatModel;
import com.messenger.client.model.Contact;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.function.BiConsumer;

public final class ChatPanel extends JPanel {

    private final ChatModel model;
    private final BiConsumer<String, String> onSend;

    private Contact peer;

    private final JLabel peerNameLabel = new JLabel();
    private final JLabel peerStatusLabel = new JLabel();
    private final JPanel messagesPanel;
    private final JScrollPane messagesScroll;
    private final JTextField inputField;
    private final JButton sendButton;

    public ChatPanel(ChatModel model, BiConsumer<String, String> onSend) {
        super(new BorderLayout());
        this.model = model;
        this.onSend = onSend;
        setBackground(TelegramColors.BG_MAIN);

        add(buildHeader(), BorderLayout.NORTH);

        messagesPanel = new MessagesContainer();
        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        messagesPanel.setBackground(TelegramColors.BG_MAIN);

        messagesScroll = new JScrollPane(messagesPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        messagesScroll.setBorder(BorderFactory.createEmptyBorder());
        messagesScroll.getViewport().setBackground(TelegramColors.BG_MAIN);
        messagesScroll.getVerticalScrollBar().setUnitIncrement(20);
        add(messagesScroll, BorderLayout.CENTER);

        JPanel inputBar = new JPanel(new BorderLayout(8, 0));
        inputBar.setBackground(TelegramColors.BG_INPUT_BAR);
        inputBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TelegramColors.DIVIDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        inputField = new JTextField();
        inputField.setBackground(TelegramColors.BG_INPUT_FIELD);
        inputField.setForeground(TelegramColors.TEXT_PRIMARY);
        inputField.setCaretColor(TelegramColors.TEXT_PRIMARY);
        inputField.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        inputField.putClientProperty("JTextField.placeholderText", "Message");
        inputField.setFont(inputField.getFont().deriveFont(14f));
        inputField.addActionListener(e -> trySend());
        inputBar.add(inputField, BorderLayout.CENTER);

        sendButton = new RoundIconButton("➤", 38);
        sendButton.setToolTipText("Send (Enter)");
        sendButton.addActionListener(e -> trySend());
        inputBar.add(sendButton, BorderLayout.EAST);

        add(inputBar, BorderLayout.SOUTH);

        showEmpty();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(TelegramColors.BG_HEADER);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TelegramColors.DIVIDER),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)));
        header.setPreferredSize(new Dimension(0, 56));

        JComponent avatar = new JComponent() {
            @Override public Dimension getPreferredSize() { return new Dimension(40, 40); }
            @Override protected void paintComponent(Graphics g) {
                if (peer != null) {
                    new AvatarIcon(peer.getUsername(), 40).paintIcon(this, g, 0, 0);
                }
            }
        };
        avatar.setOpaque(false);
        header.add(avatar, BorderLayout.WEST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        peerNameLabel.setForeground(TelegramColors.TEXT_PRIMARY);
        peerNameLabel.setFont(peerNameLabel.getFont().deriveFont(Font.BOLD, 14f));
        peerNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        peerStatusLabel.setForeground(TelegramColors.TEXT_SECONDARY);
        peerStatusLabel.setFont(peerStatusLabel.getFont().deriveFont(12f));
        peerStatusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        center.add(Box.createVerticalGlue());
        center.add(peerNameLabel);
        center.add(peerStatusLabel);
        center.add(Box.createVerticalGlue());
        header.add(center, BorderLayout.CENTER);

        return header;
    }

    public void setPeer(Contact contact) {
        this.peer = contact;
        peerNameLabel.setText(contact.getUsername());
        peerStatusLabel.setText(contact.isOnline() ? "online" : "last seen recently");
        peerStatusLabel.setForeground(contact.isOnline()
                ? TelegramColors.ACCENT_BLUE_HOV
                : TelegramColors.TEXT_SECONDARY);
        repaint();

        rebuildMessages();
        inputField.setEnabled(true);
        sendButton.setEnabled(true);
        inputField.requestFocusInWindow();
    }

    public void refreshPeerStatus() {
        if (peer == null) return;
        Contact fresh = model.getContact(peer.getUsername());
        if (fresh != null) {
            peer = fresh;
            peerStatusLabel.setText(fresh.isOnline() ? "online" : "last seen recently");
            peerStatusLabel.setForeground(fresh.isOnline()
                    ? TelegramColors.ACCENT_BLUE_HOV
                    : TelegramColors.TEXT_SECONDARY);
        }
    }

    public void showEmpty() {
        peer = null;
        peerNameLabel.setText("");
        peerStatusLabel.setText("");
        messagesPanel.removeAll();
        messagesPanel.revalidate();
        messagesPanel.repaint();
        inputField.setText("");
        inputField.setEnabled(false);
        sendButton.setEnabled(false);
    }

    public boolean isEmpty() {
        return peer == null;
    }

    public String getPeerUsername() {
        return peer != null ? peer.getUsername() : null;
    }

    /**
     * Append one message to the active chat. Does nothing if the active peer
     * doesn't match — caller is responsible for routing.
     */
    public void appendMessage(ChatMessage message) {
        boolean own = message.getSender().equals(model.getSelfUsername());
        addBubble(message, own);
        scrollToBottom();
    }

    private void rebuildMessages() {
        messagesPanel.removeAll();
        if (peer != null) {
            for (ChatMessage m : model.getHistory(peer.getUsername())) {
                boolean own = m.getSender().equals(model.getSelfUsername());
                addBubble(m, own);
            }
        }
        messagesPanel.revalidate();
        messagesPanel.repaint();
        scrollToBottom();
    }

    private void addBubble(ChatMessage m, boolean own) {
        MessageBubble bubble = new MessageBubble(m, own);

        JPanel row = new JPanel(new FlowLayout(own ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        row.add(bubble);

        // Make the row stretch full width so FlowLayout actually has room to align right.
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, bubble.getPreferredSize().height + 4));

        messagesPanel.add(row);
        // BoxLayout.Y_AXIS will not relayout existing siblings until we ask for it
        // explicitly — without revalidate() the new bubble silently fails to render.
        messagesPanel.revalidate();
        messagesPanel.repaint();
    }

    private void scrollToBottom() {
        // First pass: let pending revalidate() run so the new bubble's bounds exist.
        // Second pass: jump the scrollbar — by now getMaximum() reflects content height.
        SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            javax.swing.JScrollBar bar = messagesScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        }));
    }

    private void trySend() {
        if (peer == null) return;
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        inputField.setText("");
        onSend.accept(peer.getUsername(), text);
    }

    /**
     * Container for chat bubbles. Implements {@link Scrollable} so that the
     * BoxLayout column always equals the viewport's width — without this,
     * JViewport sizes the panel to its preferred width (= the widest bubble),
     * the rows can never get wider than that, and FlowLayout.RIGHT/LEFT then
     * pins bubbles to the left edge of the chat area. Telegram aligns own
     * messages right and other messages left; that requires the panel to
     * stretch horizontally.
     */
    private static final class MessagesContainer extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(64, visible.height - 32);
        }
        @Override public boolean getScrollableTracksViewportWidth()  { return true;  }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Round accent-coloured "send" button. */
    private static final class RoundIconButton extends JButton {
        private final int diameter;

        RoundIconButton(String glyph, int diameter) {
            super(glyph);
            this.diameter = diameter;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setForeground(Color.WHITE);
            setFont(getFont().deriveFont(Font.PLAIN, 16f));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(diameter, diameter));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color base = isEnabled()
                    ? (getModel().isRollover() ? TelegramColors.ACCENT_BLUE_HOV : TelegramColors.ACCENT_BLUE)
                    : new Color(0x3A4754);
            g2.setColor(base);
            g2.fillOval(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
