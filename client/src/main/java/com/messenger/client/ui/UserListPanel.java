package com.messenger.client.ui;

import com.messenger.client.model.ChatModel;
import com.messenger.client.model.Contact;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Sidebar with the list of all known users (excluding self).
 */
public final class UserListPanel extends JPanel {

    private static final int WIDTH = 320;

    private final ChatModel model;
    private final Consumer<Contact> onSelected;
    private final JPanel listHost;
    private final Map<String, UserListItem> rows = new LinkedHashMap<>();

    private String selectedUsername;

    public UserListPanel(ChatModel model, Consumer<Contact> onSelected) {
        super(new BorderLayout());
        this.model = model;
        this.onSelected = onSelected;

        setBackground(TelegramColors.BG_SIDEBAR);
        setPreferredSize(new Dimension(WIDTH, 0));
        setMinimumSize(new Dimension(WIDTH, 0));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, TelegramColors.DIVIDER));

        add(buildHeader(), BorderLayout.NORTH);

        listHost = new JPanel();
        listHost.setLayout(new BoxLayout(listHost, BoxLayout.Y_AXIS));
        listHost.setBackground(TelegramColors.BG_SIDEBAR);

        JScrollPane scroll = new JScrollPane(listHost,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(TelegramColors.BG_SIDEBAR);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(TelegramColors.BG_SIDEBAR);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TelegramColors.DIVIDER),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));
        header.setPreferredSize(new Dimension(0, 56));

        javax.swing.JLabel title = new javax.swing.JLabel("Telegram");
        title.setForeground(TelegramColors.TEXT_PRIMARY);
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 16f));
        header.add(title, BorderLayout.WEST);

        javax.swing.JLabel self = new javax.swing.JLabel(model.getSelfUsername());
        self.setForeground(TelegramColors.TEXT_SECONDARY);
        self.setFont(self.getFont().deriveFont(12f));
        header.add(self, BorderLayout.EAST);

        return header;
    }

    public void rebuild() {
        listHost.removeAll();
        rows.clear();
        for (Contact c : model.getContacts()) {
            UserListItem item = new UserListItem(c, contact -> select(contact.getUsername()));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            rows.put(c.getUsername(), item);
            listHost.add(item);
        }
        listHost.revalidate();
        listHost.repaint();
        if (selectedUsername != null) applySelection();
    }

    public void select(String username) {
        if (username == null) return;
        selectedUsername = username;
        applySelection();
        Contact c = model.getContact(username);
        if (c != null && onSelected != null) onSelected.accept(c);
    }

    public void refreshContact(String username) {
        UserListItem row = rows.get(username);
        if (row != null) {
            row.refreshFromModel();
        } else {
            // New contact appeared (came online without being in initial roster).
            rebuild();
        }
    }

    public String getSelectedUsername() { return selectedUsername; }

    private void applySelection() {
        for (Map.Entry<String, UserListItem> e : rows.entrySet()) {
            e.getValue().setSelected(e.getKey().equals(selectedUsername));
        }
    }
}
