package com.messenger.client.ui;

import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Round avatar with the user's first letter on a stable hash-derived background —
 * mirrors Telegram's empty-avatar style.
 */
public final class AvatarIcon implements Icon {

    private final String username;
    private final int size;

    public AvatarIcon(String username, int size) {
        this.username = username == null ? "?" : username;
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        Color bg = TelegramColors.avatarFor(username);
        g2.setColor(bg);
        g2.fillOval(x, y, size, size);

        String initial = username.isEmpty()
                ? "?"
                : username.substring(0, 1).toUpperCase();

        Font font = (c != null ? c.getFont() : g2.getFont()).deriveFont(Font.BOLD, size * 0.42f);
        g2.setFont(font);
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(initial);
        int tx = x + (size - tw) / 2;
        int ty = y + (size - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(initial, tx, ty);

        g2.dispose();
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }
}
