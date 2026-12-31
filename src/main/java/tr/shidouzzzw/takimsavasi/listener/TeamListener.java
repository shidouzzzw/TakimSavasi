package tr.shidouzzzw.takimsavasi.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import tr.shidouzzzw.takimsavasi.QuestManager;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;

public class TeamListener implements Listener {
    private final TakimSavasiPlugin plugin;

    public TeamListener(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = resolveAttacker(event);
        if (plugin.duelManager().shouldCancelDamage(attacker, victim)) {
            event.setCancelled(true);
            return;
        }
        if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) return;
        TeamConfig attackerTeam = plugin.teamManager().teamOf(attacker);
        TeamConfig victimTeam = plugin.teamManager().teamOf(victim);
        if (attackerTeam != null && victimTeam != null
                && attackerTeam.getId().equals(victimTeam.getId())
                && !attackerTeam.isFriendlyFire()) {
            event.setCancelled(true);
        }
    }

    private Player resolveAttacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) return player;
        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) return shooter;
        return null;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onAnyDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (event instanceof EntityDamageByEntityEvent) return;
        if (plugin.duelManager().isInDuel(victim)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (plugin.duelManager().handleDeath(victim, event)) return;
        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            TeamConfig killerTeam = plugin.teamManager().teamOf(killer);
            TeamConfig victimTeam = plugin.teamManager().teamOf(victim);
            if (killerTeam != null && victimTeam != null && !killerTeam.getId().equals(victimTeam.getId())) {
                plugin.questManager().addProgress(killer, QuestManager.QuestType.OYUNCU_OLDUR, 1);
            }
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        String teamId = plugin.duelManager().getPendingRespawnTeam(player.getUniqueId());
        if (teamId == null) return;
        plugin.duelManager().clearPendingRespawn(player.getUniqueId());
        TeamConfig team = plugin.teamManager().getTeam(teamId);
        Location loc = team == null ? null : team.getSpawn();
        if (loc != null) event.setRespawnLocation(loc);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            try {
                player.sendTitle(plugin.lang().get("duello.kaybettin-baslik"), plugin.lang().get("duello.kaybettin-alt"), 5, 40, 10);
            } catch (Exception ignored) {
            }
        }, 1L);
    }
}
