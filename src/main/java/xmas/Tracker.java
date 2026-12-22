package xmas;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import java.util.regex.*;
import net.fabricmc.loader.api.FabricLoader;

/** Totals /pay messages. Patterns are anchored so player chat can't fake them. */
final class Tracker {
    // Edit these two if DonutSMP words its payment messages differently.
    private static final Pattern IN = Pattern.compile("^\\.?\\w{3,16} paid you \\$([\\d.,]+[KMBTkmbt]?)\\.?$");
    private static final Pattern OUT = Pattern.compile("^You paid \\.?\\w{3,16} \\$([\\d.,]+[KMBTkmbt]?)\\.?$");
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("xmasdonut.properties");
    double earned, spent;

    Tracker() {
        try (Reader r = Files.newBufferedReader(file)) {
            Properties p = new Properties();
            p.load(r);
            earned = Double.parseDouble(p.getProperty("earned", "0"));
            spent = Double.parseDouble(p.getProperty("spent", "0"));
        } catch (IOException | NumberFormatException ignored) { }
    }

    void read(String line) {
        Matcher in = IN.matcher(line), out = OUT.matcher(line);
        if (in.matches()) earned += Math.max(0, Money.parse(in.group(1)));
        else if (out.matches()) spent += Math.max(0, Money.parse(out.group(1)));
        else return;
        save();
    }

    void reset() { earned = spent = 0; save(); }

    private void save() {
        Properties p = new Properties();
        p.setProperty("earned", Double.toString(earned));
        p.setProperty("spent", Double.toString(spent));
        try (Writer w = Files.newBufferedWriter(file)) { p.store(w, "Christmas Donut Helper"); }
        catch (IOException e) { e.printStackTrace(); }
    }
}
