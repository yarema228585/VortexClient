package ua.vortex.client;

import static ua.vortex.client.ViewSettings.*;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;

public final class Practice {
    private static final Identifier MOD=Identifier.fromNamespaceAndPath("vortex_client","solo");
    private static KeyMapping zoom;
    private static long nextAttack;
    public static boolean zooming() {
        return zoom!=null && ZOOM.on() && zoom.isDown() && Minecraft.getInstance().gui.screen()==null;
    }

    public static boolean solo() {
        var server=Minecraft.getInstance().getSingleplayerServer();
        return server!=null && !server.isPublished();
    }

    static void register() {
        zoom=KeyMappingHelper.registerKeyMapping(new KeyMapping("Vortex Zoom",InputConstants.KEY_C,KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(Practice::tick);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!server.isSingleplayer() || server.getSingleplayerProfile()==null) return;
            var p=server.getPlayerList().getPlayer(server.getSingleplayerProfile().id());
            if (p==null) return;
            boolean active=!server.isPublished();
            for (var rule:RULES) rule.update(p,active);
            if (!active || !p.isAlive() || p.isSpectator()) return;
            if (FLY.on() && !p.isCreative()) p.resetFallDistance();
            if (p.tickCount%20==0) {
                if (HEAL.on() && p.isHurt()) p.heal(2);
                if (FEED.on()) p.getFoodData().setFoodLevel(20);
            }
        });
    }

    private record Rule(Holder<Attribute> attribute,ViewSettings key,double amount,AttributeModifier.Operation operation) {
        Rule(Holder<Attribute> attr,ViewSettings key,double amount) {this(attr,key,amount,ADD_VALUE);}
        void update(ServerPlayer player,boolean active) {
            if(key==SPEED && ((SPEED_MODE.get()==1 && !player.isSprinting()) ||
                    (SPEED_MODE.get()==2 && !player.onGround()))) active=false;
            var attr=player.getAttribute(attribute);
            if (attr==null) return;
            double wanted=active && key.on()?switch(key) {
                case VELOCITY,BLAST -> key.factor();
                case SPEED -> BOOST.factor();
                case REACH -> EXTEND.get();
                default -> amount;
            }:0;
            var old=attr.getModifier(MOD);
            if (old!=null && old.amount()==wanted) return;
            if (old!=null) attr.removeModifier(MOD);
            if (wanted!=0) attr.addTransientModifier(new AttributeModifier(MOD,wanted,operation));
        }
    }

    private static final Rule[] RULES={
        new Rule(Attributes.KNOCKBACK_RESISTANCE,VELOCITY,1),
        new Rule(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE,BLAST,1),
        new Rule(Attributes.MOVEMENT_SPEED,SPEED,1,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.ENTITY_INTERACTION_RANGE,REACH,1),
        new Rule(Attributes.ATTACK_DAMAGE,POWER,6),
        new Rule(Attributes.ATTACK_SPEED,RAPID,12),
        new Rule(Attributes.ARMOR,SHIELD,10),
        new Rule(Attributes.FALL_DAMAGE_MULTIPLIER,NOFALL,-1,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.JUMP_STRENGTH,HIGHJUMP,.5,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.STEP_HEIGHT,STEP,.6),
        new Rule(Attributes.GRAVITY,GRAVITY,-.5,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.WATER_MOVEMENT_EFFICIENCY,SWIM,1),
        new Rule(Attributes.BLOCK_BREAK_SPEED,MINE,2,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.BLOCK_INTERACTION_RANGE,BUILD,3),
        new Rule(Attributes.BURNING_TIME,FIRE,-.9,ADD_MULTIPLIED_TOTAL),
        new Rule(Attributes.OXYGEN_BONUS,BREATH,5)
    };

    private static void tick(Minecraft mc) {
        var p=mc.player;
        if (p==null || mc.level==null || mc.gameMode==null || !solo() || p.isSpectator() || !p.isAlive()) return;
        if (FLY.on() && !p.isCreative() && !p.isPassenger() && !p.isFallFlying()) {
            int up=mc.gui.screen()!=null?0:(mc.options.keyJump.isDown()?1:0)-(mc.options.keyShift.isDown()?1:0);
            var v=p.getDeltaMovement();
            p.setDeltaMovement(v.x,up*LIFT.get()/20.,v.z);
            p.resetFallDistance();
        }
        if ((!AURA.on() && !TRIGGER.on()) || mc.gui.screen()!=null || p.isUsingItem() || !mc.isWindowActive()) return;
        long now=System.nanoTime();
        if (now<nextAttack) return;
        var targets=new ArrayList<LivingEntity>();
        for (var e:mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity mob) || !(mob instanceof Enemy) || !mob.isAlive()) continue;
            boolean selected=TRIGGER.on() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity()==mob;
            if (!selected && (!AURA.on() || p.distanceToSqr(mob)>DIST.get()*DIST.get())) continue;
            if (!p.isWithinAttackRange(p.getMainHandItem(),mob.getBoundingBox(),0) || !p.hasLineOfSight(mob)) continue;
            if (selected) { targets.clear(); targets.add(mob); break; }
            targets.add(mob);
        }
        if (targets.isEmpty()) return;
        if (CRITS.on()) {
            if (p.getAttackStrengthScale(.5f)<.95f) return;
            boolean possible=!p.isInWater() && !p.isSprinting() && !FLY.on() && !p.isPassenger();
            if (CRIT_MODE.get()==1 && p.onGround() && possible) {p.jumpFromGround();return;}
            if ((!possible || p.onGround() || p.fallDistance<=0) && CRIT_MODE.get()!=2) return;
        }
        targets.sort(Comparator.comparingDouble(m -> p.distanceToSqr(m)));
        for (int i=0;i<Math.min(targets.size(),MULTI.on()?3:1);i++)
            mc.gameMode.attack(p,targets.get(i));
        p.swing(InteractionHand.MAIN_HAND,SwingAnimation.DEFAULT,false);
        nextAttack=now+1_000_000_000L/CPS.get();
    }
}
