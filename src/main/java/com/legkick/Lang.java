package com.legkick;

import net.minecraft.client.Minecraft;

/** подписи меню: русский для ru/uk/be/kk, иначе английский */
public class Lang {
    public static String t(String ru, String en) {
        String code = Minecraft.getInstance().getLanguageManager().getSelected();
        return code.startsWith("ru") || code.startsWith("uk") || code.startsWith("be") || code.startsWith("kk") ? ru : en;
    }
}
