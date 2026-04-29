package com.messenger.client.ui;

import com.messenger.client.model.Contact;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * One contact row in the left sidebar (avatar, username, online subtitle).
 * Hover- and selection-aware, custom-painted to match Telegram.
 */
public final class UserListItem extends JComponent {

    private static final int HEIGHT      = 64;
    private static final int AVATAR_SIZE = 44;
    private static final int PAD_LEFT    = 12;
    private static final int PAD_RIGHT   = 14;

    private final Contact contact;
    private final Consumer<Contact> onClick;

    private boolean hovered;
    private boolean selected;

    public UserListItem(Contact contact, Consumer<Contact> onClick) {
        this.contact = contact;
        this.onClick = onClick;

        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setPreferredSize(new Dimension(0, HEIGHT));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, HEIGHT));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
            @Override public void mouseClicked(MouseEvent e) { if (UserListItem.this.onClick != null) UserListItem.this.onClick.accept(contact); }
        });
    }

    public Contact getContact() { return contact; }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    public void refreshFromModel() {
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        Color bg;
        if (selected)      bg = TelegramColors.BG_SELECTED;
        else if (hovered)  bg = TelegramColors.BG_HOVER;
        else               bg = TelegramColors.BG_SIDEBAR;
        g2.setColor(bg);
        g2.fillRect(0, 0, w, h);

        // Avatar
        int avatarY = (h - AVATAR_SIZE) / 2;
        new AvatarIcon(contact.getUsername(), AVATAR_SIZE).paintIcon(this, g2, PAD_LEFT, avatarY);

        // Online dot overlay (bottom-right of avatar)
        if (contact.isOnline()) {
            int dot = 12;
            int dx = PAD_LEFT + AVATAR_SIZE - dot;
            int dy = avatarY + AVATAR_SIZE - dot;
            g2.setColor(bg);
            g2.fillOval(dx - 2, dy - 2, dot + 4, dot + 4);
            g2.setColor(TelegramColors.ONLINE_DOT);
            g2.fillOval(dx, dy, dot, dot);
        }

        int textX = PAD_LEFT + AVATAR_SIZE + 12;
        int textRight = w - PAD_RIGHT;

        // Username (top line)
        g2.setColor(TelegramColors.TEXT_PRIMARY);
        Font nameFont = getFont().deriveFont(Font.BOLD, 14f);
        g2.setFont(nameFont);
        FontMetrics nfm = g2.getFontMetrics();
        String name = clip(contact.getUsername(), nfm, textRight - textX);
        int nameY = h / 2 - 2;
        g2.drawString(name, textX, nameY);

        // Status (bottom line)
        Color statusColor = selected
                ? new Color(0xC2DBF7)
                : (contact.isOnline() ? TelegramColors.ACCENT_BLUE_HOV : TelegramColors.TEXT_SECONDARY);
        g2.setColor(statusColor);
        Font statusFont = getFont().deriveFont(Font.PLAIN, 12f);
        g2.setFont(statusFont);
        FontMetrics sfm = g2.getFontMetrics();
        String status = contact.isOnline() ? "online" : "last seen recently";
        g2.drawString(status, textX, h / 2 + sfm.getAscent() + 2);

        g2.dispose();
    }

    private static String clip(String s, FontMetrics fm, int maxPx) {
        if (fm.stringWidth(s) <= maxPx) return s;
        String ellipsis = "…";
        int ellipsisW = fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            sb.append(s.charAt(i));
            if (fm.stringWidth(sb.toString()) + ellipsisW > maxPx) {
                sb.setLength(sb.length() - 1);
                break;
            }
        }
        return sb + ellipsis;
    }
}
