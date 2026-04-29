package com.messenger.client.ui.theme;

import java.awt.Color;

/**
 * Palette extracted from Telegram Desktop's "Night" theme.
 * Kept as a flat constants holder so it's trivially used from any UI class.
 */
public final class TelegramColors {

    private TelegramColors() {}

    /* Surfaces */
    public static final Color BG_MAIN          = new Color(0x0E1621);
    public static final Color BG_SIDEBAR       = new Color(0x17212B);
    public static final Color BG_HEADER        = new Color(0x17212B);
    public static final Color BG_INPUT_BAR     = new Color(0x17212B);
    public static final Color BG_INPUT_FIELD   = new Color(0x242F3D);
    public static final Color BG_HOVER         = new Color(0x202B36);
    public static final Color BG_SELECTED      = new Color(0x2B5278);
    public static final Color DIVIDER          = new Color(0x101921);

    /* Bubbles */
    public static final Color BUBBLE_OWN       = new Color(0x2B5278);
    public static final Color BUBBLE_OTHER     = new Color(0x182533);

    /* Text */
    public static final Color TEXT_PRIMARY     = new Color(0xFFFFFF);
    public static final Color TEXT_SECONDARY   = new Color(0x6F848C);
    public static final Color TEXT_TIME_OWN    = new Color(0xA9C1DD);
    public static final Color TEXT_TIME_OTHER  = new Color(0x6F848C);
    public static final Color TEXT_PLACEHOLDER = new Color(0x6F848C);

    /* Accents */
    public static final Color ACCENT_BLUE      = new Color(0x5288C1);
    public static final Color ACCENT_BLUE_HOV  = new Color(0x6AB7FF);
    public static final Color ONLINE_DOT       = new Color(0x0AC630);

    /**
     * Stable, pleasant avatar background per username — matches Telegram's
     * approach of cycling through a small palette by hash.
     */
    private static final Color[] AVATAR_PALETTE = {
            new Color(0xE17076),
            new Color(0xEDA86C),
            new Color(0xA695E7),
            new Color(0x7BC862),
            new Color(0x65AADD),
            new Color(0xEE7AAE),
            new Color(0x6EC9CB),
            new Color(0xFAA774),
    };

    public static Color avatarFor(String username) {
        if (username == null || username.isEmpty()) {
            return AVATAR_PALETTE[0];
        }
        int hash = 0;
        for (int i = 0; i < username.length(); i++) {
            hash = 31 * hash + username.charAt(i);
        }
        return AVATAR_PALETTE[Math.floorMod(hash, AVATAR_PALETTE.length)];
    }
}
