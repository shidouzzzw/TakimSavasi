package tr.shidouzzzw.takimsavasi.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ItemParser {
    private ItemParser() {
    }

    public static ItemStack parse(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String[] parts = raw.trim().split(":");
        Material material = Material.matchMaterial(parts[0].trim().toUpperCase(Locale.ROOT));
        if (material == null || !material.isItem()) return null;
        int amount = 1;
        if (parts.length > 1) {
            try {
                amount = Integer.parseInt(parts[1].trim());
            } catch (NumberFormatException ignored) {
            }
        }
        amount = Math.max(1, Math.min(amount, Math.max(1, material.getMaxStackSize())));
        return new ItemStack(material, amount);
    }

    public static List<ItemStack> parseList(List<String> rawList) {
        List<ItemStack> out = new ArrayList<>();
        if (rawList == null) return out;
        for (String raw : rawList) {
            ItemStack item = parse(raw);
            if (item != null) out.add(item);
        }
        return out;
    }

    public static String describe(List<String> rawList) {
        if (rawList == null || rawList.isEmpty()) return "-";
        return String.join(", ", rawList);
    }
}
