package dev.lumen;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class LumenUtils implements ClientModInitializer {
    private static KeyMapping toggleKey, menuKey, modeKey;

    @Override
    public void onInitializeClient() {
        LumenConfig.load();
        toggleKey = reg("toggle", 82);
        menuKey = reg("menu", 344);
        modeKey = reg("mode", 86);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggleKey.consumeClick()) {
                LumenConfig c = LumenConfig.get();
                c.enabled = !c.enabled;
                LumenConfig.save();
                msg(mc, "Assist: " + (c.enabled ? "§aON" : "§cOFF"));
            }
            while (modeKey.consumeClick()) {
                LumenConfig c = LumenConfig.get();
                Mode m = c.mode.next();
                c.mode = m; m.apply(c);
                LumenConfig.save();
                msg(mc, "Режим: §b" + m.label);
            }
            while (menuKey.consumeClick()) {
                if (!Compat.hasScreen(mc)) mc.setScreenAndShow(new LumenScreen(null));
            }
            Combat.tick(mc);
        });
    }

    private static KeyMapping reg(String id, int key) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.lumenutils." + id, key, KeyMapping.Category.MISC));
    }

    static void msg(Minecraft mc, String text) {
        if (mc.player != null && LumenConfig.get().messages) Compat.message(mc, text);
    }
}
