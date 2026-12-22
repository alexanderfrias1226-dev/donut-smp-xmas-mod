package xmas;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class Menu extends Screen {
    private final XmasDonut mod;
    private EditBox prize, seconds, startBid;
    private String error = "";

    Menu(XmasDonut mod) {
        super(Component.literal("Christmas Donut Menu"));
        this.mod = mod;
    }

    @Override
    protected void init() {
        int x = width / 2 - 102, y = height / 2 - 92;
        prize = box(x, y + 24, 204, "Prize or item", "");
        seconds = box(x, y + 58, 98, "Seconds", "60");
        startBid = box(x + 106, y + 58, 98, "Start bid", "100k");
        button("Join Giveaway", x, y + 84, () -> run("join"));
        button("Auction", x + 104, y + 84, () -> run("auction"));
        button("Guess Number", x, y + 108, () -> run("number"));
        button("Word Scramble", x + 104, y + 108, () -> run("scramble"));
        button("Quick Math", x, y + 132, () -> run("math"));
        button("Trivia", x + 104, y + 132, () -> run("trivia"));
        button("End Now", x, y + 156, () -> {
            if (mod.event != null && !mod.event.over) { onClose(); mod.finish(); }
        });
        button("Reset Tracker", x + 104, y + 156, () -> mod.tracker.reset());
        button("Panel On/Off", x, y + 180, () -> mod.hud = !mod.hud);
        button("Snow On/Off", x + 104, y + 180, () -> mod.snow = !mod.snow);
    }

    private EditBox box(int x, int y, int w, String label, String value) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.literal(label));
        b.setMaxLength(60);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    private void button(String label, int x, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, 100, 20).build());
    }

    private void run(String type) {
        boolean auction = type.equals("auction");
        int time;
        try { time = Integer.parseInt(seconds.getValue().trim()); }
        catch (NumberFormatException e) { time = 0; }
        double bid = auction ? Money.parse(startBid.getValue().trim()) : 0;
        if (prize.getValue().isBlank()) error = "Type a prize first";
        else if (time < 10 || time > 3600) error = "Seconds must be 10 to 3600";
        else if (bid < 0) error = "Start bid should look like 500k";
        else {
            Event next = new Event(auction, prize.getValue().trim(), time, bid);
            if (!auction) next.game(type);
            onClose();
            mod.start(next);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 110, y = height / 2 - 112;
        g.fill(x - 2, y - 2, x + 222, y + 238, 0xFFFFD54A);
        g.fill(x, y, x + 220, y + 236, 0xF0103D22);
        g.fill(x, y, x + 220, y + 18, 0xFFB3202A);
        g.centeredText(font, title, width / 2, y + 5, 0xFFFFFFFF);
        g.text(font, "Prize", x + 8, y + 33, 0xFFFFFFFF);
        g.text(font, "Seconds          Start bid (auction)", x + 8, y + 67, 0xFFFFFFFF);
        g.centeredText(font, error, width / 2, y + 224, 0xFFFF8A8A);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }
}
