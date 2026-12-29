package ua.vortex.client;

import java.util.*;
import java.util.function.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;

final class Features {
    static final String[] TABS = {"all","fps","view","visual","control","chat","audio","interface","practice"};
    private static final List<Boolean> BOOL = List.of(false,true);
    private static final List<Double> PERCENT = List.of(0.,.1,.2,.3,.4,.5,.6,.7,.8,.9,1.);
    private static final Map<Object,Runnable> undo = new LinkedHashMap<>();
    final List<Entry> entries = new ArrayList<>();
    boolean dirty;

    static String tr(String id) {
        return Component.translatable("vortex_client." + id).getString();
    }

    record Entry(int group, String id, String aliases, Supplier<String> value, IntConsumer change,
                 List<String> modes, boolean toggle, boolean slider) {
        Entry(int group, String id, String aliases, Supplier<String> value, IntConsumer action) {
            this(group,id,aliases,value,action,List.of(),false,false);
        }
        int index() { return modes.indexOf(value.get()); }
        void select(int i) { change.accept(i); }
        boolean matches(int tab, String query) {
            if (query.isBlank()) return tab == 0 || group == tab;
            String keywords = switch (id) {
                case "GLOW", "RANGE" -> " esp highlight \u043f\u0456\u0434\u0441\u0432\u0456\u0447\u0443\u0432\u0430\u043d\u043d\u044f";
                case "SCALE" -> " size zoom \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u0438";
                default -> "";
            };
            String text = (group==7 ? "hud interface " : "") + aliases+" "+id+" "+tr(id)+" "+tr(TABS[group])+keywords;
            return text.toLowerCase(Locale.ROOT).contains(query.strip().toLowerCase(Locale.ROOT));
        }
    }

    private static <T> void set(OptionInstance<T> opt, T next) {
        T old = opt.get();
        if (Objects.equals(next, old)) return;
        undo.putIfAbsent(opt, () -> opt.set(old));
        opt.set(next);
    }

    private static void set(ViewSettings key, int next) {
        int old = key.get();
        undo.putIfAbsent(key, () -> key.set(old));
        key.set(next);
    }

    private static String format(Object value) {
        if (value instanceof Boolean b) return tr(b ? "ON" : "OFF");
        if (value instanceof Enum<?> e) return tr(e.name());
        if (value instanceof Double d) return Math.round(d*100)+"%";
        return value.toString();
    }

    private <T> void option(int group, String id, String aliases, OptionInstance<T> opt, List<T> choices) {
        entries.add(new Entry(group,id,aliases,() -> format(opt.get()),
                i -> set(opt,choices.get(i)),choices.stream().map(Features::format).toList(),
                choices == BOOL,choices.getFirst() instanceof Number));
    }

    private void view(int group, String id, String aliases, ViewSettings key, List<Integer> choices) {
        boolean toggle = choices.size()==2;
        Function<Integer,String> label = n -> switch (key) {
            case SPEED_MODE -> List.of("Always","Sprint","Ground").get(n);
            case CRIT_MODE -> List.of("Fall","Jump","Smart").get(n);
            case ESP_MODE -> List.of("Outline","Visible","Low HP").get(n);
            case POSITION -> tr(List.of("TL","TR","BL","BR").get(n));
            case ACCENT -> tr(List.of("neon","purple","mint","rose","amber","blue").get(n));
            case SCALE, OPACITY, VELOCITY, BLAST, BOOST -> n+"%";
            default -> toggle ? format(n!=0) : n.toString();
        };
        entries.add(new Entry(group,id,aliases,() -> label.apply(key.get()),
                i -> set(key,choices.get(i)),choices.stream().map(label).toList(),toggle,
                !toggle && key!=ViewSettings.POSITION && key!=ViewSettings.ACCENT && !id.endsWith("_MODE")));
    }

