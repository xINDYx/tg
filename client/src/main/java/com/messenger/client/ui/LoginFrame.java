package com.messenger.client.ui;

import com.messenger.client.network.Messenger;
import com.messenger.client.network.ServerConnection;
import com.messenger.client.protocol.Message;
import com.messenger.client.protocol.MessageType;
import com.messenger.client.protocol.UserInfo;
import com.messenger.client.ui.theme.TelegramColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

public final class LoginFrame extends JFrame {

    private static final int FRAME_WIDTH  = 380;
    private static final int FRAME_HEIGHT = 520;

    private final JTextField serverField   = new JTextField("localhost:5050");
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton      = new JButton("Sign In");
    private final JLabel errorLabel        = new JLabel(" ");

    public LoginFrame() {
        super("Telegram");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(FRAME_WIDTH, FRAME_HEIGHT);
        setResizable(false);
        setLocationRelativeTo(null);

        getContentPane().setBackground(TelegramColors.BG_MAIN);
        setLayout(new BorderLayout());

        add(buildContent(), BorderLayout.CENTER);

        // Validate as you type so the button reflects readiness.
        usernameField.getDocument().addDocumentListener(new SimpleDocListener(this::updateButtonState));
        passwordField.getDocument().addDocumentListener(new SimpleDocListener(this::updateButtonState));
        serverField.getDocument().addDocumentListener(new SimpleDocListener(this::updateButtonState));
        updateButtonState();

        ActionListener submit = e -> attemptLogin();
        loginButton.addActionListener(submit);
        usernameField.addActionListener(submit);
        passwordField.addActionListener(submit);
    }

    private JComponent buildContent() {
        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(36, 40, 28, 40));

        JComponent logo = new LogoCircle(72);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(logo);
        content.add(Box.createVerticalStrut(18));

        JLabel title = centeredLabel("Telegram", 22f, Font.BOLD, TelegramColors.TEXT_PRIMARY);
        content.add(title);
        content.add(Box.createVerticalStrut(6));

        JLabel subtitle = centeredLabel("Sign in to continue", 13f, Font.PLAIN, TelegramColors.TEXT_SECONDARY);
        content.add(subtitle);
        content.add(Box.createVerticalStrut(28));

        content.add(formRow("Server", serverField));
        content.add(Box.createVerticalStrut(12));
        content.add(formRow("Username", usernameField));
        content.add(Box.createVerticalStrut(12));
        content.add(formRow("Password", passwordField));
        content.add(Box.createVerticalStrut(20));

        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        loginButton.setFont(loginButton.getFont().deriveFont(Font.BOLD, 14f));
        loginButton.setFocusPainted(false);
        loginButton.putClientProperty("JButton.buttonType", "default");
        content.add(loginButton);

        content.add(Box.createVerticalStrut(10));

        errorLabel.setForeground(new Color(0xE57373));
        errorLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        errorLabel.setFont(errorLabel.getFont().deriveFont(12f));
        content.add(errorLabel);

        content.add(Box.createVerticalGlue());

        JLabel hint = centeredLabel("Test users: alice / bob / charlie · password123",
                11f, Font.PLAIN, TelegramColors.TEXT_SECONDARY);
        content.add(hint);

