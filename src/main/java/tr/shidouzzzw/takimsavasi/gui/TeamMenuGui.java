package tr.shidouzzzw.takimsavasi.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.TeamManager;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.model.TeamRank;
import tr.shidouzzzw.takimsavasi.util.ItemBuilder;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TeamMenuGui implements InventoryHolder {
    private final Inventory inventory;

    public TeamMenuGui(TakimSavasiPlugin plugin, Player player) {
        String title = Text.color(plugin.getConfig().getString("takim.takim-menusu-basligi", "&8Takim Menusu"));
        this.inventory = Bukkit.createInventory(this, 27, title);
        Material glass = Material.matchMaterial(plugin.getConfig().getString("takim.menu-cam", "GRAY_STAINED_GLASS_PANE").toUpperCase(Locale.ROOT));
        if (glass == null) glass = Material.GRAY_STAINED_GLASS_PANE;
        ItemStack filler = new ItemBuilder(glass).name(" ").build();
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);

        TeamManager tm = plugin.teamManager();
        TeamConfig team = tm.teamOf(player);
        if (team == null) return;

        String glow = team.isGlow() ? plugin.lang().raw("takim.acik") : plugin.lang().raw("takim.kapali");
        String friendly = team.isFriendlyFire() ? plugin.lang().raw("takim.acik") : plugin.lang().raw("takim.kapali");
        String crown = team.isCrown() ? plugin.lang().raw("takim.acik") : plugin.lang().raw("takim.kapali");
        String members = String.valueOf(tm.memberCount(team.getId()));
        String max = String.valueOf(team.getMaxMembers());

        inventory.setItem(4, team.buildMenuBanner(members, max, tm.leaderName(team.getId()), glow, friendly, crown, team.getWarpName()));

        List<String> warpLore = new ArrayList<>();
        warpLore.add(plugin.lang().raw(team.getSpawn() != null ? "takim.menu-warp-lore" : "takim.menu-warp-yok"));
        warpLore.add("&7Warp: &f" + team.getWarpName());
        inventory.setItem(10, new ItemBuilder(Material.ENDER_PEARL).name(plugin.lang().raw("takim.menu-warp-ad")).lore(warpLore).glow().build());

        List<String> memberLore = new ArrayList<>();
        List<Player> online = tm.onlineMembers(team.getId());
        if (online.isEmpty()) {
            memberLore.add(plugin.lang().raw("takim.menu-uyeler-bos"));
        } else {
            for (Player member : online) {
                TeamRank rank = tm.rankOf(member.getUniqueId());
                String rankText = rank == null ? "-" : rank.getColoredName();
                memberLore.add(plugin.lang().rawApplied("takim.menu-uyeler-satir", "oyuncu", member.getName(), "rutbe", rankText, "durum", "&aCevrimici"));
            }
        }
        memberLore.add(plugin.lang().rawApplied("takim.menu-uyeler-alt", "uye", members, "max", max));
        inventory.setItem(12, new ItemBuilder(Material.PLAYER_HEAD).name(plugin.lang().raw("takim.menu-uyeler-ad")).lore(memberLore).build());

        List<String> rankLore = new ArrayList<>();
        for (TeamRank rank : team.sortedRanks()) {
            rankLore.add(plugin.lang().rawApplied("takim.menu-rutbeler-satir", "rutbe", rank.getColoredPrefix() + rank.getColoredName(), "oncelik", String.valueOf(rank.getPriority())));
        }
        if (rankLore.isEmpty()) rankLore.add(plugin.lang().raw("takim.menu-rutbeler-bos"));
        inventory.setItem(14, new ItemBuilder(Material.NAME_TAG).name(plugin.lang().raw("takim.menu-rutbeler-ad")).lore(rankLore).build());

        List<String> leaveLore = new ArrayList<>();
        leaveLore.add(plugin.lang().raw("takim.menu-ayril-lore"));
        if (tm.isLeader(player.getUniqueId())) leaveLore.add(plugin.lang().raw("takim.menu-ayril-lider-lore"));
        inventory.setItem(16, new ItemBuilder(Material.BARRIER).name(plugin.lang().raw("takim.menu-ayril-ad")).lore(leaveLore).build());
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
