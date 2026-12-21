package dev.lumen;

import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.*;

public class LumenScreen extends Screen {
    private final Screen parent;
    private final LumenConfig c = LumenConfig.get();
    private EditBox friendBox;
    private Button modeButton;

    public LumenScreen(Screen parent) {
        super(Component.literal("Lumen Utils"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 150, lx = width / 2 - 155, rx = width / 2 + 5, step = 22, y0 = 36;

        addRenderableWidget(new StringWidget(width / 2 - 100, 14, 200, 14, title, font));

        int y = y0;
        modeButton = addRenderableWidget(Button.builder(Component.literal("Режим: " + c.mode.label), b -> {
            c.mode = c.mode.next();
            c.mode.apply(c);
            rebuildWidgets();
        }).bounds(lx, y, w, 20).build());
        y += step;
        toggle(lx, y, w, "Assist", () -> c.enabled, v -> c.enabled = v, false); y += step;
        slider(lx, y, w, "Дальность", 1.0, 6.0, c.range, false, v -> c.range = round1(v)); y += step;
        slider(lx, y, w, "FOV", 30, 360, c.fov, true, v -> c.fov = v.intValue()); y += step;
        slider(lx, y, w, "Кулдаун удара", 0.0, 1.0, c.cooldown, false, v -> c.cooldown = round2(v)); y += step;
        slider(lx, y, w, "Скорость наводки", 1, 180, c.rotSpeed, true, v -> c.rotSpeed = v.intValue()); y += step;
        toggle(lx, y, w, "Наводка", () -> c.rotate, v -> c.rotate = v, true); y += step;
        toggle(lx, y, w, "Дрожание прицела", () -> c.jitter, v -> c.jitter = v, true);

        y = y0;
        slider(rx, y, w, "Макс. целей", 1, 8, c.maxTargets, true, v -> c.maxTargets = v.intValue()); y += step;
        slider(rx, y, w, "Рандом задержка (тики)", 0, 10, c.randomDelay, true, v -> c.randomDelay = v.intValue()); y += step;
        toggle(rx, y, w, "Через стены", () -> c.throughWalls, v -> c.throughWalls = v, true); y += step;
        toggle(rx, y, w, "Игроки", () -> c.players, v -> c.players = v, false); y += step;
        toggle(rx, y, w, "Враждебные мобы", () -> c.hostiles, v -> c.hostiles = v, false); y += step;
        toggle(rx, y, w, "Животные", () -> c.animals, v -> c.animals = v, false); y += step;
        toggle(rx, y, w, "Невидимые", () -> c.invisible, v -> c.invisible = v, false); y += step;
        addRenderableWidget(Button.builder(Component.literal("Приоритет: " + c.priority), b -> {
            c.priority = LumenConfig.Priority.values()[(c.priority.ordinal() + 1) % LumenConfig.Priority.values().length];
            b.setMessage(Component.literal("Приоритет: " + c.priority));
        }).bounds(rx, y, w, 20).build());
        y += step;

        friendBox = addRenderableWidget(new EditBox(font, rx, y, 100, 20, Component.literal("Ник")));
        friendBox.setMaxLength(16);
        friendBox.setHint(Component.literal("Ник друга"));
        addRenderableWidget(Button.builder(Component.literal("+/−"), b -> {
            String n = friendBox.getValue().trim();
            if (n.isEmpty()) return;
            if (c.isFriend(n)) c.friends.removeIf(f -> f.equalsIgnoreCase(n)); else c.friends.add(n);
            friendBox.setValue("");
        }).bounds(rx + 104, y, 46, 20).build());

        int by = Math.max(y + step + 4, height - 28);
        addRenderableWidget(Button.builder(Component.literal("Сообщения: " + (c.messages ? "ON" : "OFF")), b -> {
            c.messages = !c.messages;
            b.setMessage(Component.literal("Сообщения: " + (c.messages ? "ON" : "OFF")));
        }).bounds(lx, by, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(rx, by, w, 20).build());
    }

    private void toggle(int x, int y, int w, String name, BooleanSupplier get, Consumer<Boolean> set, boolean custom) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
            boolean v = !get.getAsBoolean();
            set.accept(v);
            if (custom) markCustom();
            b.setMessage(label(name, v));
        }).bounds(x, y, w, 20).build());
    }

    private static Component label(String n, boolean v) {
        return Component.literal(n + ": " + (v ? "§aON" : "§cOFF"));
    }

    private void slider(int x, int y, int w, String name, double min, double max, double cur,
                        boolean integer, Consumer<Double> set) {
        addRenderableWidget(new Slider(x, y, w, name, min, max, cur, integer, v -> { set.accept(v); markCustom(); }));
    }

    private void markCustom() {
        if (c.mode != Mode.CUSTOM) {
            c.mode = Mode.CUSTOM;
            if (modeButton != null) modeButton.setMessage(Component.literal("Режим: " + c.mode.label));
        }
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    @Override
    public void onClose() {
        LumenConfig.save();
        minecraft.setScreenAndShow(parent);
    }

    private static class Slider extends AbstractSliderButton {
        private final String name;
        private final double min, max;
        private final boolean integer;
        private final Consumer<Double> setter;

        Slider(int x, int y, int w, String name, double min, double max, double cur, boolean integer, Consumer<Double> setter) {
            super(x, y, w, 20, Component.empty(), (cur - min) / (max - min));
            this.name = name; this.min = min; this.max = max; this.integer = integer; this.setter = setter;
            updateMessage();
        }

        private double val() {
            double v = min + (max - min) * this.value;
            return integer ? Math.round(v) : v;
        }

        @Override protected void updateMessage() {
            if (name == null) return;
            double v = val();
            setMessage(Component.literal(name + ": " + (integer ? String.valueOf((long) v) : String.format("%.2f", v))));
        }

        @Override protected void applyValue() { setter.accept(val()); }
    }
}
