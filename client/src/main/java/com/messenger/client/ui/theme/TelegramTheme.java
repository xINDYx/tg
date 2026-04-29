package com.messenger.client.ui.theme;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.UIManager;
import java.awt.Font;

/**
 * Applies FlatLaf dark and overrides keys with our Telegram palette.
 * Call once before constructing any Swing component.
 */
public final class TelegramTheme {

    private TelegramTheme() {}

    public static void install() {
        try {
            // Pre-install tweaks (FlatLaf reads these as defaults).
            System.setProperty("flatlaf.useWindowDecorations", "true");
            System.setProperty("flatlaf.menuBarEmbedded", "false");

            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
            UIManager.put("ScrollBar.track", TelegramColors.BG_MAIN);
            UIManager.put("ScrollBar.thumb", new java.awt.Color(0x2A3744));

            FlatDarkLaf.setup();

            UIManager.put("Panel.background", TelegramColors.BG_MAIN);
            UIManager.put("OptionPane.background", TelegramColors.BG_SIDEBAR);
            UIManager.put("OptionPane.messageForeground", TelegramColors.TEXT_PRIMARY);

            UIManager.put("TextField.background", TelegramColors.BG_INPUT_FIELD);
            UIManager.put("TextField.foreground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("TextField.caretForeground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("TextField.placeholderForeground", TelegramColors.TEXT_PLACEHOLDER);
            UIManager.put("TextField.borderColor", TelegramColors.BG_INPUT_FIELD);
            UIManager.put("TextField.focusedBorderColor", TelegramColors.ACCENT_BLUE);

            UIManager.put("PasswordField.background", TelegramColors.BG_INPUT_FIELD);
            UIManager.put("PasswordField.foreground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("PasswordField.caretForeground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("PasswordField.placeholderForeground", TelegramColors.TEXT_PLACEHOLDER);
            UIManager.put("PasswordField.borderColor", TelegramColors.BG_INPUT_FIELD);
            UIManager.put("PasswordField.focusedBorderColor", TelegramColors.ACCENT_BLUE);

            UIManager.put("Button.background", TelegramColors.ACCENT_BLUE);
            UIManager.put("Button.foreground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("Button.hoverBackground", TelegramColors.ACCENT_BLUE_HOV);
            UIManager.put("Button.pressedBackground", TelegramColors.ACCENT_BLUE_HOV);
            UIManager.put("Button.focusedBackground", TelegramColors.ACCENT_BLUE);
            UIManager.put("Button.default.background", TelegramColors.ACCENT_BLUE);
            UIManager.put("Button.default.hoverBackground", TelegramColors.ACCENT_BLUE_HOV);
            UIManager.put("Button.default.foreground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("Button.borderColor", TelegramColors.ACCENT_BLUE);
            UIManager.put("Button.focusedBorderColor", TelegramColors.ACCENT_BLUE);
            UIManager.put("Button.default.borderColor", TelegramColors.ACCENT_BLUE);

            UIManager.put("Label.foreground", TelegramColors.TEXT_PRIMARY);
            UIManager.put("ToolTip.background", TelegramColors.BG_INPUT_FIELD);
            UIManager.put("ToolTip.foreground", TelegramColors.TEXT_PRIMARY);

            // Default UI font — keep system default size, Segoe UI on Windows is fine.
            Font defaultFont = UIManager.getFont("defaultFont");
            if (defaultFont != null) {
                UIManager.put("defaultFont", defaultFont.deriveFont(13f));
            }
        } catch (Exception e) {
            throw new RuntimeException("Could not install Telegram theme", e);
        }
    }
}
