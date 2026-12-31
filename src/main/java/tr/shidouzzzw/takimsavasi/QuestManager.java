package tr.shidouzzzw.takimsavasi;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import tr.shidouzzzw.takimsavasi.gui.QuestGui;
import tr.shidouzzzw.takimsavasi.util.ItemParser;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class QuestManager {
    public enum QuestType { DUELLO_KAZAN, OYUNCU_OLDUR, DUELLO_OYNA }

    public static class QuestDef {
        private final String id;
        private final QuestType type;
        private final String name;
        private final String description;
        private final int target;
        private final Material icon;
        private final List<String> rewardItems;

        public QuestDef(String id, QuestType type, String name, String description, int target, Material icon, List<String> rewardItems) {
            this.id = id;
            this.type = type;
            this.name = name;
            this.description = description;
            this.target = target;
            this.icon = icon;
            this.rewardItems = rewardItems;
        }

        public String getId() { return id; }
        public QuestType getType() { return type; }
        public String getName() { return name; }
        public String getColoredName() { return Text.color(name); }
        public String getDescription() { return description; }
        public int getTarget() { return target; }
        public Material getIcon() { return icon; }
        public List<String> getRewardItems() { return rewardItems; }
    }

    private final TakimSavasiPlugin plugin;
    private final List<QuestDef> quests = new ArrayList<>();

    public QuestManager(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadDefs() {
        quests.clear();
        List<Map<?, ?>> list = plugin.getConfig().getMapList("gorevler.gunluk");
        for (Map<?, ?> entry : list) {
            try {
                Object idObj = entry.get("id");
                if (idObj == null) continue;
                String id = String.valueOf(idObj).toLowerCase(Locale.ROOT);
                QuestType type = QuestType.valueOf(String.valueOf(entry.get("tur")).toUpperCase(Locale.ROOT));
                Object nameObj = entry.get("ad");
                String name = nameObj == null ? id : String.valueOf(nameObj);
                Object descObj = entry.get("aciklama");
                String description = descObj == null ? "" : String.valueOf(descObj);
                int target = 1;
                Object targetObj = entry.get("hedef");
                if (targetObj instanceof Number num) target = Math.max(1, num.intValue());
                Object iconObj = entry.get("ikon");
                String iconRaw = iconObj == null ? "PAPER" : String.valueOf(iconObj);
                Material icon = Material.matchMaterial(iconRaw.toUpperCase(Locale.ROOT));
                if (icon == null) icon = Material.PAPER;
                List<String> rewards = new ArrayList<>();
                Object rewardObj = entry.get("odul-esyalari");
                if (rewardObj instanceof List<?> rewardList) {
                    for (Object o : rewardList) rewards.add(String.valueOf(o));
                }
                quests.add(new QuestDef(id, type, name, description, target, icon, rewards));
            } catch (Exception ex) {
                plugin.getLogger().warning("Gorev tanimi okunamadi: " + entry + " (" + ex.getMessage() + ")");
            }
        }
    }

    private String base(UUID uuid) {
        return "gorevler." + uuid + ".";
    }

    private String today() {
        return LocalDate.now().toString();
    }

    private void ensureToday(UUID uuid) {
        YamlConfiguration data = plugin.getDataStore().get();
        String base = base(uuid);
        if (!today().equals(data.getString(base + "tarih"))) {
            data.set(base + "tarih", today());
            data.set(base + "ilerleme", null);
            data.set(base + "alindi", null);
            plugin.getDataStore().save();
        }
    }

    public int getProgress(UUID uuid, String questId) {
        ensureToday(uuid);
        return plugin.getDataStore().get().getInt(base(uuid) + "ilerleme." + questId, 0);
    }

    public boolean isClaimed(UUID uuid, String questId) {
        ensureToday(uuid);
        return plugin.getDataStore().get().getStringList(base(uuid) + "alindi").contains(questId);
    }

    public QuestDef getQuest(String id) {
        for (QuestDef quest : quests) {
            if (quest.getId().equalsIgnoreCase(id)) return quest;
        }
        return null;
    }

    public List<QuestDef> getQuests() {
        return quests;
    }

    public void addProgress(Player player, QuestType type, int amount) {
        if (player == null || amount <= 0) return;
        ensureToday(player.getUniqueId());
        YamlConfiguration data = plugin.getDataStore().get();
        String base = base(player.getUniqueId());
        boolean changed = false;
        for (QuestDef def : quests) {
            if (def.getType() != type) continue;
            if (data.getStringList(base + "alindi").contains(def.getId())) continue;
            int current = data.getInt(base + "ilerleme." + def.getId(), 0);
            if (current >= def.getTarget()) continue;
            int next = Math.min(def.getTarget(), current + amount);
            data.set(base + "ilerleme." + def.getId(), next);
            changed = true;
            if (next >= def.getTarget()) {
                plugin.lang().send(player, "gorev.tamamlandi", "gorev", def.getColoredName());
            }
        }
        if (changed) plugin.getDataStore().save();
    }

    public boolean claim(Player player, String questId) {
        QuestDef def = getQuest(questId);
        if (def == null) return false;
        UUID uuid = player.getUniqueId();
        ensureToday(uuid);
        YamlConfiguration data = plugin.getDataStore().get();
        String base = base(uuid);
        List<String> claimed = new ArrayList<>(data.getStringList(base + "alindi"));
        if (claimed.contains(def.getId())) {
            plugin.lang().send(player, "gorev.zaten-alindi");
            return false;
        }
        int progress = data.getInt(base + "ilerleme." + def.getId(), 0);
        if (progress < def.getTarget()) {
            plugin.lang().send(player, "gorev.alinamaz");
            return false;
        }
        claimed.add(def.getId());
        data.set(base + "alindi", claimed);
        plugin.getDataStore().save();
        for (ItemStack item : ItemParser.parseList(def.getRewardItems())) {
            Map<Integer, ItemStack> left = player.getInventory().addItem(item);
            for (ItemStack drop : left.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
        plugin.lang().send(player, "gorev.alindi", "gorev", def.getColoredName());
        return true;
    }

    public void openGui(Player player) {
        new QuestGui(plugin, player).open(player);
    }
}
