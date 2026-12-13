package com.moneyfx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Runs the auction in game: the spinning item, the timer and the results. */
public final class AuctionHouse {
    private static final int STAND_ID = -77_001;   // negative so it can't clash with a server entity

    private final Settings settings;
    public ItemStack item = ItemStack.EMPTY;
    private Auction auction;
    private ArmorStand stand;
    private Vec3 spot;
    private float angle;

    public AuctionHouse(Settings settings) { this.settings = settings; }

    public boolean running() { return auction != null; }

    public void start() {
        Minecraft mc = Minecraft.getInstance();
        if (running() || item.isEmpty() || mc.player == null) return;
        Vec3 look = mc.player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize().scale(3);
        spot = mc.player.position().add(flat);       // 3 blocks in front of you
        auction = new Auction(settings.auctionSeconds, System.nanoTime());
        say("Auction started for " + itemName() + ". Payments now count as bids.");
    }

    public void cancel() {
        if (!running()) return;
        list("Auction cancelled.");
        stop();
    }

    public void pay(String name, double amount) {
        if (running() && auction.pay(name, amount, System.nanoTime())) {
            say("Last second payment! Timer reset to " + settings.auctionSeconds + "s.");
        }
    }

    /** Called every client tick (20 times a second). */
    public void tick(Minecraft mc) {
        if (!running()) return;
        if (mc.level == null) {          // left the server
            stop();
            return;
        }
        long now = System.nanoTime();
        if (auction.over(now)) {
            Auction.Bid win = auction.winner(settings.lastPayerWins);
            list(win == null ? "Auction over. Nobody paid."
                    : win.name() + " WINS " + itemName() + " with " + Payments.format(win.total()) + "!");
            stop();
            return;
        }
        if (stand == null || stand.level() != mc.level || stand.isRemoved()) spawn(mc);

        float old = angle;
        angle += 6f;                     // one turn every 3 seconds
        stand.setYRot(angle);
        stand.yRotO = old;
        stand.yBodyRot = angle;
        stand.yBodyRotO = old;
        stand.yHeadRot = angle;
        stand.yHeadRotO = old;

        int left = auction.secondsLeft(now);
        String color = left <= Auction.SNIPE_SECONDS ? "§c§l" : "§e§l";
        stand.setCustomName(Component.literal(color + clock(left)));
    }

    // An invisible armor stand wearing the item. It only exists on your screen.
    private void spawn(Minecraft mc) {
        stand = new ArmorStand(mc.level, spot.x, spot.y, spot.z) {
            @Override
            public boolean isPickable() { return false; }     // clicks go straight through it

            @Override
            public boolean isAttackable() { return false; }
        };
        stand.setId(STAND_ID);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        stand.setCustomNameVisible(true);
        stand.setItemSlot(EquipmentSlot.HEAD, item.copy());
        mc.level.addEntity(stand);
    }

    private void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (stand != null && mc.level != null && stand.level() == mc.level) {
            mc.level.removeEntity(STAND_ID, Entity.RemovalReason.DISCARDED);
        }
        stand = null;
        auction = null;
    }

    /** The panel at the top of the screen. */
    public void render(GuiGraphics g) {
        if (!running()) return;
        Minecraft mc = Minecraft.getInstance();
        List<Auction.Bid> top = auction.ranking();
        int rows = Math.min(3, top.size());
        int left = auction.secondsLeft(System.nanoTime());
        int cx = g.guiWidth() / 2;
        g.fill(cx - 70, 4, cx + 70, 46 + Math.max(1, rows) * 10, 0xC0101018);
        g.drawCenteredString(mc.font, clock(left), cx, 8, left <= Auction.SNIPE_SECONDS ? 0xFFFF5555 : 0xFFFFD54A);
        g.renderItem(item, cx - 8, 19);
        g.renderItemDecorations(mc.font, item, cx - 8, 19);
        g.drawCenteredString(mc.font, itemName(), cx, 36, 0xFFFFFFFF);
        if (rows == 0) g.drawCenteredString(mc.font, "Pay me to bid!", cx, 46, 0xFFAAAAAA);
        for (int i = 0; i < rows; i++) {
            Auction.Bid bid = top.get(i);
            g.drawCenteredString(mc.font, (i + 1) + ". " + bid.name() + " " + Payments.format(bid.total()),
                    cx, 46 + i * 10, i == 0 ? 0xFF7CFF6B : 0xFFDDDDDD);
        }
    }

    private String itemName() {
        return (item.getCount() > 1 ? item.getCount() + "x " : "") + item.getHoverName().getString();
    }

    private static String clock(int seconds) {
        return seconds / 60 + ":" + String.format("%02d", seconds % 60);
    }

    /** Result line plus every bidder's total, so you can pay people back. */
    private void list(String headline) {
        say(headline);
        for (Auction.Bid bid : auction.ranking()) say("  " + bid.name() + " paid " + Payments.format(bid.total()));
    }

    private static void say(String text) {           // only you see this
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("§6[MoneyFX] §f" + text), false);
    }
}
