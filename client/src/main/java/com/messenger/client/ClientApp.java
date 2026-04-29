package com.messenger.client;

import com.messenger.client.ui.LoginFrame;
import com.messenger.client.ui.theme.TelegramColors;
import com.messenger.client.ui.theme.TelegramTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ClientApp {

    /** Re-entrancy guard: avoid spawning more dialogs if showing one itself throws. */
    private static final AtomicBoolean reporting = new AtomicBoolean();

    public static void main(String[] args) {
        // Crisp text on Windows scaled displays.
        System.setProperty("awt.useSystemAAFontSettings", "lcd");
        System.setProperty("swing.aatext", "true");
        System.setProperty("sun.java2d.uiScale.enabled", "true");

        // Surface every uncaught exception (including those thrown on the EDT).
        // Without this, Swing routes them silently to System.err and the UI looks
        // "stuck" with no visible diagnostic.
        Thread.setDefaultUncaughtExceptionHandler(ClientApp::reportUncaught);

        SwingUtilities.invokeLater(() -> {
            try {
                TelegramTheme.install();
            } catch (Exception e) {
                System.err.println("Could not apply theme, falling back to system L&F");
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {}
            }
            new LoginFrame().setVisible(true);
        });
    }

    private static void reportUncaught(Thread thread, Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String trace = sw.toString();

        System.err.println("Uncaught exception in " + thread.getName());
        t.printStackTrace();

        // Always copy to the system clipboard so the trace is grabbable even if
        // the user closes the dialog before reading it.
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(trace), null);
        } catch (Throwable ignored) {}

        if (!reporting.compareAndSet(false, true)) return;
        SwingUtilities.invokeLater(() -> {
            try {
                showErrorDialog(thread, trace);
            } finally {
                reporting.set(false);
            }
        });
    }

    private static void showErrorDialog(Thread thread, String trace) {
        JTextArea text = new JTextArea(trace);
        text.setEditable(false);
        text.setLineWrap(false);
        text.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        text.setCaretPosition(0);
        text.setBackground(TelegramColors.BG_INPUT_FIELD);
        text.setForeground(TelegramColors.TEXT_PRIMARY);
        text.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(text);
        scroll.setPreferredSize(new Dimension(760, 380));
        scroll.setBorder(BorderFactory.createLineBorder(TelegramColors.DIVIDER));

        JLabel header = new JLabel("Uncaught exception on '" + thread.getName()
                + "'.  Trace already copied to clipboard — paste with Ctrl+V.");
        header.setForeground(TelegramColors.TEXT_PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(0, 4, 8, 4));

        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(TelegramColors.BG_SIDEBAR);
        content.add(header, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(null, content, "Internal error", JOptionPane.ERROR_MESSAGE);
    }
}
