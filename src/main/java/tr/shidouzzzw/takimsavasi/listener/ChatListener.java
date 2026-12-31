package tr.shidouzzzw.takimsavasi.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.model.TeamRank;
import tr.shidouzzzw.takimsavasi.util.Text;

public class ChatListener implements Listener {
    private final TakimSavasiPlugin plugin;

    public ChatListener(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!plugin.authManager().isAuthenticated(player)) {
            event.setCancelled(true);
            plugin.lang().send(player, "genel.giris-yapmadan");
            return;
        }
        event.setCancelled(true);
        String message = PlainTextComponentSerializer.plainText().serialize(event.message()).replace("\u00a7", "");
        Bukkit.getScheduler().runTask(plugin, () -> broadcast(player, message));
    }

    private void broadcast(Player player, String message) {
        if (!player.isOnline()) return;
        TeamConfig team = plugin.teamManager().teamOf(player);
        String built;
        if (team != null) {
            TeamRank rank = plugin.teamManager().rankOf(player.getUniqueId());
            String prefix = rank == null ? "" : rank.getColoredPrefix();
            String crown = plugin.teamManager().isLeader(player.getUniqueId()) && team.isCrown() ? Text.color(team.getCrownPrefix()) : "";
            String coloredName = Text.color(Text.apply(team.getNameFormat(), "oyuncu", player.getName(), "takim", team.getDisplayName(), "rutbe", prefix));
            built = Text.color(Text.apply(team.getChatFormat(),
                    "rutbe", prefix,
                    "tac", crown,
                    "oyuncu", coloredName,
                    "takim", team.getDisplayName(),
                    "etiket", team.getShortTag(),
                    "oyuncu_adi", player.getName()));
        } else {
            built = Text.color(Text.apply(plugin.getConfig().getString("sohbet.varsayilan-format", "&7{oyuncu}&f: {mesaj}"), "oyuncu", player.getName()));
        }
        String line = built.replace("{mesaj}", message);
        Bukkit.getConsoleSender().sendMessage(line);
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.sendMessage(line);
        }
    }
}
