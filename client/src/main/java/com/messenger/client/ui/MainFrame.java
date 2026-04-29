package com.messenger.client.ui;

import com.messenger.client.controller.ChatController;
import com.messenger.client.controller.ChatView;
import com.messenger.client.model.ChatMessage;
import com.messenger.client.model.ChatModel;
import com.messenger.client.model.Contact;
import com.messenger.client.network.Messenger;
import com.messenger.client.protocol.UserInfo;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * The main chat window. Pure view: holds Swing components and forwards user
 * actions to {@link ChatController}; receives controller callbacks via
 * {@link ChatView} and marshals them onto the EDT.
 */
public final class MainFrame extends JFrame implements ChatView {

    private static final String CARD_EMPTY = "empty";
    private static final String CARD_CHAT  = "chat";

    private final Messenger messenger;
    private final ChatController controller;
    private final ChatModel model;
    private final UserListPanel userList;
    private final ChatPanel chatPanel;
    private final CardLayout rightCards = new CardLayout();
    private final JPanel rightSide = new JPanel(rightCards);

    public MainFrame(Messenger messenger, List<UserInfo> initialRoster) {
        super("Telegram — " + messenger.getUsername());
        this.messenger = messenger;
        this.model = new ChatModel(messenger.getUsername());
        this.controller = new ChatController(messenger, model, this);

        List<Contact> contacts = new ArrayList<>(initialRoster.size());
        for (UserInfo ui : initialRoster) {
            contacts.add(new Contact(ui.getUsername(), ui.isOnline()));
        }
        model.setContacts(contacts);

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                messenger.close();
                dispose();
                System.exit(0);
            }
        });

        getContentPane().setBackground(TelegramColors.BG_MAIN);
        setLayout(new BorderLayout());

        chatPanel = new ChatPanel(model, controller::sendMessage);
        userList = new UserListPanel(model, this::onContactSelected);
        userList.rebuild();

        rightSide.add(new EmptyChatPanel(), CARD_EMPTY);
        rightSide.add(chatPanel, CARD_CHAT);
        rightCards.show(rightSide, CARD_EMPTY);

        add(userList, BorderLayout.WEST);
        add(rightSide, BorderLayout.CENTER);

        setMinimumSize(new Dimension(900, 560));
        setSize(1100, 700);
        setLocationRelativeTo(null);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        if (getWidth() > screen.width || getHeight() > screen.height) {
            setSize(Math.min(1100, screen.width - 80), Math.min(700, screen.height - 80));
            setLocationRelativeTo(null);
        }

        controller.start();
    }

    private void onContactSelected(Contact contact) {
        chatPanel.setPeer(contact);
        rightCards.show(rightSide, CARD_CHAT);
    }

    /* ---- ChatView (callbacks come on the reader thread; marshal to EDT) ---- */

    @Override
    public void onOutgoingAppended(String peer, ChatMessage message) {
        // Already on EDT (initiated from inputField action); but be safe.
        SwingUtilities.invokeLater(() -> {
            if (peer.equals(chatPanel.getPeerUsername())) chatPanel.appendMessage(message);
        });
    }

    @Override
    public void onIncomingAppended(String peer, ChatMessage message) {
        SwingUtilities.invokeLater(() -> {
            if (peer.equals(chatPanel.getPeerUsername())) chatPanel.appendMessage(message);
        });
    }

    @Override
    public void onContactStatusChanged(String username) {
        SwingUtilities.invokeLater(() -> {
            userList.refreshContact(username);
            if (username.equals(chatPanel.getPeerUsername())) chatPanel.refreshPeerStatus();
        });
    }

    @Override
    public void onServerError(String text) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                MainFrame.this, text, "Server", JOptionPane.WARNING_MESSAGE));
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(MainFrame.this,
                    "Disconnected from server" + (reason == null ? "" : ": " + reason),
                    "Connection lost", JOptionPane.ERROR_MESSAGE);
            dispose();
            System.exit(0);
        });
    }
}
