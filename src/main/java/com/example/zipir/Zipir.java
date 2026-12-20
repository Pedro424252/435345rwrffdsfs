package com.example.zipir;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.Text;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Zipir - Gaks_v311
 *
 * Sohbette (kim yazarsa yazsin) "zıpır" gecerse /tpahereyes Gaks_v311 komutunu yollar.
 */
public class Zipir implements ClientModInitializer {

    /** duzlestirilmis (ı -> i) halde aranan kelime */
    private static final String KEYWORD = "zipir";
    private static final String COMMAND = "tpahereyes Gaks_v311";
    /** ayni anda chat + game kanalindan gelen kopyalar ve spam icin bekleme (ms) */
    private static final long COOLDOWN_MS = 3000L;

    private static volatile boolean enabled = true;
    private static volatile boolean pending = false;
    private static volatile long lastTrigger = 0;

    /** kucuk-buyuk harf, aksan ve Turkce harfleri (ı ş ğ ü ö ç) duz a-z'ye cevirir */
    private static String fold(String in) {
        String s = Normalizer.normalize(in, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u00A7') { i++; continue; }                 // renk kodlari
            if (c == '\u0131') { sb.append('i'); continue; }      // ı
            if (c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF' || c == '\u00AD') continue;
            if (Character.getType(c) != Character.NON_SPACING_MARK) sb.append(c);
        }
        return sb.toString();
    }

    private static void check(Text message) {
        if (!enabled) return;
        try {
            if (!fold(message.getString()).contains(KEYWORD)) return;
            long now = System.currentTimeMillis();
            if (now - lastTrigger < COOLDOWN_MS) return;
            lastTrigger = now;
            pending = true;
        } catch (Throwable ignored) { }
    }

    private static void say(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.inGameHud != null) mc.inGameHud.getChatHud().addMessage(Text.literal(msg));
    }

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (!overlay) check(message);
            return true;
        });
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, ts) -> {
            check(message);
            return true;
        });

        // /zipir -> modu ac/kapat
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("zipir").executes(ctx -> {
                    enabled = !enabled;
                    say("\u00A78[\u00A76Zipir\u00A78] " + (enabled ? "\u00A7aA\u00C7IK" : "\u00A7cKAPALI"));
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!pending) return;
            pending = false;
            if (client.player == null || client.world == null) return;
            ClientPlayNetworkHandler nh = client.getNetworkHandler();
            if (nh == null) return;
            try { nh.sendChatCommand(COMMAND); } catch (Throwable ignored) { }
        });
    }
}
