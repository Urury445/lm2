package dev.lumen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

final class Compat {
    private Compat() {}

    private static boolean screenInit;
    private static Object screenOwner;
    private static Field screenField;
    private static Method screenMethod;

    private static Object getGui(Minecraft mc) {
        try {
            Field f = Minecraft.class.getDeclaredField("gui");
            f.setAccessible(true);
            return f.get(mc);
        } catch (Throwable t) { return null; }
    }

    private static boolean findIn(Object owner) {
        if (owner == null) return false;
        Class<?> k = owner.getClass();
        Field any = null;
        for (; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || !Screen.class.isAssignableFrom(f.getType())) continue;
                if (f.getName().equals("screen")) { bind(owner, f); return true; }
                if (any == null) any = f;
            }
        }
        if (any != null) { bind(owner, any); return true; }
        for (Method m : owner.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && Screen.class.isAssignableFrom(m.getReturnType())
                    && (m.getName().equals("screen") || m.getName().equals("getScreen"))) {
                screenOwner = owner; screenMethod = m; return true;
            }
        }
        return false;
    }

    private static void bind(Object owner, Field f) {
        f.setAccessible(true);
        screenOwner = owner; screenField = f;
    }

    static boolean hasScreen(Minecraft mc) {
        try {
            if (!screenInit) {
                screenInit = true;
                if (!findIn(mc)) findIn(getGui(mc));
            }
            if (screenField != null) return screenField.get(screenOwner) != null;
            if (screenMethod != null) return screenMethod.invoke(screenOwner) != null;
        } catch (Throwable ignored) { }
        return false;
    }

    private static boolean swingInit;
    private static Method swingMethod;
    private static Object swingAnim;

    static void swing(LocalPlayer p) {
        try {
            if (!swingInit) {
                swingInit = true;
                for (Method m : p.getClass().getMethods()) {
                    Class<?>[] t = m.getParameterTypes();
                    if (m.getName().equals("swing") && t.length == 3 && t[0] == InteractionHand.class) {
                        swingMethod = m;
                        for (Field f : t[1].getFields())
                            if (Modifier.isStatic(f.getModifiers()) && f.getType() == t[1]) { swingAnim = f.get(null); break; }
                        break;
                    }
                }
            }
            if (swingMethod != null && swingAnim != null) swingMethod.invoke(p, InteractionHand.MAIN_HAND, swingAnim, false);
        } catch (Throwable ignored) { }
    }

    static void message(Minecraft mc, String text) {
        Component c = Component.literal(text);
        try {
            Object gui = getGui(mc);
            if (gui != null) {
                for (Method m : gui.getClass().getMethods()) {
                    Class<?>[] t = m.getParameterTypes();
                    if (m.getName().equals("setOverlayMessage") && t.length == 2 && t[0].isAssignableFrom(c.getClass())) {
                        m.invoke(gui, c, false);
                        return;
                    }
                }
            }
            for (Method m : mc.player.getClass().getMethods()) {
                Class<?>[] t = m.getParameterTypes();
                if (m.getName().equals("sendSystemMessage") && t.length == 1 && t[0].isAssignableFrom(c.getClass())) {
                    m.invoke(mc.player, c);
                    return;
                }
            }
        } catch (Throwable ignored) { }
    }
}
