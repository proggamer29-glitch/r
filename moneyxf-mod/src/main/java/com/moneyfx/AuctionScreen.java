package com.moneyfx;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Search every item in the game, pick one, set the timer, press start. */
public class AuctionScreen extends Screen {
    private static final int COLUMNS = 9, PER_PAGE = 45;

    private final Settings settings;
    private final AuctionHouse house;
    private final List<ItemStack> all = new ArrayList<>();
    private final List<ItemStack> found = new ArrayList<>();
    private final List<Button> cells = new ArrayList<>();
    private String search = "";
    private int page;

    public AuctionScreen(Settings settings, AuctionHouse house) {
        super(Component.literal("Auction"));
        this.settings = settings;
        this.house = house;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item != Items.AIR) all.add(new ItemStack(item));
        }
    }

    private int top() { return height / 2 - 118; }

    private int cellX(int cell) { return width / 2 - 98 + (cell % COLUMNS) * 22; }

    private int cellY(int cell) { return top() + 30 + (cell / COLUMNS) * 22; }

    @Override
    protected void init() {
        int left = width / 2 - 100, y = top();

        EditBox box = new EditBox(font, left, y + 10, 200, 16, Component.literal("Search"));
        box.setValue(search);
        box.setHint(Component.literal("Search all items..."));
        box.setResponder(text -> {
            search = text;
            page = 0;
            filter();
        });
        addRenderableWidget(box);
        setInitialFocus(box);

        cells.clear();
        for (int i = 0; i < PER_PAGE; i++) {
            int cell = i;
            Button button = Button.builder(Component.empty(), b -> pick(cell))
                    .bounds(cellX(i), cellY(i), 20, 20).build();
            cells.add(addRenderableWidget(button));
        }
        add("<", left, y + 142, 30, () -> turn(-1));
        add(">", left + 170, y + 142, 30, () -> turn(1));

        add("-60s", left, y + 174, 40, () -> time(-60));
        add("-10s", left + 42, y + 174, 40, () -> time(-10));
        add("+10s", left + 118, y + 174, 40, () -> time(10));
        add("+60s", left + 160, y + 174, 40, () -> time(60));

        add("Change amount", left, y + 196, 99, this::changeAmount);
        add("Use held item", left + 101, y + 196, 99, () -> {
            // keeps enchantments and custom names
            if (!house.running() && minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty()) {
                house.item = minecraft.player.getMainHandItem().copy();
            }
        });

        addRenderableWidget(Button.builder(winnerLabel(), b -> {
            settings.lastPayerWins = !settings.lastPayerWins;
            settings.save();
            b.setMessage(winnerLabel());
        }).bounds(left, y + 218, 94, 20).build());
        add(house.running() ? "Cancel" : "Start", left + 96, y + 218, 52, () -> {
            if (house.running()) {
                house.cancel();
                rebuildWidgets();
            } else if (!house.item.isEmpty() && settings.enabled) {
                house.start();
                onClose();
            }
        });
        add("Close", left + 150, y + 218, 50, this::onClose);

        filter();
    }

    private void add(String label, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, y, width, 20).build());
    }

    private void filter() {
        String want = search.toLowerCase(Locale.ROOT).trim();
        found.clear();
        for (ItemStack stack : all) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(want) || id.contains(want)) {
                found.add(stack);
            }
        }
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < cells.size(); i++) {
            cells.get(i).visible = page * PER_PAGE + i < found.size();
            cells.get(i).active = !house.running();
        }
    }

    private int pages() { return Math.max(1, (found.size() + PER_PAGE - 1) / PER_PAGE); }

    private void turn(int by) {
        page = Math.floorMod(page + by, pages());
        refresh();
    }

    private void pick(int cell) {
        int index = page * PER_PAGE + cell;
        if (!house.running() && index < found.size()) house.item = found.get(index).copy();
    }

    private void changeAmount() {
        if (house.running() || house.item.isEmpty()) return;
        int next = Settings.next(house.item.getCount(), 1, 2, 4, 8, 16, 32, 64);
        house.item.setCount(next > house.item.getMaxStackSize() ? 1 : next);
    }

    private void time(int change) {
        settings.auctionSeconds = Math.max(20, Math.min(3600, settings.auctionSeconds + change));
        settings.save();
    }

    private Component winnerLabel() {
        return Component.literal(settings.lastPayerWins ? "Last to pay" : "Most paid");
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2, y = top();
        g.drawCenteredString(font, "Pick the item to auction", cx, y, 0xFFFFD54A);
        String label = "Page " + (page + 1) + " / " + pages();
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < found.size(); i++) {
            ItemStack stack = found.get(page * PER_PAGE + i);
            g.renderItem(stack, cellX(i) + 2, cellY(i) + 2);
            if (cells.get(i).isMouseOver(mouseX, mouseY)) label = stack.getHoverName().getString();
        }
        g.drawCenteredString(font, label, cx, y + 148, 0xFFFFFFFF);
        String picked = house.item.isEmpty() ? "Nothing picked"
                : "Picked: " + house.item.getCount() + "x " + house.item.getHoverName().getString();
        g.drawCenteredString(font, picked, cx, y + 164, 0xFF7CFF6B);
        g.drawCenteredString(font, settings.auctionSeconds + "s", cx, y + 180, 0xFFFFFFFF);
    }
}
