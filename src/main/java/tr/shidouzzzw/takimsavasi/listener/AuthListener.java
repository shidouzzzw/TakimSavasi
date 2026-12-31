package tr.shidouzzzw.takimsavasi.listener;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;

public class AuthListener implements Listener {
    private final TakimSavasiPlugin plugin;

    public AuthListener(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.teamManager().preparePlayer(player);
        if (plugin.authManager().isRequired()) {
            Location lobby = plugin.getLobbySpawn();
            if (lobby != null) player.teleport(lobby);
            if (plugin.authManager().isRegistered(player.getUniqueId())) {
                plugin.lang().send(player, "giris.kayitli", "oyuncu", player.getName());
            } else {
                plugin.lang().send(player, "giris.kayitli-degil", "oyuncu", player.getName());
            }
        } else {
            plugin.authManager().authenticate(player);
            plugin.handleLoginSuccess(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.duelManager().handleQuit(player);
        plugin.teamManager().handleQuit(player);
        plugin.authManager().logout(player.getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) return;
        Player player = event.getPlayer();
        if (plugin.authManager().isAuthenticated(player)) return;
        if (event.getFrom().getBlockX() != event.getTo().getBlockX()
                || event.getFrom().getBlockY() != event.getTo().getBlockY()
                || event.getFrom().getBlockZ() != event.getTo().getBlockZ()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
            return;
        }
        if (plugin.isLobbyWorld(player.getWorld()) && plugin.getConfig().getBoolean("giris.lobide-hasar-kapali", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!plugin.authManager().isAuthenticated(player)
                || (plugin.isLobbyWorld(player.getWorld()) && plugin.getConfig().getBoolean("giris.lobi-aclik-kapali", true))) {
            event.setCancelled(true);
            player.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
            return;
        }
        if (plugin.isProtectedWorld(player.getWorld()) && !player.hasPermission("takimsavasi.admin")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
            return;
        }
        if (plugin.isProtectedWorld(player.getWorld()) && !player.hasPermission("takimsavasi.admin")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (!plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
            return;
        }
        if (event.getClickedBlock() != null && plugin.isProtectedWorld(player.getWorld()) && !player.hasPermission("takimsavasi.admin")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!plugin.authManager().isAuthenticated(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && !plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && !plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
        }
    }
}
