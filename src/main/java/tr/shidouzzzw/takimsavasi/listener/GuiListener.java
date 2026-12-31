package tr.shidouzzzw.takimsavasi.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.TeamManager;
import tr.shidouzzzw.takimsavasi.gui.QuestGui;
import tr.shidouzzzw.takimsavasi.gui.TeamMenuGui;
import tr.shidouzzzw.takimsavasi.gui.TeamSelectGui;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;

public class GuiListener implements Listener {
    private final TakimSavasiPlugin plugin;

    public GuiListener(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isPluginGui(InventoryHolder holder) {
        return holder instanceof TeamSelectGui || holder instanceof TeamMenuGui || holder instanceof QuestGui;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isPluginGui(event.getInventory().getHolder())) event.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!isPluginGui(holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) return;
        int slot = event.getRawSlot();
        if (holder instanceof TeamSelectGui select) {
            handleSelect(player, select, slot);
        } else if (holder instanceof TeamMenuGui) {
            handleMenu(player, slot);
        } else if (holder instanceof QuestGui quest) {
            handleQuest(player, quest, slot);
        }
    }

    private void handleSelect(Player player, TeamSelectGui gui, int slot) {
        String teamId = gui.getTeamAt(slot);
        if (teamId == null) return;
        player.closeInventory();
        if (!plugin.authManager().isAuthenticated(player)) {
            plugin.lang().send(player, "genel.giris-yapmadan");
            return;
        }
        if (plugin.duelManager().isInDuel(player)) {
            plugin.lang().send(player, "genel.duello-sirasinda");
            return;
        }
        TeamConfig existing = plugin.teamManager().teamOf(player);
        if (existing != null) {
            plugin.lang().send(player, "takim.zaten-takimda", "takim", existing.getDisplayName());
            return;
        }
        TeamConfig chosen = plugin.teamManager().getTeam(teamId);
        if (chosen == null) return;
        TeamManager.JoinResult result = plugin.teamManager().joinTeam(player, teamId);
        if (result == TeamManager.JoinResult.FULL) {
            plugin.lang().send(player, "takim.takim-dolu", "max", String.valueOf(chosen.getMaxMembers()));
        } else if (result == TeamManager.JoinResult.OK_LEADER) {
            plugin.lang().send(player, "takim.katildin-lider", "takim", chosen.getDisplayName());
            plugin.teamManager().teleportToTeamSpawn(player);
        } else if (result == TeamManager.JoinResult.OK) {
            plugin.lang().send(player, "takim.katildin", "takim", chosen.getDisplayName());
            plugin.teamManager().teleportToTeamSpawn(player);
        }
    }

    private void handleMenu(Player player, int slot) {
        if (slot == 10) {
            player.closeInventory();
            TeamConfig team = plugin.teamManager().teamOf(player);
            if (team == null) return;
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return;
            }
            if (plugin.teamManager().teleportToTeamSpawn(player)) {
                plugin.lang().send(player, "warp.isinlandin", "takim", team.getDisplayName());
            } else {
                plugin.lang().send(player, "warp.bolge-yok");
            }
        } else if (slot == 16) {
            player.closeInventory();
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return;
            }
            if (plugin.teamManager().teamOf(player) == null) return;
            plugin.teamManager().leaveTeam(player);
            plugin.lang().send(player, "takim.ayrildin");
            new TeamSelectGui(plugin).open(player);
        }
    }

    private void handleQuest(Player player, QuestGui gui, int slot) {
        String questId = gui.getQuestAt(slot);
        if (questId == null) return;
        plugin.questManager().claim(player, questId);
        player.closeInventory();
        plugin.questManager().openGui(player);
    }
}
