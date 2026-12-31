package tr.shidouzzzw.takimsavasi.util;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;

public final class Text {
    private Text() {
    }

    public static String color(String input) {
        if (input == null) return "";
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static List<String> color(List<String> input) {
        List<String> out = new ArrayList<>();
        if (input != null) {
            for (String s : input) out.add(color(s));
        }
        return out;
    }

    public static String strip(String input) {
        return ChatColor.stripColor(color(input));
    }

    public static String apply(String template, String... pairs) {
        String out = template == null ? "" : template;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            out = out.replace("{" + pairs[i] + "}", pairs[i + 1] == null ? "" : pairs[i + 1]);
        }
        return out;
    }

    public static String formatSeconds(long seconds) {
        if (seconds < 0) seconds = 0;
        long m = seconds / 60;
        long s = seconds % 60;
        if (m > 0) return m + "dk " + s + "sn";
        return s + "sn";
    }

    public static String formatLocation(Location loc) {
        return loc.getWorld().getName() + "," + loc.getX() + "," + loc.getY() + "," + loc.getZ() + "," + loc.getYaw() + "," + loc.getPitch();
    }

    public static Location parseLocation(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] p = raw.split(",");
        if (p.length < 4) return null;
        World world = Bukkit.getWorld(p[0].trim());
        if (world == null) return null;
        try {
            double x = Double.parseDouble(p[1].trim());
            double y = Double.parseDouble(p[2].trim());
            double z = Double.parseDouble(p[3].trim());
            float yaw = p.length > 4 ? Float.parseFloat(p[4].trim()) : 0f;
            float pitch = p.length > 5 ? Float.parseFloat(p[5].trim()) : 0f;
            return new Location(world, x, y, z, yaw, pitch);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
