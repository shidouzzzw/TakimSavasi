package tr.shidouzzzw.takimsavasi.model;

import org.bukkit.ChatColor;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.ItemMeta;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TeamConfig {
    private final String id;
    private final String displayName;
    private final String shortTag;
    private final ChatColor color;
    private final boolean glow;
    private final boolean friendlyFire;
    private final boolean crown;
    private final String crownPrefix;
    private final int maxMembers;
    private final String leaderRankId;
    private final int menuSlot;
    private final String warpName;
    private final String spawnRaw;
    private final Material selectionMaterial;
    private final List<String> selectionPatterns;
    private final String selectionName;
    private final List<String> selectionLore;
    private final Material menuBannerMaterial;
    private final List<String> menuBannerPatterns;
    private final String menuBannerName;
    private final List<String> menuDescription;
    private final String chatFormat;
    private final String nameFormat;
    private final Map<String, TeamRank> ranks = new LinkedHashMap<>();
    private final String defaultRankId;

    public TeamConfig(String id, ConfigurationSection sec, boolean defaultGlow, boolean defaultFriendlyFire) {
        this.id = id;
        this.displayName = Text.color(sec.getString("gorunen-ad", "&f" + id));
        this.shortTag = sec.getString("kisa-etiket", id.toUpperCase(Locale.ROOT));
        ChatColor parsedColor;
        try {
            parsedColor = ChatColor.valueOf(sec.getString("renk", "WHITE").trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            parsedColor = ChatColor.WHITE;
        }
        if (!parsedColor.isColor()) parsedColor = ChatColor.WHITE;
        this.color = parsedColor;
        this.glow = sec.getBoolean("glow", defaultGlow);
        this.friendlyFire = sec.getBoolean("dost-atesi", defaultFriendlyFire);
        this.crown = sec.getBoolean("tac", true);
        this.crownPrefix = sec.getString("tac-oneki", "&6♛ ");
        this.maxMembers = Math.max(1, sec.getInt("max-uye", 20));
        String configuredLeader = sec.getString("lider-rutbe", "lider").toLowerCase(Locale.ROOT);
        this.menuSlot = sec.getInt("menu-slot", 11);
        this.warpName = sec.getString("warp-ad", id);
        this.spawnRaw = sec.getString("spawn", "");

        ConfigurationSection sel = sec.getConfigurationSection("secim-item");
        this.selectionMaterial = material(sel == null ? null : sel.getString("malzeme"), Material.PAPER);
        this.selectionPatterns = sel == null ? new ArrayList<>() : new ArrayList<>(sel.getStringList("desenler"));
        this.selectionName = sel == null ? "&f" + id : sel.getString("isim", "&f" + id);
        this.selectionLore = sel == null ? new ArrayList<>() : new ArrayList<>(sel.getStringList("aciklama"));

        ConfigurationSection ban = sec.getConfigurationSection("menu-bayrak");
        this.menuBannerMaterial = material(ban == null ? null : ban.getString("malzeme"), selectionMaterial);
        this.menuBannerPatterns = ban == null ? new ArrayList<>() : new ArrayList<>(ban.getStringList("desenler"));
        this.menuBannerName = ban == null ? displayName : ban.getString("isim", displayName);
        this.menuDescription = new ArrayList<>(sec.getStringList("menu-aciklama"));
        this.chatFormat = sec.getString("chat-formati", "&7{oyuncu}&f: {mesaj}");
        this.nameFormat = sec.getString("isim-formati", "&f{oyuncu}");

        ConfigurationSection ranksSec = sec.getConfigurationSection("rutbeler");
        if (ranksSec != null) {
            for (String key : ranksSec.getKeys(false)) {
                ConfigurationSection rs = ranksSec.getConfigurationSection(key);
                if (rs == null) continue;
                String rid = key.toLowerCase(Locale.ROOT);
                ranks.put(rid, new TeamRank(rid,
                        rs.getString("ad", key),
                        rs.getString("onek", ""),
                        rs.getInt("oncelik", 10),
                        rs.getBoolean("takimi-topla", false),
                        rs.getBoolean("rutbe-ver", false)));
            }
        }
        if (ranks.isEmpty()) {
            ranks.put("uye", new TeamRank("uye", "Uye", "&7[UYE] &r", 10, false, false));
        }
        this.leaderRankId = ranks.containsKey(configuredLeader) ? configuredLeader : highestRankId();
        String def = sec.getString("varsayilan-rutbe", "uye").toLowerCase(Locale.ROOT);
        if (!ranks.containsKey(def)) def = lowestRankId();
        this.defaultRankId = def;
    }

    private static Material material(String raw, Material fallback) {
        if (raw == null) return fallback;
        Material m = Material.matchMaterial(raw.trim().toUpperCase(Locale.ROOT));
        return m == null ? fallback : m;
    }

    private String highestRankId() {
        TeamRank best = null;
        for (TeamRank r : ranks.values()) {
            if (best == null || r.getPriority() > best.getPriority()) best = r;
        }
        return best == null ? "uye" : best.getId();
    }

    private String lowestRankId() {
        TeamRank worst = null;
        for (TeamRank r : ranks.values()) {
            if (worst == null || r.getPriority() < worst.getPriority()) worst = r;
        }
        return worst == null ? "uye" : worst.getId();
    }

    public List<TeamRank> sortedRanks() {
        List<TeamRank> list = new ArrayList<>(ranks.values());
        list.sort((a, b) -> Integer.compare(b.getPriority(), a.getPriority()));
        return list;
    }

    public TeamRank rankById(String rankId) {
        return rankId == null ? null : ranks.get(rankId.toLowerCase(Locale.ROOT));
    }

    private static ItemStack buildBanner(Material material, List<String> patterns, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(Text.color(name));
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>();
                for (String line : lore) colored.add(Text.color(line));
                meta.setLore(colored);
            }
            if (meta instanceof BannerMeta banner && patterns != null) {
                for (String line : patterns) {
                    if (line == null || !line.contains(":")) continue;
                    String[] parts = line.split(":");
                    if (parts.length != 2) continue;
                    try {
                        PatternType type = PatternType.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
                        DyeColor dye = DyeColor.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
                        banner.addPattern(new Pattern(dye, type));
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack buildSelectionItem(String members, String max, String leader, String glowText, String friendlyText) {
        String[] ph = {"takim", displayName, "etiket", shortTag, "uye", members, "max", max, "lider", leader, "glow", glowText, "dost-atesi", friendlyText, "warp", warpName};
        List<String> lore = new ArrayList<>();
        for (String line : selectionLore) lore.add(Text.apply(line, ph));
        return buildBanner(selectionMaterial, selectionPatterns, Text.apply(selectionName, ph), lore);
    }

    public ItemStack buildMenuBanner(String members, String max, String leader, String glowText, String friendlyText, String crownText, String warpDisplay) {
        String[] ph = {"takim", displayName, "etiket", shortTag, "uye", members, "max", max, "lider", leader, "glow", glowText, "dost-atesi", friendlyText, "tac", crownText, "warp", warpDisplay};
        List<String> lore = new ArrayList<>();
        for (String line : menuDescription) lore.add(Text.apply(line, ph));
        return buildBanner(menuBannerMaterial, menuBannerPatterns, Text.apply(menuBannerName, ph), lore);
    }

    public Location getSpawn() {
        return Text.parseLocation(spawnRaw);
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getShortTag() { return shortTag; }
    public ChatColor getColor() { return color; }
    public boolean isGlow() { return glow; }
    public boolean isFriendlyFire() { return friendlyFire; }
    public boolean isCrown() { return crown; }
    public String getCrownPrefix() { return crownPrefix; }
    public int getMaxMembers() { return maxMembers; }
    public String getLeaderRankId() { return leaderRankId; }
    public int getMenuSlot() { return menuSlot; }
    public String getWarpName() { return warpName; }
    public String getChatFormat() { return chatFormat; }
    public String getNameFormat() { return nameFormat; }
    public Map<String, TeamRank> getRanks() { return ranks; }
    public String getDefaultRankId() { return defaultRankId; }
}
