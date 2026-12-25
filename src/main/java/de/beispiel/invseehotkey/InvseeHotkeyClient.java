package de.beispiel.invseehotkey;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public class InvseeHotkeyClient implements ClientModInitializer {
    private static final double REICHWEITE = 15.0; // Bloecke
    private static final int SANFT_ROT = 0xFF8A8A;
    private static final int SANFT_GRUEN = 0x8AE68A;
    private static final int WEISS = 0xFFFFFF;

    private KeyMapping taste;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category kategorie = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("invseehotkey", "main"));

        taste = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.invseehotkey.open",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                kategorie));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;

        Player ziel = findeZiel(client);
        String name = ziel == null ? null : ziel.getGameProfile().name();

        // Anzeige ueber der Hotbar: rot = kein Spieler, gruen = Spieler erfasst
        MutableComponent text = Component.literal("[")
                .append(taste.getTranslatedKeyMessage())
                .append("] ");

        if (name == null) {
            text.append("Kein Spieler").withColor(SANFT_ROT);
        } else {
            // Der Name behaelt seine eigene Farbe (weiss)
            text.append("/invsee ")
                    .append(Component.literal(name).withColor(WEISS))
                    .withColor(SANFT_GRUEN);
        }
        client.player.displayClientMessage(text, true);

        while (taste.consumeClick()) {
            if (name != null) {
                client.player.connection.sendCommand("invsee " + name);
            }
        }
    }

    // Sichtbarer Spieler in der Naehe, der am ehesten in Blickrichtung steht
    private Player findeZiel(Minecraft client) {
        Vec3 auge = client.player.getEyePosition();
        Vec3 blick = client.player.getViewVector(1.0F);
        Player bester = null;
        double besterWert = 0.8; // 1.0 = genau in der Bildmitte

        for (Player p : client.level.players()) {
            if (p == client.player || p.isInvisible() || p.isSpectator()) continue;
            if (client.player.distanceTo(p) > REICHWEITE) continue;
            if (!client.player.hasLineOfSight(p)) continue; // nicht durch Waende
            if (client.player.connection.getPlayerInfo(p.getUUID()) == null) continue; // keine NPCs

            double wert = blick.dot(p.getEyePosition().subtract(auge).normalize());
            if (wert > besterWert) {
                besterWert = wert;
                bester = p;
            }
        }
        return bester;
    }
}
