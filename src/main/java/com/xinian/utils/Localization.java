package com.xinian.utils;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;

/**
 * Utility class for handling localization (i18n) of messages.
 * All user-facing strings should be defined as translation keys in lang files
 * and accessed through this class.
 */
public class Localization {

    // Private constructor to prevent instantiation
    private Localization() {}

    /**
     * Creates a translatable component for a given translation key.
     * @param key The translation key (e.g., "iridium.command.home.success").
     * @return A Component that will be translated by the client.
     */
    public static Component getComponent(String key) {
        return Component.translatable(key);
    }

    /**
     * Creates a translatable component for a given translation key with arguments.
     * @param key The translation key.
     * @param args Arguments to be inserted into the translated string.
     * @return A Component that will be translated by the client with arguments.
     */
    public static Component getComponent(String key, Object... args) {
        return Component.translatable(key, args);
    }

    /**
     * Creates a translatable component for a given translation key with a specific color.
     * @param key The translation key.
     * @param color The ChatFormatting color to apply.
     * @return A Component that will be translated by the client with the specified color.
     */
    public static MutableComponent getComponent(String key, ChatFormatting color) {
        return Component.translatable(key).withStyle(color);
    }

    /**
     * Creates a translatable component for a given translation key with arguments and a specific color.
     * @param key The translation key.
     * @param color The ChatFormatting color to apply.
     * @param args Arguments to be inserted into the translated string.
     * @return A Component that will be translated by the client with arguments and the specified color.
     */
    public static MutableComponent getComponent(String key, ChatFormatting color, Object... args) {
        return Component.translatable(key, args).withStyle(color);
    }
}
