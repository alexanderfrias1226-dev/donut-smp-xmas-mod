package xmas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Red and green panel with falling snow. */
final class Hud {
    static void draw(GuiGraphicsExtractor g, Tracker t, Event e, boolean snow) {
        Font font = Minecraft.getInstance().font;
        int x = 6, y = 6, w = 170, h = e == null ? 52 : 90;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFFFFD54A);
        g.fill(x, y, x + w, y + h, 0xE0103D22);
        g.fill(x, y, x + w, y + 14, 0xFFB3202A);
        g.text(font, "* Christmas Donut *", x + 32, y + 3, 0xFFFFFFFF);
        g.text(font, "Earned: " + Money.format(t.earned), x + 5, y + 18, 0xFF7CFF8A);
        g.text(font, "Spent: " + Money.format(t.spent), x + 5, y + 29, 0xFFFF8A8A);
        g.text(font, "Profit: " + Money.format(t.earned - t.spent), x + 5, y + 40, 0xFFFFD54A);
        if (e != null) {
            g.text(font, font.plainSubstrByWidth((e.auction ? "Auction: " : "Gift: ") + e.prize, w - 10), x + 5, y + 55, 0xFFFFFFFF);
            g.text(font, e.auction
                    ? "Top: " + Money.format(e.bid) + (e.bidder == null ? " (start)" : " " + e.bidder)
                    : e.game.equals("join") ? "Entries: " + e.entries.size() : "Mini game: " + e.game, x + 5, y + 66, 0xFFFFFFFF);
            g.text(font, e.over ? "Finished" : "Time left: " + e.secondsLeft() + "s", x + 5, y + 77, 0xFFFFD54A);
        }
        if (snow) {
            long time = System.currentTimeMillis();
            for (int i = 0; i < 18; i++) {
                int sx = x + (i * 47) % (w - 2);
                int sy = y + (int) ((time / (60 + i % 5 * 15) + i * 29) % (h - 2));
                g.fill(sx, sy, sx + 2, sy + 2, 0x99FFFFFF);
            }
        }
    }
}
