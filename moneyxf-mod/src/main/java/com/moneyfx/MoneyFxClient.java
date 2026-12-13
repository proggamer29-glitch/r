package com.moneyfx;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class MoneyFxClient implements ClientModInitializer {
    private final Shows shows = new Shows();
    private final Popups popups = new Popups();
    private Settings settings;
    private boolean openMenu, openAuction;
    private AuctionHouse auctions;
    private double total;   // everything received since the game started

    @Override
    public void onInitializeClient() {
        settings = new Settings(FabricLoader.getInstance().getConfigDir().resolve("moneyfx.properties"));
        auctions = new AuctionHouse(settings);

        // Server messages only, never signed player chat.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Payments.Payment p = Payments.parse(message.getString());
            if (p == null || !settings.enabled || (settings.donutOnly && !onDonut())) return;
            total += p.amount();
            auctions.pay(p.name(), p.amount());
            add(p.name(), p.amount());
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("moneyfx", "show"),
                (graphics, delta) -> render(graphics));

        // Right Shift opens the menu (rebind it in Options > Controls).
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.moneyfx.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("moneyfx", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) openMenu = true;
            auctions.tick(client);
            if (openAuction) {
                openAuction = false;
                client.setScreen(new AuctionScreen(settings, auctions));
            }
            if (openMenu) {
                openMenu = false;
                client.setScreen(new MenuScreen(settings, this::applySettings, this::testTwo, () -> openAuction = true));
            }
        });

        // /moneyfx menu, /moneyfx test, or /moneyfx 1b
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("moneyfx")
                        .then(ClientCommandManager.literal("menu").executes(ctx -> {
                            openMenu = true; // next tick, after chat has closed
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("auction").executes(ctx -> {
                            openAuction = true;
                            return 1;
                        }))
                        // fake bid for practising: /moneyfx bid Steve 1m
                        .then(ClientCommandManager.literal("bid")
                                .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                        .then(ClientCommandManager.argument("money", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    Double v = Payments.amount(StringArgumentType.getString(ctx, "money"));
                                                    if (v == null || v <= 0 || !auctions.running()) {
                                                        ctx.getSource().sendError(Component.literal("Start an auction, then use an amount like 1m"));
                                                        return 0;
                                                    }
                                                    String name = StringArgumentType.getString(ctx, "name");
                                                    auctions.pay(name, v);
                                                    add(name, v);
                                                    return 1;
                                                }))))
                        .then(ClientCommandManager.literal("test").executes(ctx -> {
                            testTwo();
                            return 1;
                        }))
                        .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                .executes(ctx -> {
                                    Double v = Payments.amount(StringArgumentType.getString(ctx, "amount"));
                                    if (v == null || Tier.of(v) == null) {
                                        ctx.getSource().sendError(Component.literal("Use 1m, 10m, 100m or 1b"));
                                        return 0;
                                    }
                                    if (!settings.enabled) {
                                        ctx.getSource().sendError(Component.literal("MoneyFX is off. Use /moneyfx menu"));
                                        return 0;
                                    }
                                    add(Minecraft.getInstance().getUser().getName(), v);
                                    return 1;
                                }))));
    }

    private void add(String name, double amount) {
        Tier tier = Tier.of(amount);
        if (!settings.enabled) return;
        if (settings.popups && amount >= settings.popupMin) popups.add(name, amount, System.nanoTime());
        if (settings.animations && tier != null) shows.add(tier, name, amount);
    }

    private static boolean onDonut() {
        ServerData server = Minecraft.getInstance().getCurrentServer();
        return server != null && server.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    private void testTwo() {
        String me = Minecraft.getInstance().getUser().getName();
        add(me, 10e6);
        add("Notch", 1e6);
    }

    /** Turning something off also removes what is already on screen or waiting. */
    private void applySettings() {
        if (!settings.enabled || !settings.animations) shows.clear();
        if (!settings.enabled || !settings.popups) popups.clear();
        if (!settings.enabled) auctions.cancel();
    }

    private void render(GuiGraphics g) {
        if (!settings.enabled) return;
        McCanvas canvas = new McCanvas(g);
        long now = System.nanoTime();
        for (Shows.Show show : shows.update(now, settings.sameTime)) {
            float t = show.time(now);
            if (settings.sounds) sounds(show, t);
            Animations.draw(canvas, show.tier, show.name, show.amount, t, show.slot + (auctions.running() ? 2 : 0));
        }
        auctions.render(g);
        int top = 4;
        if (settings.sessionTotal && total > 0) {
            String line = "Received: " + Payments.format(total);
            int w = Minecraft.getInstance().font.width(line) + 8;
            canvas.rect(4, 4, 4 + w, 18, 0xA0101018);
            canvas.text(line, 4 + w / 2, 7, 1f, 0xFF7CFF6B);
            if (settings.popupsLeft) top = 22;    // don't cover the total
        }
        popups.draw(canvas, now, settings.popupsLeft, settings.popupSeconds, top); // stays on top
    }

    private void sounds(Shows.Show show, float t) {
        switch (show.tier) {
            case FIREWORKS -> {
                if (show.soundStep < 9 && t >= 0.6f + show.soundStep * 0.5f) {
                    play(SoundEvents.FIREWORK_ROCKET_BLAST, 1f);
                    show.soundStep++;
                }
            }
            case ROCKET -> {
                if (show.soundStep == 0) { play(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6f); show.soundStep++; }
                else if (show.soundStep == 1 && t >= 0.8f) { play(SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8f); show.soundStep++; }
            }
            case BLACK_HOLE -> {
                if (show.soundStep == 0) { play(SoundEvents.PORTAL_TRIGGER, 0.8f); show.soundStep++; }
                else if (show.soundStep == 1 && t >= 6.2f) { play(SoundEvents.GENERIC_EXPLODE.value(), 1.4f); show.soundStep++; }
            }
            case NUKE -> {
                if (show.soundStep < 4 && t >= show.soundStep * 0.5f) { play(SoundEvents.ANVIL_LAND, 1.8f); show.soundStep++; }
                else if (show.soundStep == 4 && t >= 2f) { play(SoundEvents.GENERIC_EXPLODE.value(), 0.5f); show.soundStep++; }
                else if (show.soundStep == 5 && t >= 2.4f) { play(SoundEvents.GENERIC_EXPLODE.value(), 0.7f); show.soundStep++; }
            }
        }
    }

    // Tab list first. Otherwise Minecraft looks the name up in the background and
    // shows a default skin until it arrives (or for good, e.g. Bedrock names).
    private static PlayerSkin skin(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() != null) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(name);
            if (info != null) return info.getSkin();
        }
        return mc.playerSkinRenderCache()
                .getOrDefault(ResolvableProfile.createUnresolved(name))
                .playerSkin();
    }

    private void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 0.8f * settings.volume / 100f));
    }

    private record McCanvas(GuiGraphics g) implements Canvas {
        public void head(String name, int x, int y, int size) {
            PlayerFaceRenderer.draw(g, skin(name), x, y, size);
        }
        public int width() { return g.guiWidth(); }
        public int height() { return g.guiHeight(); }
        public void rect(int x1, int y1, int x2, int y2, int argb) { g.fill(x1, y1, x2, y2, argb); }
        public void text(String s, int centerX, int y, float scale, int argb) {
            g.pose().pushMatrix();
            g.pose().translate(centerX, y);
            g.pose().scale(scale, scale);
            g.drawCenteredString(Minecraft.getInstance().font, s, 0, 0, argb);
            g.pose().popMatrix();
        }
    }
}
