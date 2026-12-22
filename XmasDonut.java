package xmas;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.regex.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public class XmasDonut implements ClientModInitializer {
    // Matches "[rank] Name: message". Private messages don't match.
    private static final Pattern CHAT = Pattern.compile("^(?:\\S+ ){0,2}?(\\.?\\w{3,16})\\s*(?::|»)\\s+(.+)$");
    final Tracker tracker = new Tracker();
    Event event;
    boolean hud = true, snow = true;

    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xmasdonut.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_INSERT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) mc.gui.setScreen(new Menu(this));
        });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) read(msg.getString(), true); });
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, type, time) -> read(msg.getString(), false));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (event != null && !event.over && event.secondsLeft() == 0) finish();
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("xmasdonut", "panel"),
                (g, delta) -> { if (hud) Hud.draw(g, tracker, event, snow); });

        ClientCommandRegistrationCallback.EVENT.register((d, access) -> d.register(literal("xmas")
            .then(literal("auction").then(argument("seconds", IntegerArgumentType.integer(10, 3600))
                .then(argument("startbid", StringArgumentType.word())
                .then(argument("item", StringArgumentType.greedyString()).executes(c -> {
                    double bid = Money.parse(StringArgumentType.getString(c, "startbid"));
                    if (bid < 0) offer("Bad start bid. Try 500k or 2m.", null);
                    else start(new Event(true, StringArgumentType.getString(c, "item"),
                            IntegerArgumentType.getInteger(c, "seconds"), bid));
                    return 1;
                })))))
            .then(literal("end").executes(c -> { if (event != null && !event.over) finish(); return 1; }))
            .then(literal("reroll").executes(c -> {
                if (event != null && event.over && !event.auction && event.game.equals("join")) { String r = event.result(); offer(r, r); }
                return 1;
            }))
            .then(literal("cancel").executes(c -> { event = null; offer("Cleared.", null); return 1; }))
            .then(literal("reset").executes(c -> { tracker.reset(); offer("Tracker reset.", null); return 1; }))
            .then(literal("hud").executes(c -> { hud = !hud; return 1; }))
            .then(literal("snow").executes(c -> { snow = !snow; return 1; }))));
    }

    private void read(String line, boolean fromServer) {
        line = line.replaceAll("§.", "").trim();
        if (fromServer) tracker.read(line);
        Matcher m = CHAT.matcher(line);
        var player = Minecraft.getInstance().player;
        if (event != null && player != null && m.matches()
                && !m.group(1).equalsIgnoreCase(player.getName().getString()))
            event.read(m.group(1), m.group(2));
    }

    void start(Event next) {
        if (event != null && !event.over) { offer("Something is already running. /xmas end first.", null); return; }
        event = next;
        offer("Ready!", next.announcement());
    }

    void finish() {
        event.over = true;
        String result = event.result();
        offer(result, result);
    }

    /** Shows a local message. Nothing is sent unless YOU click and press Enter. */
    void offer(String text, String toSend) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var line = Component.literal("[Xmas] " + text).withStyle(ChatFormatting.GREEN);
        if (toSend != null) line.append(Component.literal(" [CLICK TO ANNOUNCE]").withStyle(s ->
                s.withColor(ChatFormatting.RED).withBold(true).withClickEvent(new ClickEvent.SuggestCommand(toSend))));
        player.sendSystemMessage(line);
    }
}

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
        button("Free Prize Wheel", x, y + 84, () -> minecraft.gui.setScreen(new Wheel(mod)));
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
        panel(g, x, y, 220, 236);
        g.centeredText(font, title, width / 2, y + 7, 0xFFFFD54A);
        g.text(font, "Prize", x + 8, y + 33, 0xFFFFFFFF);
        g.text(font, "Seconds          Start bid (auction)", x + 8, y + 67, 0xFFFFFFFF);
        g.centeredText(font, error, width / 2, y + 224, 0xFFFF8A8A);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    /** Candy cane border, red title bar and falling snow. */
    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int i = -4; i < w + 4; i += 6) {
            int c = Math.floorMod(i / 6, 2) == 0 ? 0xFFD62839 : 0xFFFFFFFF;
            g.fill(x + i, y - 4, x + Math.min(i + 6, w + 4), y, c);
            g.fill(x + i, y + h, x + Math.min(i + 6, w + 4), y + h + 4, c);
        }
        for (int j = 0; j < h; j += 6) {
            int c = (j / 6) % 2 == 0 ? 0xFFD62839 : 0xFFFFFFFF;
            g.fill(x - 4, y + j, x, y + Math.min(j + 6, h), c);
            g.fill(x + w, y + j, x + w + 4, y + Math.min(j + 6, h), c);
        }
        g.fill(x, y, x + w, y + h, 0xF20B2E1C);
        g.fill(x, y, x + w, y + 20, 0xFF9E1B28);
        g.fill(x, y + 20, x + w, y + 22, 0xFFFFD54A);
        long time = System.currentTimeMillis();
        for (int i = 0; i < 30; i++) {
            int sx = x + (i * 53) % (w - 2);
            int sy = y + 22 + (int) ((time / (50 + i % 5 * 18) + i * 31) % (h - 24));
            g.fill(sx, sy, sx + 2, sy + 2, 0x66FFFFFF);
        }
    }
}

