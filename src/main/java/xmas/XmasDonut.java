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
            .then(literal("giveaway").then(argument("seconds", IntegerArgumentType.integer(10, 3600))
                .then(argument("prize", StringArgumentType.greedyString()).executes(c -> {
                    start(new Event(false, StringArgumentType.getString(c, "prize"),
                            IntegerArgumentType.getInteger(c, "seconds"), 0));
                    return 1;
                }))))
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
    private void offer(String text, String toSend) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var line = Component.literal("[Xmas] " + text).withStyle(ChatFormatting.GREEN);
        if (toSend != null) line.append(Component.literal(" [CLICK TO ANNOUNCE]").withStyle(s ->
                s.withColor(ChatFormatting.RED).withBold(true).withClickEvent(new ClickEvent.SuggestCommand(toSend))));
        player.sendSystemMessage(line);
    }
}
