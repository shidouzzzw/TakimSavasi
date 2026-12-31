package tr.shidouzzzw.takimsavasi.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.util.ItemBuilder;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class TeamSelectGui implements InventoryHolder {
    private final Inventory inventory;
    private final Map<Integer, String> teamSlots = new LinkedHashMap<>();

    public TeamSelectGui(TakimSavasiPlugin plugin) {
        String title = Text.color(plugin.getConfig().getString("takim.menu-basligi", "&8Takim Sec"));
        this.inventory = Bukkit.createInventory(this, 27, title);
        Material glass = Material.matchMaterial(plugin.getConfig().getString("takim.menu-cam", "GRAY_STAINED_GLASS_PANE").toUpperCase(Locale.ROOT));
        if (glass == null) glass = Material.GRAY_STAINED_GLASS_PANE;
        ItemStack filler = new ItemBuilder(glass).name(" ").build();
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);
        for (TeamConfig team : plugin.teamManager().getTeams().values()) {
            int slot = Math.max(0, Math.min(inventory.getSize() - 1, team.getMenuSlot()));
            String glow = team.isGlow() ? plugin.lang().raw("takim.acik") : plugin.lang().raw("takim.kapali");
            String friendly = team.isFriendlyFire() ? plugin.lang().raw("takim.acik") : plugin.lang().raw("takim.kapali");
            ItemStack item = team.buildSelectionItem(
                    String.valueOf(plugin.teamManager().memberCount(team.getId())),
                    String.valueOf(team.getMaxMembers()),
                    plugin.teamManager().leaderName(team.getId()),
                    glow, friendly);
            inventory.setItem(slot, item);
            teamSlots.put(slot, team.getId());
        }
    }

    public String getTeamAt(int slot) {
        return teamSlots.get(slot);
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
