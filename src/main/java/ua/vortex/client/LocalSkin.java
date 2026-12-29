package ua.vortex.client;

import java.nio.file.Files;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class LocalSkin {
    private static final Identifier ID=Identifier.fromNamespaceAndPath("vortex_client","dynamic/local_skin");
    private static final ClientAsset.Texture BODY=new ClientAsset.ResourceTexture(ID,ID);
    private static PlayerModelType model;

    static void load(Minecraft client) {
        var config=FabricLoader.getInstance().getConfigDir();
        var option=config.resolve("vortex-model.txt");
        var png=config.resolve("vortex-skin.png");
        if (!Files.isRegularFile(option) || !Files.isRegularFile(png)) return;
        try {
            String type=Files.readString(option).strip();
            if (!(type.equals("wide") || type.equals("slim")) || Files.size(png)>1048576) return;
            NativeImage image=NativeImage.read(Files.readAllBytes(png));
            if (image.getWidth()!=64 || image.getHeight()!=64) { image.close(); return; }
            client.getTextureManager().register(ID,new DynamicTexture(()->"Vortex local skin",image));
            model=type.equals("slim") ? PlayerModelType.SLIM : PlayerModelType.WIDE;
        } catch (Exception e) {
            System.getLogger("Vortex").log(System.Logger.Level.WARNING,"Skin unavailable",e);
        }
    }

    public static PlayerSkin apply(PlayerSkin original) {
        return model==null ? original : PlayerSkin.insecure(BODY,original.cape(),original.elytra(),model);
    }
}
