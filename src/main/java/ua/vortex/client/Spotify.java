package ua.vortex.client;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;

final class Spotify {
    private static String linked="";
    private static boolean busy;
    private static long until;
    private static String feedback="";

    static String feedback() {
        return System.nanoTime()<until ? feedback : "";
    }

    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,context) -> {
            var root=literal("spotify").executes(ctx -> { message("help"); return 1; });
            for (String cmd:List.of("connect","link","disconnect","play","pause","next","prev","status")) {
                root.then(literal(cmd).executes(ctx -> { run(cmd); return 1; }));
            }
            root.then(literal("search").then(argument("query",StringArgumentType.greedyString()).executes(ctx -> {
                open(StringArgumentType.getString(ctx,"query"));
                return 1;
            })));
            dispatcher.register(root);
        });
    }

    private static void open(String query) {
        String path=query.isBlank()?"":"search/"+URLEncoder.encode(query,UTF_8).replace("+","%20");
        var mc=Minecraft.getInstance();
        mc.schedule(() -> ConfirmLinkScreen.confirmLinkNow(mc.gui.screen(),
                URI.create("https://open.spotify.com/"+path),true));
    }

    private static void message(String key) {
        notifyPlayer(Features.tr("spotify."+key));
    }

    private static void notifyPlayer(String text) {
        feedback="Spotify / "+text;
        until=System.nanoTime()+4_000_000_000L;
        var p=Minecraft.getInstance().player;
        if (p!=null) p.sendSystemMessage(Component.literal("Spotify / "+text));
    }

    static void run(String action) {
        if (action.equals("connect")) { open(""); return; }
        if (busy) { message("busy"); return; }
        if (action.equals("disconnect")) { linked="unlinked"; message("off"); return; }
        if ("unlinked".equals(linked) && !action.equals("link")) { message("empty"); return; }
        busy=true;
        String source=linked;
        CompletableFuture.supplyAsync(() -> request(action,source)).whenComplete((reply,error) ->
            Minecraft.getInstance().execute(() -> {
                busy=false;
                if (error!=null) { message("error"); return; }
                if (reply.startsWith("link:")) {
                    linked=reply.substring(5);
                    message("linked");
                } else if (reply.startsWith("track:")) notifyPlayer(reply.substring(6));
                else message(reply);
            }));
    }

    // Only the bundled script is executed. No chat text is passed to the shell.
    private static String request(String action,String source) {
        try (var in=Spotify.class.getResourceAsStream("/spotify.ps1")) {
            String exe=Path.of(System.getenv("SystemRoot"),"System32","WindowsPowerShell","v1.0","powershell.exe").toString();
            var builder=new ProcessBuilder(exe,"-NoProfile","-NonInteractive","-Command",new String(in.readAllBytes(),UTF_8));
            builder.environment().put("VORTEX_MEDIA_ACTION",action);
            builder.environment().put("VORTEX_MEDIA_ID",source);
            builder.redirectError(ProcessBuilder.Redirect.DISCARD);
            var process=builder.start();
            if (!process.waitFor(12,TimeUnit.SECONDS)) { process.destroyForcibly(); return "error"; }
            if (process.exitValue()!=0) return "error";
            return new String(process.getInputStream().readAllBytes(),UTF_8).strip();
        } catch (Exception ex) { return "error"; }
    }
}
