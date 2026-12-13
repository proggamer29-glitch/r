package com.moneyfx;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class MenuScreen extends Screen {
    private final Settings settings;
    private final Runnable changed, test, auction;

    public MenuScreen(Settings settings, Runnable changed, Runnable test, Runnable auction) {
        super(Component.literal("MoneyFX"));
        this.settings = settings;
        this.changed = changed;
        this.test = test;
        this.auction = auction;
    }

    @Override
    protected void init() {
        // left column: what you see and hear
        toggle(0, 0, () -> "Mod: " + onOff(settings.enabled), () -> settings.enabled = !settings.enabled);
        toggle(0, 1, () -> "Animations: " + onOff(settings.animations), () -> settings.animations = !settings.animations);
        toggle(0, 2, () -> "Two payments: " + (settings.sameTime ? "at once" : "take turns"),
                () -> settings.sameTime = !settings.sameTime);
        toggle(0, 3, () -> "Sounds: " + onOff(settings.sounds), () -> settings.sounds = !settings.sounds);
        toggle(0, 4, () -> "Volume: " + settings.volume + "%",
                () -> settings.volume = Settings.next(settings.volume, 25, 50, 75, 100));
        // right column: popups and DonutSMP
        toggle(1, 0, () -> "Popups: " + onOff(settings.popups), () -> settings.popups = !settings.popups);
        toggle(1, 1, () -> "Popup from: " + Payments.format(settings.popupMin),
                () -> settings.popupMin = Settings.next(settings.popupMin, 100_000, 500_000, 1_000_000, 10_000_000));
        toggle(1, 2, () -> "Popup side: " + (settings.popupsLeft ? "left" : "right"),
                () -> settings.popupsLeft = !settings.popupsLeft);
        toggle(1, 3, () -> "Popup time: " + settings.popupSeconds + "s",
                () -> settings.popupSeconds = Settings.next(settings.popupSeconds, 3, 6, 10));
        toggle(1, 4, () -> "Only on DonutSMP: " + onOff(settings.donutOnly), () -> settings.donutOnly = !settings.donutOnly);
        toggle(0, 5, () -> "Money counter: " + onOff(settings.sessionTotal), () -> settings.sessionTotal = !settings.sessionTotal);
        button(1, 5, "Test two payments", b -> {
            onClose();
            test.run();
        });
        button(0, 6, "Auction...", b -> {
            onClose();
            auction.run();
        });
        button(1, 6, "Done", b -> onClose());
    }

    private int top() { return height / 2 - 76; }

    private void toggle(int column, int row, Supplier<String> label, Runnable flip) {
        button(column, row, label.get(), b -> {
            flip.run();
            settings.save();
            changed.run();
            b.setMessage(Component.literal(label.get()));
        });
    }

    private void button(int column, int row, String label, Button.OnPress press) {
        addRenderableWidget(Button.builder(Component.literal(label), press)
                .bounds(width / 2 - 154 + column * 158, top() + row * 24, 150, 20).build());
    }

    private static String onOff(boolean on) { return on ? "ON" : "OFF"; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, height / 2 - 92, 0xFFFFD54A);
    }
}
