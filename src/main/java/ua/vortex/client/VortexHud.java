package ua.vortex.client;

import static ua.vortex.client.ViewSettings.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.network.chat.Component;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class VortexHud {
    private static final int[] COLORS={0xffab65fa,0xffac8cff,0xff55dfbf,0xffff88b4,0xffffbd61,0xff739bff};
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm");
    public static int accent() { return COLORS[ACCENT.get()]; }

    private static final Identifier LOGO=Identifier.fromNamespaceAndPath("vortex_client","textures/vortex.png");
    static void logo(GuiGraphicsExtractor g,int x,int y,int size) {
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,LOGO,x,y,
                144f,160f,size,size,704,704,1024,1024);
    }

    static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("vortex_client","widgets"),(g,delta) -> draw(g));
    }

    private static void draw(GuiGraphicsExtractor g) {
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if (!HUD.on() || p==null || mc.gui.screen() instanceof VortexMenu) return;
        int cx=g.guiWidth()/2,cy=g.guiHeight()/2;
        if (CROSS.on()) {
            int r=GAP.get(),s=SIZE_CROSS.get(),c=accent();
            g.fill(cx-r-s,cy,cx-r,cy+1,c);
            g.fill(cx+r+1,cy,cx+r+s+1,cy+1,c);
            g.fill(cx,cy-r-s,cx+1,cy-r,c);
            g.fill(cx,cy+r+1,cx+1,cy+r+s+1,c);
        }
        if (DOT.on()) g.fill(cx,cy,cx+1,cy+1,accent());
        if (WARN.on() && p.getHealth()<=6)
            g.text(mc.font,"! LOW HP !",cx-24,cy+18,0xffff595c,true);
        List<String> lines=new ArrayList<>();
        if (BRAND.on()) lines.add("VORTEX");
        if (FPS_COUNT.on()) lines.add(mc.getFps()+" FPS");
        if (PING.on() && mc.getConnection()!=null) {
            var info=mc.getConnection().getPlayerInfo(p.getUUID());
            if (info!=null) lines.add(info.getLatency()+" ms");
        }
        if (COORDS.on()) lines.add("XYZ  "+p.getBlockX()+"  "+p.getBlockY()+"  "+p.getBlockZ());
        if (HEADING.on()) lines.add(p.getDirection().name()+"  "+Math.floorMod(Math.round(p.getYRot())+180,360)+"\u00b0");
        if (CLOCK.on()) lines.add(LocalTime.now().format(TIME));
        if (HEALTH.on()) lines.add("HP  "+Math.ceil(p.getHealth()*2)/2+" / "+(int)p.getMaxHealth());
        if (FOOD.on()) lines.add(Features.tr("FOOD")+"  "+p.getFoodData().getFoodLevel()+" / 20");
        var item=p.getMainHandItem();
        if (WEAR.on() && item.isDamageableItem()) lines.add(Features.tr("WEAR")+"  "+
                (item.getMaxDamage()-item.getDamageValue())+" / "+item.getMaxDamage());
        if (STACK.on() && !item.isEmpty()) lines.add(Features.tr("STACK")+"  "+item.getCount());
        if (KEYS.on()) {
            var o=mc.options;
            StringBuilder keys=new StringBuilder();
            for (var key : List.of(o.keyUp,o.keyLeft,o.keyDown,o.keyRight,o.keyJump,o.keyShift)) {
                if (key.isDown()) keys.append(key.getTranslatedKeyMessage().getString()).append(" ");
            }
            lines.add(keys.isEmpty() ? "..." : keys.toString().strip());
        }
        if (BPS.on()) lines.add("BPS  "+Math.round(Math.hypot(p.getX()-p.xOld,p.getZ()-p.zOld)*200)/10.);
        if (ARMOR.on()) lines.add(Features.tr("ARMOR")+"  "+p.getArmorValue());
        if (XP.on()) lines.add("XP  "+p.experienceLevel+"  /  "+Math.round(p.experienceProgress*100)+"%");
        if (AIR.on() && p.getAirSupply()<p.getMaxAirSupply()) lines.add("O2  "+Math.max(0,p.getAirSupply()*100/p.getMaxAirSupply())+"%");
        if (ABSORB.on()) lines.add("+HP  "+p.getAbsorptionAmount());
        if (DIM.on()) lines.add(mc.level.dimension().identifier().getPath());
        if (CHUNK.on()) lines.add("Chunk  "+(p.getBlockX()>>4)+"  "+(p.getBlockZ()>>4));
        if (ANGLE.on()) lines.add("Pitch  "+Math.round(p.getXRot())+"\u00b0");
        if (TARGET.on() && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity t)
            lines.add(t.getName().getString()+"  "+(int)Math.ceil(t.getHealth())+" HP");
        if (mc.hitResult!=null && mc.hitResult.getType()!=HitResult.Type.MISS) {
            if (BLOCK.on() && mc.hitResult instanceof BlockHitResult b)
                lines.add(mc.level.getBlockState(b.getBlockPos()).getBlock().getName().getString());
            if (DISTANCE.on()) lines.add(Math.round(p.getEyePosition().distanceTo(mc.hitResult.getLocation())*10)/10.+" m");
        }
        if (EFFECTS.on()) {
            int n=0;
            for (var fx:p.getActiveEffects()) {
                lines.add(Component.translatable(fx.getDescriptionId()).getString()+"  "+(fx.getDuration()<0?"--":fx.getDuration()/20+"s"));
                if (++n==3) break;
            }
        }
        var off=p.getOffhandItem();
        if (OFFHAND.on() && !off.isEmpty()) lines.add(off.getHoverName().getString()+" x"+off.getCount());
        if (DAMAGE.on()) lines.add("ATK  "+Math.round(100*p.getAttackStrengthScale(.5f))+"%");
        if (SPRINT.on()) lines.add(p.isCrouching()?"Sneak":p.isSprinting()?"Sprint":"Walk");
        if (CLOCKGAME.on()) {
            int sec=p.tickCount/20;
            lines.add("Time  "+sec/60+":"+(sec%60<10?"0":"")+sec%60);
        }
        if (PLAYERS.on() && mc.getConnection()!=null) lines.add("Online  "+mc.getConnection().getOnlinePlayers().size());
        if (ARMORWEAR.on()) {
            int weak=101;
            for (var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)) {
                var a=p.getItemBySlot(slot);
                if (a.isDamageableItem()) weak=Math.min(weak,100-a.getDamageValue()*100/a.getMaxDamage());
            }
            if (weak<=100) lines.add(Features.tr("ARMORWEAR")+"  "+weak+"%");
        }
        if (ARROWS.on()) lines.add(Features.tr("ARROWS")+"  "+p.getInventory().countItem(net.minecraft.world.item.Items.ARROW));
        int step=DENSE.on()?12:16, margin=PADDING.get();
        boolean right=(POSITION.get()&1)!=0, bottom=POSITION.get()>=2;
        int y=bottom ? g.guiHeight()-margin-14 : margin;
        int bg=(OPACITY.get()*255/100<<24)|0x11131e;
        int edge=margin, widest=0;
        for (String text:lines) {
            if (y<0 || y+step>g.guiHeight()) {
                edge+=widest+3; widest=0;
                y=bottom?g.guiHeight()-margin-step:margin;
            }
            text=mc.font.plainSubstrByWidth(text,Math.max(60,Math.min(160,g.guiWidth()/3-12)));
            if (edge>=g.guiWidth()-30) break;
            if (text.equals("VORTEX")) {
                int x=right?g.guiWidth()-margin-84:margin;
                if (bottom) y-=14;
                VortexMenu.round(g,x,y,84,27,6,bg);
                logo(g,x+3,y+2,23);
                g.text(mc.font,"VORTEX",x+30,y+4,accent(),false);
                g.text(mc.font,"v0.5.0",x+30,y+15,0xffd1c7e7,false);
                if (SEPARATOR.on()) g.fill(x+3,y+(bottom?-2:27),x+81,y+(bottom?-1:28),accent());
                widest=84;
                y+=bottom?-step-2:30;
                continue;
            }
            int w=mc.font.width(text)+14, x=right?g.guiWidth()-edge-w:edge;
            widest=Math.max(widest,w);
            if (OPACITY.get()>0) VortexMenu.round(g,x,y,w,step-1,4,bg);
            if (BORDER.on()) VortexMenu.round(g,x+3,y+step/2-4,2,7,1,accent());
            g.text(mc.font,text,x+8,y+(step-9)/2,0xfff4f6ff,TEXTSHADOW.on());
            y+=bottom?-step:step;
        }
    }
}
