package xmas;

import java.security.SecureRandom;
import java.util.*;

/** One running giveaway or auction. */
final class Event {
    private static final Random RANDOM = new SecureRandom();
    final boolean auction;
    String game = "join", question = "", answer = "", winner;
    final String prize;
    final Set<String> entries = new LinkedHashSet<>();
    long endsAt;
    double bid;
    String bidder;
    boolean over;

    Event(boolean auction, String prize, int seconds, double startBid) {
        this.auction = auction;
        this.prize = prize;
        this.bid = startBid;
        this.endsAt = System.currentTimeMillis() + seconds * 1000L;
    }

    /** Turns a giveaway into a mini game: number, scramble, math or trivia. */
    Event game(String type) {
        game = type;
        if (type.equals("number")) {
            answer = "" + (1 + RANDOM.nextInt(100));
            question = "Guess my number from 1 to 100";
        } else if (type.equals("math")) {
            int a = 6 + RANDOM.nextInt(20), b = 3 + RANDOM.nextInt(10), c = 1 + RANDOM.nextInt(50);
            answer = "" + (a * b + c);
            question = "Solve " + a + " x " + b + " + " + c;
        } else if (type.equals("scramble")) {
            String[] words = {"snowman", "reindeer", "present", "chimney", "stocking", "mistletoe", "sleigh", "gingerbread"};
            answer = words[RANDOM.nextInt(words.length)];
            List<Character> letters = new ArrayList<>();
            for (char ch : answer.toCharArray()) letters.add(ch);
            StringBuilder mixed = new StringBuilder();
            do {
                Collections.shuffle(letters, RANDOM);
                mixed.setLength(0);
                letters.forEach(mixed::append);
            } while (mixed.toString().equals(answer));
            question = "Unscramble " + mixed;
        } else if (type.equals("trivia")) {
            String[][] q = {{"How many days are in Advent calendars, usually?", "24"},
                {"What mob drops gunpowder and explodes?", "creeper"},
                {"How many obsidian are in a minimum nether portal?", "10"},
                {"What plant do people kiss under at Christmas?", "mistletoe"},
                {"What do you use to shear sheep?", "shears"}};
            String[] pick = q[RANDOM.nextInt(q.length)];
            question = pick[0];
            answer = pick[1];
        }
        return this;
    }

    long secondsLeft() { return Math.max(0, (endsAt - System.currentTimeMillis() + 999) / 1000); }

    void read(String player, String message) {
        if (over || secondsLeft() == 0) return;
        String[] words = message.trim().split("\\s+");
        if (!auction && !game.equals("join")) {
            if (words.length == 2 && words[0].equalsIgnoreCase("!g") && words[1].equalsIgnoreCase(answer)) {
                winner = player;
                endsAt = System.currentTimeMillis();
            }
        } else if (!auction) {
            if (words.length == 1 && words[0].equalsIgnoreCase("!join")) entries.add(player);
        } else if (words.length == 2 && words[0].equalsIgnoreCase("!bid")) {
            double amount = Money.parse(words[1]);
            if (amount > 0 && (bidder == null ? amount >= bid : amount > bid)) {
                bid = amount;
                bidder = player;
                // Anti-snipe: a late bid leaves at least 10 seconds.
                endsAt = Math.max(endsAt, System.currentTimeMillis() + 10_000);
            }
        }
    }

    String announcement() {
        if (!game.equals("join")) return "[Xmas Game] " + prize + " | " + question + " | answer with !g <answer>";
        return auction
            ? "[Xmas Auction] " + prize + " | start " + Money.format(bid) + " | type !bid <amount>"
            : "[Xmas Giveaway] " + prize + " | free entry, type !join";
    }

    String result() {
        if (auction) return bidder == null ? "Auction over, no bids for " + prize
                : "Sold! " + prize + " to " + bidder + " for " + Money.format(bid) + ". Merry Christmas!";
        if (!game.equals("join")) return winner == null ? "Time's up! The answer was " + answer
                : "Ho ho ho! " + winner + " got it (" + answer + ") and wins " + prize + "!";
        if (entries.isEmpty()) return "Giveaway over, nobody joined.";
        List<String> all = new ArrayList<>(entries);
        return "Ho ho ho! " + all.get(RANDOM.nextInt(all.size())) + " wins " + prize + "!";
    }
}
