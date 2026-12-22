package xmas;

import java.util.Locale;

final class Money {
    /** "2.5m" -> 2500000. Returns -1 if it isn't a valid amount. */
    static double parse(String s) {
        s = s.toLowerCase(Locale.ROOT).replace("$", "").replace(",", "");
        if (!s.matches("\\d+(\\.\\d+)?[kmbt]?")) return -1;
        int i = "kmbt".indexOf(s.charAt(s.length() - 1));
        if (i < 0) return Double.parseDouble(s);
        return Double.parseDouble(s.substring(0, s.length() - 1)) * Math.pow(1000, i + 1);
    }

    static String format(double v) {
        String sign = v < 0 ? "-" : "";
        v = Math.abs(v);
        String[] u = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        return sign + "$" + String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "") + u[i];
    }
}
