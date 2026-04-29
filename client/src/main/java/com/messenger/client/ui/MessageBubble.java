package com.messenger.client.ui;

import com.messenger.client.model.ChatMessage;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.JComponent;
import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * One Telegram-style chat bubble. Owns its own text wrap so the bubble shrinks
 * to fit short messages and grows to a sensible max width for long ones.
 */
public final class MessageBubble extends JComponent {

    private static final int MAX_WIDTH    = 460;
    private static final int PAD_X        = 12;
    private static final int PAD_TOP      = 7;
    private static final int PAD_BOTTOM   = 6;
    private static final int RADIUS       = 14;
    private static final int TIME_GAP     = 4;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final String text;
    private final String time;
    private final boolean own;

    private List<String> lines;       // computed lazily
    private int contentWidth;         // px of widest wrapped line
    private int contentHeight;        // px of all lines stacked

    public MessageBubble(ChatMessage message, boolean own) {
        this.text = message.getText();
        this.time = TIME_FMT.format(Instant.ofEpochMilli(message.getTimestamp()).atZone(ZoneId.systemDefault()));
        this.own = own;
        setOpaque(false);
        setFont(safeFont(14f));
    }

    private Font timeFont() {
        return safeFont(11f);
    }

    /**
     * Resolves a usable font without relying on {@link #getFont()}, which
     * returns {@code null} for an unparented anonymous {@link JComponent}
     * (no UI delegate, no parent to inherit from). That null cascades into
     * {@code getFont().deriveFont(...)} and throws NPE inside the constructor —
     * which the EDT silently swallows, breaking the entire send-message flow.
     */
    private static Font safeFont(float size) {
        Font base = UIManager.getFont("defaultFont");
        if (base == null) base = UIManager.getFont("Label.font");
        if (base == null) base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        return base.deriveFont(size);
    }

    private void ensureLayout() {
        if (lines != null) return;
        FontMetrics fm = getFontMetrics(getFont());
        int maxLine = MAX_WIDTH - 2 * PAD_X;
        lines = wrap(text, fm, maxLine);

        int widest = 0;
        for (String l : lines) widest = Math.max(widest, fm.stringWidth(l));
        contentWidth = widest;
        contentHeight = fm.getHeight() * Math.max(1, lines.size());
    }

    private static List<String> wrap(String text, FontMetrics fm, int maxPx) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            out.add("");
            return out;
        }
        for (String paragraph : text.split("\n", -1)) {
            wrapParagraph(paragraph, fm, maxPx, out);
        }
        return out;
    }

    private static void wrapParagraph(String paragraph, FontMetrics fm, int maxPx, List<String> out) {
        if (paragraph.isEmpty()) {
            out.add("");
            return;
        }
        StringBuilder line = new StringBuilder();
        for (String word : paragraph.split(" ")) {
            if (word.isEmpty()) continue;
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) <= maxPx) {
                if (line.length() > 0) line.append(' ');
                line.append(word);
            } else {
                if (line.length() > 0) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                if (fm.stringWidth(word) > maxPx) {
                    StringBuilder buf = new StringBuilder();
                    for (int i = 0; i < word.length(); i++) {
                        char c = word.charAt(i);
                        if (buf.length() > 0 && fm.stringWidth(buf.toString() + c) > maxPx) {
                            out.add(buf.toString());
                            buf.setLength(0);
                        }
                        buf.append(c);
                    }
                    line.append(buf);
                } else {
                    line.append(word);
                }
            }
        }
        out.add(line.toString());
    }

    @Override
    public Dimension getPreferredSize() {
        ensureLayout();
        FontMetrics tfm = getFontMetrics(timeFont());
        int timeW = tfm.stringWidth(time);
        int width = Math.max(contentWidth, timeW) + 2 * PAD_X;
        int height = PAD_TOP + contentHeight + TIME_GAP + tfm.getHeight() + PAD_BOTTOM;
        return new Dimension(Math.min(MAX_WIDTH, width), height);
    }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override
    protected void paintComponent(Graphics g) {
        ensureLayout();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color bubble = own ? TelegramColors.BUBBLE_OWN : TelegramColors.BUBBLE_OTHER;
        g2.setColor(bubble);
        g2.fillRoundRect(0, 0, w, h, RADIUS, RADIUS);

        g2.setColor(TelegramColors.TEXT_PRIMARY);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int y = PAD_TOP + fm.getAscent();
        for (String line : lines) {
            g2.drawString(line, PAD_X, y);
            y += fm.getHeight();
        }

        g2.setFont(timeFont());
        g2.setColor(own ? TelegramColors.TEXT_TIME_OWN : TelegramColors.TEXT_TIME_OTHER);
        FontMetrics tfm = g2.getFontMetrics();
        int tx = w - PAD_X - tfm.stringWidth(time);
        int ty = h - PAD_BOTTOM - tfm.getDescent();
        g2.drawString(time, tx, ty);

        g2.dispose();
    }
}
