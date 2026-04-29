package com.messenger.client.ui;

import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Placeholder shown in the right pane when no chat is selected — matches
 * Telegram's "Select a chat to start messaging" state.
 */
public final class EmptyChatPanel extends JPanel {

    private static final String TEXT = "Select a chat to start messaging";
    private static final float  TEXT_SIZE = 13f;

    public EmptyChatPanel() {
        super(new BorderLayout());
        setBackground(TelegramColors.BG_MAIN);

        JPanel pill = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x182533));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() {
                FontMetrics fm = getFontMetrics(getFont().deriveFont(TEXT_SIZE));
                return new Dimension(fm.stringWidth(TEXT) + 36, fm.getHeight() + 18);
            }
        };
        pill.setOpaque(false);
        pill.setLayout(new BorderLayout());

        JLabel label = new JLabel(TEXT, SwingConstants.CENTER);
        label.setForeground(TelegramColors.TEXT_PRIMARY);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, TEXT_SIZE));
        pill.add(label, BorderLayout.CENTER);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.add(pill);

        add(center, BorderLayout.CENTER);
    }
}
