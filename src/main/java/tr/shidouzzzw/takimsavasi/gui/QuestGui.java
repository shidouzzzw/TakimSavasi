package tr.shidouzzzw.takimsavasi.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import tr.shidouzzzw.takimsavasi.QuestManager;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.util.ItemBuilder;
import tr.shidouzzzw.takimsavasi.util.ItemParser;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class QuestGui implements InventoryHolder {
    private final Inventory inventory;
    private final Map<Integer, String> questSlots = new LinkedHashMap<>();

    public QuestGui(TakimSavasiPlugin plugin, Player player) {
        String title = Text.color(plugin.lang().raw("gorev.baslik"));
        this.inventory = Bukkit.createInventory(this, 27, title);
        Material glass = Material.matchMaterial(plugin.getConfig().getString("takim.menu-cam", "GRAY_STAINED_GLASS_PANE").toUpperCase(Locale.ROOT));
        if (glass == null) glass = Material.GRAY_STAINED_GLASS_PANE;
        ItemStack filler = new ItemBuilder(glass).name(" ").build();
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);

        int slot = 10;
        for (QuestManager.QuestDef def : plugin.questManager().getQuests()) {
            if (slot > 16) break;
            int progress = plugin.questManager().getProgress(player.getUniqueId(), def.getId());
            if (progress > def.getTarget()) progress = def.getTarget();
            boolean claimed = plugin.questManager().isClaimed(player.getUniqueId(), def.getId());
            String statusKey = claimed ? "gorev.durum-alindi" : (progress >= def.getTarget() ? "gorev.durum-tamam" : "gorev.durum-devam");
            List<String> lore = new ArrayList<>();
            lore.add(plugin.lang().rawApplied("gorev.aciklama", "aciklama", def.getDescription()));
            lore.add(plugin.lang().rawApplied("gorev.ilerleme", "ilerleme", String.valueOf(progress), "hedef", String.valueOf(def.getTarget())));
            lore.add(plugin.lang().rawApplied("gorev.odul", "odul", ItemParser.describe(def.getRewardItems())));
            lore.add("&8&m              ");
            lore.add(plugin.lang().raw(statusKey));
            ItemBuilder builder = new ItemBuilder(def.getIcon()).name(def.getName()).lore(lore);
            if (!claimed && progress >= def.getTarget()) builder.glow();
            inventory.setItem(slot, builder.build());
            questSlots.put(slot, def.getId());
            slot += 1;
        }
    }

    public String getQuestAt(int slot) {
        return questSlots.get(slot);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