        return content;
    }

    private JComponent formRow(String labelText, JTextField field) {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.Y_AXIS));
        row.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setForeground(TelegramColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(11f));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setFont(field.getFont().deriveFont(14f));
        field.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        row.add(label);
        row.add(Box.createVerticalStrut(4));
        row.add(field);
        return row;
    }

    private static JLabel centeredLabel(String text, float size, int style, Color color) {
        JLabel l = new JLabel(text);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        l.setForeground(color);
        l.setFont(l.getFont().deriveFont(style, size));
        return l;
    }

    private void updateButtonState() {
        boolean ok = !usernameField.getText().trim().isEmpty()
                && passwordField.getPassword().length > 0
                && parseHostPort(serverField.getText()) != null;
        loginButton.setEnabled(ok);
    }

    private void attemptLogin() {
        if (!loginButton.isEnabled()) return;

        String[] hostPort = parseHostPort(serverField.getText());
        if (hostPort == null) {
            showError("Server must look like host:port");
            return;
        }
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        setBusy(true);
        showError(" ");

        new SwingWorker<LoginOutcome, Void>() {
            @Override protected LoginOutcome doInBackground() {
                Messenger conn = new ServerConnection();
                try {
                    conn.connect(hostPort[0], Integer.parseInt(hostPort[1]), 5000);
                    Message reply = conn.login(username, password);
                    if (MessageType.LOGIN_RESULT.equals(reply.getType())
                            && Boolean.TRUE.equals(reply.getSuccess())) {
                        List<UserInfo> users = reply.getUsers() != null ? reply.getUsers() : Collections.emptyList();
                        return LoginOutcome.success(conn, users);
                    }
                    conn.close();
                    String error = reply.getText() != null ? reply.getText() : "Login refused";
                    return LoginOutcome.failure(error);
                } catch (IOException e) {
                    conn.close();
                    return LoginOutcome.failure("Cannot reach server: " + e.getMessage());
                } catch (Exception e) {
                    conn.close();
                    return LoginOutcome.failure(e.getMessage());
                }
            }

            @Override protected void done() {
                try {
                    LoginOutcome outcome = get();
                    setBusy(false);
                    if (outcome.success) {
                        SwingUtilities.invokeLater(() -> {
                            MainFrame main = new MainFrame(outcome.connection, outcome.roster);
                            main.setVisible(true);
                            dispose();
                        });
                    } else {
                        showError(outcome.errorText);
                    }
                } catch (Exception e) {
                    setBusy(false);
                    showError(e.getMessage());
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        loginButton.setText(busy ? "Connecting…" : "Sign In");
        loginButton.setEnabled(!busy);
        usernameField.setEnabled(!busy);
        passwordField.setEnabled(!busy);
        serverField.setEnabled(!busy);
    }

    private void showError(String text) {
        errorLabel.setText(text == null || text.isBlank() ? " " : text);
    }

    private static String[] parseHostPort(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        int idx = trimmed.lastIndexOf(':');
        if (idx <= 0 || idx == trimmed.length() - 1) return null;
        String host = trimmed.substring(0, idx);
        String portStr = trimmed.substring(idx + 1);
        try {
            int port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) return null;
            return new String[]{host, String.valueOf(port)};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Telegram-style paper-plane logo. */
    private static final class LogoCircle extends JComponent {
        private final int diameter;
        LogoCircle(int diameter) {
            this.diameter = diameter;
            setOpaque(false);
            Dimension d = new Dimension(diameter, diameter);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TelegramColors.ACCENT_BLUE);
            g2.fillOval(0, 0, diameter, diameter);
            g2.setColor(Color.WHITE);
            g2.setFont(getFont().deriveFont(Font.PLAIN, diameter * 0.55f));
            String s = "✈";
            java.awt.FontMetrics fm = g2.getFontMetrics();
            int tx = (diameter - fm.stringWidth(s)) / 2;
            int ty = (diameter - fm.getHeight()) / 2 + fm.getAscent() - 2;
            g2.drawString(s, tx, ty);
            g2.dispose();
        }
    }

    private static final class LoginOutcome {
        final boolean success;
        final Messenger connection;
        final List<UserInfo> roster;
        final String errorText;

        private LoginOutcome(boolean success, Messenger connection, List<UserInfo> roster, String errorText) {
            this.success = success;
            this.connection = connection;
            this.roster = roster;
            this.errorText = errorText;
        }

        static LoginOutcome success(Messenger c, List<UserInfo> roster) {
            return new LoginOutcome(true, c, roster, null);
        }

        static LoginOutcome failure(String reason) {
            return new LoginOutcome(false, null, null, reason);
        }
    }

    private static final class SimpleDocListener implements javax.swing.event.DocumentListener {
        private final Runnable callback;
        SimpleDocListener(Runnable callback) { this.callback = callback; }
        @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { callback.run(); }
        @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { callback.run(); }
        @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { callback.run(); }
    }
}