    Features(Options o) {
        view(8,"SPEED_MODE","speed mode",ViewSettings.SPEED_MODE,List.of(0,1,2));
        view(8,"CRIT_MODE","criticals mode",ViewSettings.CRIT_MODE,List.of(0,1,2));
        view(8,"ESP_MODE","esp mode",ViewSettings.ESP_MODE,List.of(0,1,2));
        view(8,"AURA","KillAura KillAura",ViewSettings.AURA,List.of(0,1));
        view(8,"CPS","\u0423\u0434\u0430\u0440\u0456\u0432/\u0441 CPS",ViewSettings.CPS,List.of(1,2,3,4,5,6,7,8,9,10,12,14,16,18,20));
        view(8,"DIST","\u0420\u0430\u0434\u0456\u0443\u0441 \u0430\u0443\u0440\u0438 Aura range",ViewSettings.DIST,List.of(1,2,3,4,5,6));
        view(8,"MULTI","\u041a\u0456\u043b\u044c\u043a\u0430 \u0446\u0456\u043b\u0435\u0439 Multi-target",ViewSettings.MULTI,List.of(0,1));
        view(8,"VELOCITY","Velocity Velocity",ViewSettings.VELOCITY,List.of(0,10,20,30,40,50,60,70,80,90,100));
        view(8,"BLAST","\u0412\u0438\u0431\u0443\u0445\u0438 Blast resist",ViewSettings.BLAST,List.of(0,25,50,75,100));
        view(8,"SPEED","Speed Speed",ViewSettings.SPEED,List.of(0,1));
        view(8,"BOOST","\u0411\u043e\u043d\u0443\u0441 \u0431\u0456\u0433\u0443 Speed bonus",ViewSettings.BOOST,List.of(10,20,30,40,50,75,100,125,150,200));
        view(8,"FLY","Fly Fly",ViewSettings.FLY,List.of(0,1));
        view(8,"LIFT","\u041f\u0456\u0434\u0439\u043e\u043c Lift",ViewSettings.LIFT,List.of(2,3,4,5,6,8,10,12));
        view(8,"REACH","Reach Reach",ViewSettings.REACH,List.of(0,1));
        view(8,"EXTEND","\u0414\u043e\u0434\u0430\u0442\u0438 \u0431\u043b\u043e\u043a\u0456\u0432 Extra reach",ViewSettings.EXTEND,List.of(1,2,3));
        view(8,"CRITS","Criticals Criticals",ViewSettings.CRITS,List.of(0,1));
        view(8,"MONSTERS","ESP ESP",ViewSettings.MONSTERS,List.of(0,1));
        view(8,"CHAMS","Chams Chams",ViewSettings.CHAMS,List.of(0,1));
        view(8,"TRIGGER","Trigger Trigger",ViewSettings.TRIGGER,List.of(0,1));
        view(8,"POWER","\u0421\u0438\u043b\u0430 Strength",ViewSettings.POWER,List.of(0,1));
        view(8,"RAPID","\u0428\u0432\u0438\u0434\u043a\u0430 \u0430\u0442\u0430\u043a\u0430 Rapid attack",ViewSettings.RAPID,List.of(0,1));
        view(8,"SHIELD","\u0417\u0430\u0445\u0438\u0441\u0442 Armor boost",ViewSettings.SHIELD,List.of(0,1));
        view(8,"NOFALL","NoFall NoFall",ViewSettings.NOFALL,List.of(0,1));
        view(8,"HIGHJUMP","\u0421\u0442\u0440\u0438\u0431\u043e\u043a High jump",ViewSettings.HIGHJUMP,List.of(0,1));
        view(8,"STEP","\u041a\u0440\u043e\u043a Step",ViewSettings.STEP,List.of(0,1));
        view(8,"GRAVITY","\u041c\u0430\u043b\u0430 \u0433\u0440\u0430\u0432\u0456\u0442\u0430\u0446\u0456\u044f Low gravity",ViewSettings.GRAVITY,List.of(0,1));
        view(8,"SWIM","\u041f\u043b\u0430\u0432\u0430\u043d\u043d\u044f Swim",ViewSettings.SWIM,List.of(0,1));
        view(8,"MINE","\u0428\u0432\u0438\u0434\u043a\u0435 \u043a\u043e\u043f\u0430\u043d\u043d\u044f Fast mine",ViewSettings.MINE,List.of(0,1));
        view(8,"BUILD","\u0411\u0443\u0434\u0456\u0432\u043d\u0438\u0446\u0442\u0432\u043e Build reach",ViewSettings.BUILD,List.of(0,1));
        view(8,"FIRE","\u0412\u043e\u0433\u043d\u0435\u0441\u0442\u0456\u0439\u043a\u0456\u0441\u0442\u044c Short burn",ViewSettings.FIRE,List.of(0,1));
        view(8,"BREATH","\u041a\u0438\u0441\u0435\u043d\u044c Oxygen",ViewSettings.BREATH,List.of(0,1));
        view(8,"HEAL","\u0410\u0432\u0442\u043e\u043b\u0456\u043a\u0443\u0432\u0430\u043d\u043d\u044f Auto heal",ViewSettings.HEAL,List.of(0,1));
        view(8,"FEED","\u0411\u0435\u0437 \u0433\u043e\u043b\u043e\u0434\u0443 Auto feed",ViewSettings.FEED,List.of(0,1));
        view(7,"BPS","\u0428\u0432\u0438\u0434\u043a\u0456\u0441\u0442\u044c BPS",ViewSettings.BPS,List.of(0,1));
        view(7,"ARMOR","\u0411\u0440\u043e\u043d\u044f Armor",ViewSettings.ARMOR,List.of(0,1));
        view(7,"XP","\u0414\u043e\u0441\u0432\u0456\u0434 Experience",ViewSettings.XP,List.of(0,1));
        view(7,"AIR","\u041f\u043e\u0432\u0456\u0442\u0440\u044f Air",ViewSettings.AIR,List.of(0,1));
        view(7,"ABSORB","\u041f\u043e\u0433\u043b\u0438\u043d\u0430\u043d\u043d\u044f Absorption",ViewSettings.ABSORB,List.of(0,1));
        view(7,"DIM","\u0412\u0438\u043c\u0456\u0440 Dimension",ViewSettings.DIM,List.of(0,1));
        view(7,"CHUNK","\u0427\u0430\u043d\u043a Chunk",ViewSettings.CHUNK,List.of(0,1));
        view(7,"ANGLE","\u041a\u0443\u0442 \u043a\u0430\u043c\u0435\u0440\u0438 Pitch",ViewSettings.ANGLE,List.of(0,1));
        view(7,"TARGET","\u0426\u0456\u043b\u044c Target HUD",ViewSettings.TARGET,List.of(0,1));
        view(7,"BLOCK","\u0411\u043b\u043e\u043a Block HUD",ViewSettings.BLOCK,List.of(0,1));
        view(7,"DISTANCE","\u0412\u0456\u0434\u0441\u0442\u0430\u043d\u044c Distance",ViewSettings.DISTANCE,List.of(0,1));
        view(7,"EFFECTS","\u0415\u0444\u0435\u043a\u0442\u0438 Effects",ViewSettings.EFFECTS,List.of(0,1));
        view(7,"OFFHAND","\u0414\u0440\u0443\u0433\u0430 \u0440\u0443\u043a\u0430 Offhand",ViewSettings.OFFHAND,List.of(0,1));
        view(7,"DAMAGE","\u0417\u0430\u0440\u044f\u0434 \u0443\u0434\u0430\u0440\u0443 Attack charge",ViewSettings.DAMAGE,List.of(0,1));
        view(7,"SPRINT","\u0421\u0442\u0430\u043d \u0440\u0443\u0445\u0443 Movement state",ViewSettings.SPRINT,List.of(0,1));
        view(7,"CLOCKGAME","\u0427\u0430\u0441 \u0441\u0435\u0441\u0456\u0457 Session time",ViewSettings.CLOCKGAME,List.of(0,1));
        view(7,"PLAYERS","\u041e\u043d\u043b\u0430\u0439\u043d Online",ViewSettings.PLAYERS,List.of(0,1));
        view(7,"CROSS","\u041f\u0440\u0438\u0446\u0456\u043b Crosshair",ViewSettings.CROSS,List.of(0,1));
        view(7,"SIZE_CROSS","\u0414\u043e\u0432\u0436\u0438\u043d\u0430 Cross size",ViewSettings.SIZE_CROSS,List.of(2,3,4,5,6,7,8));
        view(7,"GAP","\u041f\u0440\u043e\u043c\u0456\u0436\u043e\u043a Cross gap",ViewSettings.GAP,List.of(0,1,2,3,4,5,6));
        view(7,"DOT","\u041a\u0440\u0430\u043f\u043a\u0430 Center dot",ViewSettings.DOT,List.of(0,1));
        view(7,"WARN","\u041c\u0430\u043b\u043e HP Low HP",ViewSettings.WARN,List.of(0,1));
        view(7,"BORDER","\u0421\u043c\u0443\u0436\u043a\u0430 HUD HUD stripe",ViewSettings.BORDER,List.of(0,1));
        view(7,"TEXTSHADOW","\u0422\u0456\u043d\u044c \u0442\u0435\u043a\u0441\u0442\u0443 Text shadow",ViewSettings.TEXTSHADOW,List.of(0,1));
        view(7,"TRAIL","\u0421\u043b\u0456\u0434 \u043a\u0443\u0440\u0441\u043e\u0440\u0430 Cursor trail",ViewSettings.TRAIL,List.of(0,1));
        view(7,"ZOOM","\u041d\u0430\u0431\u043b\u0438\u0436\u0435\u043d\u043d\u044f Zoom",ViewSettings.ZOOM,List.of(0,1));
        view(7,"ZOOMFOV","\u041a\u0443\u0442 \u0437\u0443\u043c\u0443 Zoom FOV",ViewSettings.ZOOMFOV,List.of(10,15,20,25,30,35,40));
        view(7,"SEPARATOR","\u0420\u043e\u0437\u0434\u0456\u043b\u044c\u043d\u0438\u043a Divider",ViewSettings.SEPARATOR,List.of(0,1));
        view(7,"ARMORWEAR","\u0421\u0442\u0430\u043d \u0431\u0440\u043e\u043d\u0456 Armor wear",ViewSettings.ARMORWEAR,List.of(0,1));
        view(7,"ARROWS","\u0421\u0442\u0440\u0456\u043b\u0438 Arrows",ViewSettings.ARROWS,List.of(0,1));
        view(7,"FX","effects glow animation",ViewSettings.FX,List.of(0,1));
        for (String action : List.of("connect","link","play","pause","next","prev","status","disconnect")) {
            entries.add(new Entry(6,"music."+action,"Spotify music "+action,() -> ">", i -> Spotify.run(action)));
        }
        entries.add(new Entry(1,"boost","FPS Boost",() -> ">>",dir -> {
            set(o.renderDistance(),Math.min(8,o.renderDistance().get()));
            set(o.entityDistanceScaling(),Math.min(.75,o.entityDistanceScaling().get()));
            set(o.cloudStatus(),CloudStatus.OFF);
            set(o.particles(),ParticleStatus.MINIMAL);
            set(o.entityShadows(),false);
            set(o.biomeBlendRadius(),0);
        }));
        entries.add(new Entry(1,"undo","restore undo",() -> undo.isEmpty() ? "-" : ""+undo.size(),dir -> {
            undo.values().forEach(Runnable::run);
            undo.clear();
        }));
        option(1, "range", "\u0414\u0430\u043b\u044c\u043d\u0456\u0441\u0442\u044c View range", o.renderDistance(), List.of(4,6,8,12,16,24,32));
        option(1, "entities", "\u0412\u0456\u0434\u0441\u0442\u0430\u043d\u044c \u043c\u043e\u0431\u0456\u0432 Entity range", o.entityDistanceScaling(), List.of(.5,.75,1.,1.5,2.));
        option(1, "clouds", "\u0425\u043c\u0430\u0440\u0438 Clouds", o.cloudStatus(), List.of(CloudStatus.values()));
        option(1, "particles", "\u0427\u0430\u0441\u0442\u0438\u043d\u043a\u0438 Particles", o.particles(), List.of(ParticleStatus.values()));
        option(1, "shadows", "\u0422\u0456\u043d\u0456 \u043c\u043e\u0431\u0456\u0432 Entity shadows", o.entityShadows(), BOOL);
        option(1, "blend", "\u041c\u0435\u0436\u0456 \u0431\u0456\u043e\u043c\u0456\u0432 Biome blend", o.biomeBlendRadius(), List.of(0,1,2,3,5,7));
        option(1, "limit", "\u041b\u0456\u043c\u0456\u0442 FPS FPS cap", o.framerateLimit(), List.of(30,60,90,120,140,160,180,240,260));
        option(1, "vsync", "VSync VSync", o.enableVsync(), BOOL);
        option(1, "light", "\u041c\u2019\u044f\u043a\u0435 \u0441\u0432\u0456\u0442\u043b\u043e Soft lighting", o.ambientOcclusion(), BOOL);
        option(1, "leaves", "\u041b\u0438\u0441\u0442\u044f Leaf cutouts", o.cutoutLeaves(), BOOL);
        option(1, "trans", "\u041f\u0440\u043e\u0437\u043e\u0440\u0456\u0441\u0442\u044c Transparency", o.improvedTransparency(), BOOL);
        view(2, "GLOW", "\u041f\u0456\u0434\u0441\u0432\u0456\u0442\u043a\u0430 \u0433\u0440\u0430\u0432\u0446\u0456\u0432 Player glow", ViewSettings.GLOW, List.of(0,1));
        view(2, "RANGE", "\u0420\u0430\u0434\u0456\u0443\u0441 \u043a\u043e\u043d\u0442\u0443\u0440\u0443 Glow range", ViewSettings.RANGE, List.of(8,16,24,32,48,64,80,96));
        view(2, "SCALE", "\u0420\u043e\u0437\u043c\u0456\u0440 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u0430 Item scale", ViewSettings.SCALE, List.of(25,50,65,75,85,90,100,110,125,150,175,200));
        view(2, "MAIN_X", "\u041e\u0441\u043d\u043e\u0432\u043d\u0430 \u0440\u0443\u043a\u0430 X Main hand X", ViewSettings.MAIN_X, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        view(2, "MAIN_Y", "\u041e\u0441\u043d\u043e\u0432\u043d\u0430 \u0440\u0443\u043a\u0430 Y Main hand Y", ViewSettings.MAIN_Y, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        view(2, "MAIN_Z", "\u041e\u0441\u043d\u043e\u0432\u043d\u0430 \u0440\u0443\u043a\u0430 Z Main hand Z", ViewSettings.MAIN_Z, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        view(2, "OFF_X", "\u0414\u0440\u0443\u0433\u0430 \u0440\u0443\u043a\u0430 X Off hand X", ViewSettings.OFF_X, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        view(2, "OFF_Y", "\u0414\u0440\u0443\u0433\u0430 \u0440\u0443\u043a\u0430 Y Off hand Y", ViewSettings.OFF_Y, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        view(2, "OFF_Z", "\u0414\u0440\u0443\u0433\u0430 \u0440\u0443\u043a\u0430 Z Off hand Z", ViewSettings.OFF_Z, List.of(-40,-35,-30,-25,-20,-15,-10,-5,0,5,10,15,20,25,30,35,40));
        option(2, "hand", "\u0413\u043e\u043b\u043e\u0432\u043d\u0430 \u0440\u0443\u043a\u0430 Main hand", o.mainHand(), List.of(HumanoidArm.values()));
        option(3, "fov", "\u041a\u0443\u0442 \u043e\u0433\u043b\u044f\u0434\u0443 Field of view", o.fov(), List.of(50,60,70,75,80,85,90,95,100,110));
        option(3, "gamma", "\u042f\u0441\u043a\u0440\u0430\u0432\u0456\u0441\u0442\u044c Brightness", o.gamma(), PERCENT);
        option(3, "bob", "\u0425\u0438\u0442\u0430\u043d\u043d\u044f \u043a\u0430\u043c\u0435\u0440\u0438 View bobbing", o.bobView(), BOOL);
        option(3, "vignette", "\u0412\u0456\u043d\u044c\u0454\u0442\u043a\u0430 Vignette", o.vignette(), BOOL);
        option(3, "tilt", "\u041d\u0430\u0445\u0438\u043b \u0432\u0456\u0434 \u0443\u0434\u0430\u0440\u0443 Damage tilt", o.damageTiltStrength(), PERCENT);
        option(3, "speed", "\u0414\u0438\u043d\u0430\u043c\u0456\u0447\u043d\u0438\u0439 FOV Dynamic FOV", o.fovEffectScale(), PERCENT);
        option(3, "screen", "\u0421\u043f\u043e\u0442\u0432\u043e\u0440\u0435\u043d\u043d\u044f Distortion", o.screenEffectScale(), PERCENT);
        option(3, "dark", "\u0422\u0435\u043c\u0440\u044f\u0432\u0430 Darkness", o.darknessEffectScale(), PERCENT);
        option(3, "flash", "\u0411\u0435\u0437 \u0441\u043f\u0430\u043b\u0430\u0445\u0456\u0432 Hide flashes", o.hideLightningFlash(), BOOL);
        option(3, "shine", "\u0411\u043b\u0438\u0441\u043a \u0447\u0430\u0440\u0456\u0432 Glint strength", o.glintStrength(), PERCENT);
        option(3, "glint", "\u0420\u0443\u0445 \u0431\u043b\u0438\u0441\u043a\u0443 Glint speed", o.glintSpeed(), PERCENT);
        option(3, "outline", "\u041a\u043e\u043d\u0442\u0443\u0440 \u0431\u043b\u043e\u043a\u0430 Block outline", o.highContrastBlockOutline(), BOOL);
        option(3, "attack", "\u0406\u043d\u0434\u0438\u043a\u0430\u0442\u043e\u0440 \u0430\u0442\u0430\u043a\u0438 Attack meter", o.attackIndicator(), List.of(AttackIndicatorStatus.values()));
        option(4, "sens", "\u0427\u0443\u0442\u043b\u0438\u0432\u0456\u0441\u0442\u044c Sensitivity", o.sensitivity(), PERCENT);
        option(4, "jump", "\u0410\u0432\u0442\u043e\u0441\u0442\u0440\u0438\u0431\u043e\u043a Auto jump", o.autoJump(), BOOL);
        option(4, "sprint", "\u0411\u0456\u0433 Sprint toggle", o.toggleSprint(), BOOL);
        option(4, "crouch", "\u041f\u0440\u0438\u0441\u0456\u0434\u0430\u043d\u043d\u044f Sneak toggle", o.toggleCrouch(), BOOL);
        option(4, "invertx", "\u0406\u043d\u0432\u0435\u0440\u0441\u0456\u044f X Invert X", o.invertMouseX(), BOOL);
        option(4, "inverty", "\u0406\u043d\u0432\u0435\u0440\u0441\u0456\u044f Y Invert Y", o.invertMouseY(), BOOL);
        option(4, "scroll", "\u041a\u0440\u043e\u043a\u0438 \u043a\u043e\u043b\u0435\u0441\u0430 Discrete scroll", o.discreteMouseScroll(), BOOL);
        option(4, "cart", "\u0417\u0430 \u0432\u0430\u0433\u043e\u043d\u0435\u0442\u043a\u043e\u044e Minecart turn", o.rotateWithMinecart(), BOOL);
        option(5, "colors", "\u041a\u043e\u043b\u044c\u043e\u0440\u0438 \u0447\u0430\u0442\u0443 Chat colors", o.chatColors(), BOOL);
        option(5, "opacity", "\u0412\u0438\u0434\u0438\u043c\u0456\u0441\u0442\u044c \u0447\u0430\u0442\u0443 Chat opacity", o.chatOpacity(), List.of(.25,.5,.75,1.));
        option(5, "size", "\u041c\u0430\u0441\u0448\u0442\u0430\u0431 \u0447\u0430\u0442\u0443 Chat scale", o.chatScale(), List.of(.5,.65,.75,.85,1.));
        option(5, "width", "\u0428\u0438\u0440\u0438\u043d\u0430 \u0447\u0430\u0442\u0443 Chat width", o.chatWidth(), List.of(.25,.5,.75,1.));
        option(5, "space", "\u041c\u0456\u0436\u0440\u044f\u0434\u0434\u044f Line spacing", o.chatLineSpacing(), PERCENT);
        option(5, "suggest", "\u041f\u0456\u0434\u043a\u0430\u0437\u043a\u0438 \u043a\u043e\u043c\u0430\u043d\u0434 Suggestions", o.autoSuggestions(), BOOL);
        option(5, "drafts", "\u0427\u0435\u0440\u043d\u0435\u0442\u043a\u0438 Chat drafts", o.saveChatDrafts(), BOOL);
        option(5, "save", "\u0417\u043d\u0430\u0447\u043e\u043a \u0437\u0430\u043f\u0438\u0441\u0443 Save icon", o.showAutosaveIndicator(), BOOL);
        option(6, "sub", "\u0421\u0443\u0431\u0442\u0438\u0442\u0440\u0438 Subtitles", o.showSubtitles(), BOOL);
        option(6, "audio0", "\u0417\u0430\u0433\u0430\u043b\u044c\u043d\u0438\u0439 \u0437\u0432\u0443\u043a Master", o.getSoundSourceOptionInstance(SoundSource.MASTER), PERCENT);
        option(6, "audio1", "\u041c\u0443\u0437\u0438\u043a\u0430 Music", o.getSoundSourceOptionInstance(SoundSource.MUSIC), PERCENT);
        option(6, "audio2", "\u041f\u043e\u0433\u043e\u0434\u0430 Weather", o.getSoundSourceOptionInstance(SoundSource.WEATHER), PERCENT);
        option(6, "audio3", "\u0411\u043b\u043e\u043a\u0438 Blocks", o.getSoundSourceOptionInstance(SoundSource.BLOCKS), PERCENT);
        option(6, "audio4", "\u0412\u043e\u0440\u043e\u0436\u0456 \u043c\u043e\u0431\u0438 Hostile mobs", o.getSoundSourceOptionInstance(SoundSource.HOSTILE), PERCENT);
        option(6, "audio5", "\u041c\u0438\u0440\u043d\u0456 \u043c\u043e\u0431\u0438 Friendly mobs", o.getSoundSourceOptionInstance(SoundSource.NEUTRAL), PERCENT);
        option(6, "audio6", "\u0413\u0440\u0430\u0432\u0446\u0456 Players", o.getSoundSourceOptionInstance(SoundSource.PLAYERS), PERCENT);
        option(6, "audio7", "\u041e\u0442\u043e\u0447\u0435\u043d\u043d\u044f Ambient", o.getSoundSourceOptionInstance(SoundSource.AMBIENT), PERCENT);
        option(6, "audio8", "\u0406\u043d\u0442\u0435\u0440\u0444\u0435\u0439\u0441 Interface", o.getSoundSourceOptionInstance(SoundSource.UI), PERCENT);
        option(6, "audio9", "\u041f\u043b\u0430\u0442\u0456\u0432\u043a\u0438 Records", o.getSoundSourceOptionInstance(SoundSource.RECORDS), PERCENT);
        view(7, "HUD", "\u0406\u043d\u0442\u0435\u0440\u0444\u0435\u0439\u0441 Interface", ViewSettings.HUD, List.of(0,1));
        view(7, "BRAND", "\u041b\u043e\u0433\u043e\u0442\u0438\u043f Watermark", ViewSettings.BRAND, List.of(0,1));
        view(7, "FPS_COUNT", "\u041b\u0456\u0447\u0438\u043b\u044c\u043d\u0438\u043a FPS FPS counter", ViewSettings.FPS_COUNT, List.of(0,1));
        view(7, "PING", "\u041f\u0456\u043d\u0433 Ping", ViewSettings.PING, List.of(0,1));
        view(7, "COORDS", "\u041a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u0438 Coordinates", ViewSettings.COORDS, List.of(0,1));
        view(7, "HEADING", "\u041a\u043e\u043c\u043f\u0430\u0441 Compass", ViewSettings.HEADING, List.of(0,1));
        view(7, "CLOCK", "\u0413\u043e\u0434\u0438\u043d\u043d\u0438\u043a Clock", ViewSettings.CLOCK, List.of(0,1));
        view(7, "KEYS", "\u041d\u0430\u0442\u0438\u0441\u043a\u0430\u043d\u043d\u044f Keystrokes", ViewSettings.KEYS, List.of(0,1));
        view(7, "HEALTH", "\u0417\u0434\u043e\u0440\u043e\u0432\u2019\u044f Health", ViewSettings.HEALTH, List.of(0,1));
        view(7, "FOOD", "\u0413\u043e\u043b\u043e\u0434 Hunger", ViewSettings.FOOD, List.of(0,1));
        view(7, "WEAR", "\u041c\u0456\u0446\u043d\u0456\u0441\u0442\u044c Durability", ViewSettings.WEAR, List.of(0,1));
        view(7, "STACK", "\u041a\u0456\u043b\u044c\u043a\u0456\u0441\u0442\u044c Item count", ViewSettings.STACK, List.of(0,1));
        view(7, "POSITION", "\u041a\u0443\u0442 \u0435\u043a\u0440\u0430\u043d\u0430 HUD corner", ViewSettings.POSITION, List.of(0,1,2,3));
        view(7, "ACCENT", "\u0410\u043a\u0446\u0435\u043d\u0442 Accent", ViewSettings.ACCENT, List.of(0,1,2,3,4,5));
        view(7, "OPACITY", "\u0424\u043e\u043d \u043f\u0430\u043d\u0435\u043b\u0456 HUD opacity", ViewSettings.OPACITY, List.of(0,25,50,75,100));
        view(7, "PADDING", "\u0412\u0456\u0434\u0441\u0442\u0443\u043f HUD margin", ViewSettings.PADDING, List.of(2,4,6,8,12,16,20));
        view(7, "DENSE", "\u041a\u043e\u043c\u043f\u0430\u043a\u0442\u043d\u0438\u0439 HUD Compact HUD", ViewSettings.DENSE, List.of(0,1));
        entries.add(new Entry(2,"reset","reset hands",() -> ">>",dir -> {
            for (ViewSettings key : List.of(ViewSettings.MAIN_X,ViewSettings.MAIN_Y,ViewSettings.MAIN_Z,
                    ViewSettings.OFF_X,ViewSettings.OFF_Y,ViewSettings.OFF_Z,ViewSettings.SCALE)) {
                set(key,key == ViewSettings.SCALE ? 100 : 0);
            }
        }));
    }
}
