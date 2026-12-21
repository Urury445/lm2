package dev.lumen;

public enum Mode {
    LEGIT("Legit"), SEMI("Semi-Rage"), RAGE("Rage"), CUSTOM("Custom");

    public final String label;
    Mode(String label) { this.label = label; }

    public Mode next() { return values()[(ordinal() + 1) % values().length]; }

    public void apply(LumenConfig c) {
        switch (this) {
            case LEGIT -> {
                c.range = 3.0; c.fov = 90; c.cooldown = 0.95; c.rotSpeed = 18;
                c.rotate = true; c.maxTargets = 1; c.throughWalls = false; c.randomDelay = 2; c.jitter = true;
            }
            case SEMI -> {
                c.range = 4.2; c.fov = 200; c.cooldown = 0.90; c.rotSpeed = 60;
                c.rotate = true; c.maxTargets = 1; c.throughWalls = false; c.randomDelay = 1; c.jitter = true;
            }
            case RAGE -> {
                c.range = 6.0; c.fov = 360; c.cooldown = 0.0; c.rotSpeed = 180;
                c.rotate = true; c.maxTargets = 4; c.throughWalls = true; c.randomDelay = 0; c.jitter = false;
            }
            case CUSTOM -> { }
        }
    }
}