/** Free prize wheel: you pick who gets the spin. */
final class Wheel extends Screen {
    private static final int[] COLORS = {0xFFD62839, 0xFF1F8A4C, 0xFFE0A100, 0xFF2D6FB7, 0xFF8E44AD, 0xFFE8E8E8};
    private final XmasDonut mod;
    private EditBox prizes, player;
    private List<String> list = new ArrayList<>(List.of("Diamonds", "Cake", "Elytra", "Golden Apple"));
    private long startedAt;
    private int win;
    private boolean spinning;
    private String message = "Separate prizes with commas";

    Wheel(XmasDonut mod) {
        super(Component.literal("Christmas Prize Wheel"));
        this.mod = mod;
    }

    @Override
    protected void init() {
        int x = width / 2 - 102, y = height / 2 - 112;
        prizes = box(x, y + 28, "Prizes", String.join(", ", list));
        player = box(x, y + 52, "Player name", "");
        player.setHint(Component.literal("Player name"));
        addRenderableWidget(Button.builder(Component.literal("Spin!"), b -> spin()).bounds(x, y + 212, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> minecraft.gui.setScreen(new Menu(mod)))
                .bounds(x + 104, y + 212, 100, 20).build());
    }

    private EditBox box(int x, int y, String label, String value) {
        EditBox b = new EditBox(font, x, y, 204, 18, Component.literal(label));
        b.setMaxLength(200);
        b.setValue(value);
        return addRenderableWidget(b);
    }

    private void spin() {
        if (spinning) return;
        List<String> next = new ArrayList<>();
        for (String s : prizes.getValue().split(",")) if (!s.isBlank()) next.add(s.trim());
        if (next.size() < 2 || next.size() > 12) { message = "Use 2 to 12 prizes"; return; }
        if (player.getValue().isBlank()) { message = "Type a player name"; return; }
        list = next;
        win = new SecureRandom().nextInt(list.size());
        startedAt = System.currentTimeMillis();
        spinning = true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 110, y = height / 2 - 112, cx = width / 2, cy = y + 134, r = 54;
        Menu.panel(g, x, y, 220, 236);
        g.centeredText(font, title, cx, y + 7, 0xFFFFD54A);

        double full = Math.PI * 2, slice = full / list.size();
        double progress = startedAt == 0 ? 0 : Math.min(1, (System.currentTimeMillis() - startedAt) / 4000.0);
        double end = full * 6 - (win + 0.5) * slice;
        double turn = end * (1 - Math.pow(1 - progress, 3));
        for (int dx = -r; dx < r; dx += 2) {
            for (int dy = -r; dy < r; dy += 2) {
                if (dx * dx + dy * dy > r * r) continue;
                double a = Math.atan2(dx + 1, -(dy + 1)) - turn;
                int i = (int) (((a % full) + full) % full / slice) % list.size();
                int color = COLORS[i % COLORS.length];
                if (i == list.size() - 1 && i % COLORS.length == 0) color = COLORS[1];
                g.fill(cx + dx, cy + dy, cx + dx + 2, cy + dy + 2, color);
            }
        }
        g.fill(cx - 5, cy - r - 8, cx + 5, cy - r - 2, 0xFFFFD54A);
        g.fill(cx - 2, cy - r - 2, cx + 2, cy - r + 6, 0xFFFFD54A);
        g.fill(cx - 6, cy - 6, cx + 6, cy + 6, 0xFFFFFFFF);

        double top = ((-turn % full) + full) % full;
        String under = list.get((int) (top / slice) % list.size());
        if (spinning && progress >= 1) {
            spinning = false;
            message = player.getValue().trim() + " wins " + list.get(win) + "!";
            String text = "[Xmas Wheel] " + message;
            mod.offer(text, text);
        }
        g.centeredText(font, spinning ? under : message, cx, y + 196, 0xFFFFFFFF);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }
}
