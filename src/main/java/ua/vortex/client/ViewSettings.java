package ua.vortex.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public enum ViewSettings {
    GLOW(0, 0, 1), RANGE(32, 8, 96),
    MAIN_X(0,-40,40), MAIN_Y(0,-40,40), MAIN_Z(0,-40,40),
    OFF_X(0,-40,40), OFF_Y(0,-40,40), OFF_Z(0,-40,40),
    SCALE(100,25,200),
    HUD(1,0,1),
    BRAND(1,0,1),
    FPS_COUNT(1,0,1),
    PING(1,0,1),
    COORDS(0,0,1),
    HEADING(0,0,1),
    CLOCK(0,0,1),
    KEYS(0,0,1),
    HEALTH(0,0,1),
    FOOD(0,0,1),
    WEAR(0,0,1),
    STACK(0,0,1),
    POSITION(0,0,3),
    ACCENT(0,0,5),
    OPACITY(75,0,100),
    PADDING(6,2,20),
    DENSE(0,0,1), FX(1,0,1),
    AURA(0,0,1),
    CPS(6,1,20),
    DIST(3,1,6),
    MULTI(0,0,1),
    VELOCITY(0,0,100),
    BLAST(0,0,100),
    SPEED(0,0,1),
    BOOST(50,10,200),
    FLY(0,0,1),
    LIFT(5,2,12),
    REACH(0,0,1),
    EXTEND(1,1,3),
    CRITS(0,0,1),
    MONSTERS(0,0,1),
    CHAMS(0,0,1),
    TRIGGER(0,0,1),
    POWER(0,0,1),
    RAPID(0,0,1),
    SHIELD(0,0,1),
    NOFALL(0,0,1),
    HIGHJUMP(0,0,1),
    STEP(0,0,1),
    GRAVITY(0,0,1),
    SWIM(0,0,1),
    MINE(0,0,1),
    BUILD(0,0,1),
    FIRE(0,0,1),
    BREATH(0,0,1),
    HEAL(0,0,1),
    FEED(0,0,1),
    BPS(0,0,1),
    ARMOR(0,0,1),
    XP(0,0,1),
    AIR(0,0,1),
    ABSORB(0,0,1),
    DIM(0,0,1),
    CHUNK(0,0,1),
    ANGLE(0,0,1),
    TARGET(0,0,1),
    BLOCK(0,0,1),
    DISTANCE(0,0,1),
    EFFECTS(0,0,1),
    OFFHAND(0,0,1),
    DAMAGE(0,0,1),
    SPRINT(0,0,1),
    CLOCKGAME(0,0,1),
    PLAYERS(0,0,1),
    CROSS(0,0,1),
    SIZE_CROSS(4,2,8),
    GAP(2,0,6),
    DOT(0,0,1),
    WARN(0,0,1),
    BORDER(1,0,1),
    TEXTSHADOW(1,0,1),
    TRAIL(0,0,1),
    ZOOM(0,0,1),
    ZOOMFOV(25,10,40),
    SEPARATOR(0,0,1),
    ARMORWEAR(0,0,1),
    ARROWS(0,0,1), SPEED_MODE(0,0,2), CRIT_MODE(0,0,2), ESP_MODE(0,0,2);

    boolean on() { return value != 0; }

    private final int min, max, initial;
    private volatile int value;

    ViewSettings(int initial, int min, int max) {
        this.initial = value = initial;
        this.min = min;
        this.max = max;
    }

    public int get() { return value; }
    public float factor() { return value / 100f; }
    void set(int value) { this.value = Math.clamp(value, min, max); }
    void reset() { value = initial; }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("vortex-view.properties");
    }

    static void load() {
        if (!Files.exists(path())) return;
        Properties props = new Properties();
        try (var in = Files.newInputStream(path())) {
            props.load(in);
            for (var key : values()) {
                try { key.set(Integer.parseInt(props.getProperty(key.name()))); }
                catch (NumberFormatException ignored) { key.reset(); }
            }
        } catch (IOException | IllegalArgumentException e) {
            System.getLogger("Vortex").log(System.Logger.Level.WARNING, "Cannot load view settings", e);
        }
    }

    static void save() {
        Properties props = new Properties();
        for (var key : values()) props.setProperty(key.name(), Integer.toString(key.get()));
        try (var out = Files.newOutputStream(path())) {
            props.store(out, "Vortex view");
        } catch (IOException e) {
            System.getLogger("Vortex").log(System.Logger.Level.WARNING, "Cannot save view settings", e);
        }
    }
}
