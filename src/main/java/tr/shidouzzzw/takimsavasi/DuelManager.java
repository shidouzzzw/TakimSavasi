package tr.shidouzzzw.takimsavasi;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.util.ItemParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DuelManager {
    public enum State { WAITING_READY, COUNTDOWN, FIGHTING }

    private static class DuelRequest {
        final UUID challenger;
        final UUID target;
        final long expiresAt;

        DuelRequest(UUID challenger, UUID target, long expiresAt) {
            this.challenger = challenger;
            this.target = target;
            this.expiresAt = expiresAt;
        }
    }

    public static class Duel {
        final UUID a;
        final UUID b;
        State state = State.WAITING_READY;
        final Set<UUID> ready = new HashSet<>();
        BukkitTask task;

        Duel(UUID a, UUID b) {
            this.a = a;
            this.b = b;
        }

        UUID other(UUID uuid) {
            return uuid.equals(a) ? b : a;
        }

        boolean has(UUID uuid) {
            return a.equals(uuid) || b.equals(uuid);
        }
    }

    private final TakimSavasiPlugin plugin;
    private final Map<UUID, DuelRequest> requests = new HashMap<>();
    private final Map<UUID, Duel> duels = new HashMap<>();
    private final Map<UUID, String> pendingRespawn = new HashMap<>();

    public DuelManager(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    public Duel getDuel(UUID uuid) {
        return duels.get(uuid);
    }

    public Duel getDuel(Player player) {
        return duels.get(player.getUniqueId());
    }

    public boolean isInDuel(UUID uuid) {
        return duels.containsKey(uuid);
    }

    public boolean isInDuel(Player player) {
        return duels.containsKey(player.getUniqueId());
    }

    public boolean challenge(Player challenger, Player target) {
        Lang lang = plugin.lang();
        if (challenger.getUniqueId().equals(target.getUniqueId())) {
            lang.send(challenger, "duello.kendine");
            return false;
        }
        TeamConfig cTeam = plugin.teamManager().teamOf(challenger);
        TeamConfig tTeam = plugin.teamManager().teamOf(target);
        if (cTeam == null || tTeam == null) {
            lang.send(challenger, "duello.takimsiz");
            return false;
        }
        if (cTeam.getId().equals(tTeam.getId())) {
            lang.send(challenger, "duello.ayni-takim");
            return false;
        }
        if (isInDuel(challenger) || isInDuel(target)) {
            lang.send(challenger, "duello.mesgul");
            return false;
        }
        long now = System.currentTimeMillis();
        requests.entrySet().removeIf(e -> e.getValue().expiresAt < now);
        if (requests.containsKey(target.getUniqueId())) {
            lang.send(challenger, "duello.davet-var");
            return false;
        }
        for (DuelRequest r : requests.values()) {
            if (r.challenger.equals(challenger.getUniqueId()) || r.target.equals(challenger.getUniqueId())) {
                lang.send(challenger, "duello.bekleyen-davet");
                return false;
            }
        }
        int seconds = Math.max(5, plugin.getConfig().getInt("duello.davet-suresi-saniye", 60));
        DuelRequest request = new DuelRequest(challenger.getUniqueId(), target.getUniqueId(), now + seconds * 1000L);
        requests.put(target.getUniqueId(), request);
        lang.send(challenger, "duello.gonderildi", "oyuncu", target.getName(), "sure", String.valueOf(seconds));
        lang.send(target, "duello.davet-geldi", "takim", cTeam.getDisplayName(), "oyuncu", challenger.getName(), "sure", String.valueOf(seconds));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            DuelRequest current = requests.get(target.getUniqueId());
            if (current != request) return;
            requests.remove(target.getUniqueId());
            Player c = Bukkit.getPlayer(challenger.getUniqueId());
            Player t = Bukkit.getPlayer(target.getUniqueId());
            if (c != null) lang.send(c, "duello.davet-suresi-doldu");
            if (t != null) lang.send(t, "duello.davet-suresi-doldu");
        }, seconds * 20L);
        return true;
    }

    public void accept(Player target) {
        Lang lang = plugin.lang();
        DuelRequest request = requests.get(target.getUniqueId());
        if (request == null) {
            lang.send(target, "duello.davet-yok");
            return;
        }
        requests.remove(target.getUniqueId());
        if (request.expiresAt < System.currentTimeMillis()) {
            lang.send(target, "duello.davet-suresi-doldu");
            Player c = Bukkit.getPlayer(request.challenger);
            if (c != null) lang.send(c, "duello.davet-suresi-doldu");
            return;
        }
        Player challenger = Bukkit.getPlayer(request.challenger);
        if (challenger == null || !challenger.isOnline()) {
            lang.send(target, "duello.oyuncu-cevrimdisi");
            return;
        }
        TeamConfig cTeam = plugin.teamManager().teamOf(challenger);
        TeamConfig tTeam = plugin.teamManager().teamOf(target);
        if (cTeam == null || tTeam == null) {
            lang.send(target, "duello.takimsiz");
            return;
        }
        if (cTeam.getId().equals(tTeam.getId())) {
            lang.send(target, "duello.ayni-takim");
            return;
        }
        if (isInDuel(challenger) || isInDuel(target)) {
            lang.send(target, "duello.mesgul");
            return;
        }
        startDuel(challenger, target);
    }

    public void deny(Player target) {
        Lang lang = plugin.lang();
        DuelRequest request = requests.remove(target.getUniqueId());
        if (request == null) {
            lang.send(target, "duello.davet-yok");
            return;
        }
        lang.send(target, "duello.reddedildi");
        Player challenger = Bukkit.getPlayer(request.challenger);
        if (challenger != null) lang.send(challenger, "duello.davet-reddedildi", "oyuncu", target.getName());
    }

    private void startDuel(Player a, Player b) {
        Lang lang = plugin.lang();
        Location spawnA = plugin.getDuelSpawn(0);
        Location spawnB = plugin.getDuelSpawn(1);
        if (spawnA == null || spawnB == null) {
            lang.send(a, "duello.iptal", "sebep", "Arena ayarli degil");
            lang.send(b, "duello.iptal", "sebep", "Arena ayarli degil");
            return;
        }
        requests.values().removeIf(r -> r.challenger.equals(a.getUniqueId()) || r.target.equals(a.getUniqueId())
                || r.challenger.equals(b.getUniqueId()) || r.target.equals(b.getUniqueId()));
        Duel duel = new Duel(a.getUniqueId(), b.getUniqueId());
        duels.put(a.getUniqueId(), duel);
        duels.put(b.getUniqueId(), duel);
        prepareFighter(a);
        prepareFighter(b);
        a.teleport(spawnA);
        b.teleport(spawnB);
        lang.send(a, "duello.arenaya-girdin");
        lang.send(b, "duello.arenaya-girdin");
        sendTitle(a, lang.get("duello.arenaya-giris-baslik"), lang.get("duello.arenaya-giris-alt"));
        sendTitle(b, lang.get("duello.arenaya-giris-baslik"), lang.get("duello.arenaya-giris-alt"));
        int readySeconds = Math.max(10, plugin.getConfig().getInt("duello.hazir-suresi-saniye", 120));
        duel.task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Duel active = duels.get(duel.a);
            if (active == duel && duel.state == State.WAITING_READY) {
                cancelDuel(duel, "duello.hazir-suresi-doldu");
            }
        }, readySeconds * 20L);
    }

    private void prepareFighter(Player player) {
        try {
            player.closeInventory();
        } catch (Exception ignored) {
        }
        player.setFireTicks(0);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFallDistance(0f);
        try {
            player.setHealth(20.0);
        } catch (Exception ignored) {
        }
    }

    public void ready(Player player) {
        Lang lang = plugin.lang();
        Duel duel = duels.get(player.getUniqueId());
        if (duel == null) {
            lang.send(player, "duello.hazir-degil");
            return;
        }
        if (duel.state != State.WAITING_READY) {
            lang.send(player, "duello.hazir-zaten");
            return;
        }
        if (!duel.ready.add(player.getUniqueId())) {
            lang.send(player, "duello.hazir-zaten");
            return;
        }
        if (duel.ready.size() >= 2) {
            if (duel.task != null) {
                duel.task.cancel();
                duel.task = null;
            }
            duelMessage(duel, "duello.hazir-herkes");
            startCountdown(duel);
        } else {
            duelMessage(duel, "duello.hazir-bekleniyor", "oyuncu", player.getName(), "hazir", String.valueOf(duel.ready.size()), "toplam", "2");
        }
    }

    private void startCountdown(Duel duel) {
        int seconds = Math.max(0, plugin.getConfig().getInt("duello.geri-sayim-saniye", 5));
        if (seconds == 0) {
            beginFight(duel);
            return;
        }
        duel.state = State.COUNTDOWN;
        duel.task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            int left = seconds;

            @Override
            public void run() {
                if (duels.get(duel.a) != duel) return;
                if (left <= 0) {
                    if (duel.task != null) duel.task.cancel();
                    duel.task = null;
                    beginFight(duel);
                    return;
                }
                duelMessage(duel, "duello.geri-sayim", "sn", String.valueOf(left));
                String title = plugin.lang().get("duello.geri-sayim-baslik");
                String subtitle = plugin.lang().get("duello.geri-sayim-alt", "sn", String.valueOf(left));
                Player a = Bukkit.getPlayer(duel.a);
                Player b = Bukkit.getPlayer(duel.b);
                if (a != null) sendTitle(a, title, subtitle);
                if (b != null) sendTitle(b, title, subtitle);
                left--;
            }
        }, 0L, 20L);
    }

    private void beginFight(Duel duel) {
        duel.state = State.FIGHTING;
        int maxSeconds = Math.max(30, plugin.getConfig().getInt("duello.max-sure-saniye", 300));
        duelMessage(duel, "duello.basladi");
        String title = plugin.lang().get("duello.basladi-baslik");
        String subtitle = plugin.lang().get("duello.basladi-alt");
        Player a = Bukkit.getPlayer(duel.a);
        Player b = Bukkit.getPlayer(duel.b);
        if (a != null) sendTitle(a, title, subtitle);
        if (b != null) sendTitle(b, title, subtitle);
        duel.task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (duels.get(duel.a) == duel && duel.state == State.FIGHTING) finishDraw(duel);
        }, maxSeconds * 20L);
    }

    public boolean shouldCancelDamage(Player attacker, Player victim) {
        Duel victimDuel = duels.get(victim.getUniqueId());
        Duel attackerDuel = attacker == null ? null : duels.get(attacker.getUniqueId());
        if (victimDuel == null && attackerDuel == null) return false;
        if (victimDuel == null || attackerDuel == null || victimDuel != attackerDuel) return true;
        return victimDuel.state != State.FIGHTING;
    }

    public boolean handleDeath(Player victim, PlayerDeathEvent event) {
        Duel duel = duels.get(victim.getUniqueId());
        if (duel == null) return false;
        if (duel.state != State.FIGHTING) {
            cancelDuel(duel, "duello.duello-bitti");
            return false;
        }
        UUID winnerId = duel.other(victim.getUniqueId());
        Player winner = Bukkit.getPlayer(winnerId);
        event.deathMessage(null);
        boolean takeItems = plugin.getConfig().getBoolean("duello.kaybeden-esyalari-kazanana", true);
        if (takeItems) {
            List<ItemStack> copies = new ArrayList<>();
            for (ItemStack item : victim.getInventory().getContents()) {
                if (item != null && !item.getType().isAir()) copies.add(item.clone());
            }
            victim.getInventory().clear();
            victim.getInventory().setArmorContents(null);
            victim.getInventory().setItemInOffHand(null);
            event.getDrops().clear();
            event.setKeepInventory(false);
            if (winner != null) {
                for (ItemStack item : copies) {
                    Map<Integer, ItemStack> left = winner.getInventory().addItem(item);
                    for (ItemStack drop : left.values()) {
                        winner.getWorld().dropItemNaturally(winner.getLocation(), drop);
                    }
                }
                plugin.lang().send(winner, "duello.esya-alindi");
            }
        }
        pendingRespawn.put(victim.getUniqueId(), plugin.teamManager().teamIdOf(victim.getUniqueId()));
        finishWithWinner(duel, winner, victim);
        return true;
    }

    private void finishWithWinner(Duel duel, Player winner, Player loser) {
        removeDuel(duel);
        Lang lang = plugin.lang();
        if (loser != null) {
            lang.send(loser, "duello.kaybettin");
            sendTitle(loser, lang.get("duello.kaybettin-baslik"), lang.get("duello.kaybettin-alt"));
            plugin.questManager().addProgress(loser, QuestManager.QuestType.DUELLO_OYNA, 1);
        }
        if (winner != null && winner.isOnline()) {
            lang.send(winner, "duello.kazandin");
            sendTitle(winner, lang.get("duello.kazandin-baslik"), lang.get("duello.kazandin-alt"));
            plugin.questManager().addProgress(winner, QuestManager.QuestType.DUELLO_KAZAN, 1);
            plugin.questManager().addProgress(winner, QuestManager.QuestType.OYUNCU_OLDUR, 1);
            plugin.questManager().addProgress(winner, QuestManager.QuestType.DUELLO_OYNA, 1);
            giveRewards(winner);
            scheduleReturn(winner);
        }
    }

    private void giveRewards(Player winner) {
        FileConfiguration cfg = plugin.getConfig();
        List<String> rawItems = cfg.getStringList("duello.odul-esyalari");
        List<ItemStack> items = ItemParser.parseList(rawItems);
        for (ItemStack item : items) {
            Map<Integer, ItemStack> left = winner.getInventory().addItem(item);
            for (ItemStack drop : left.values()) {
                winner.getWorld().dropItemNaturally(winner.getLocation(), drop);
            }
        }
        if (!items.isEmpty()) plugin.lang().send(winner, "duello.odul-alindi", "odul", ItemParser.describe(rawItems));
        for (String cmd : cfg.getStringList("duello.odul-komutlari")) {
            String parsed = cmd.replace("%oyuncu%", winner.getName());
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
            } catch (Exception ex) {
                plugin.getLogger().warning("Duello odul komutu hata verdi: " + parsed);
            }
        }
    }

    private void scheduleReturn(Player winner) {
        int delay = Math.max(0, plugin.getConfig().getInt("duello.kazanan-donus-saniye", 3));
        if (delay == 0) {
            plugin.teamManager().teleportToTeamSpawn(winner);
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (winner.isOnline()) plugin.teamManager().teleportToTeamSpawn(winner);
        }, delay * 20L);
    }

    private void finishDraw(Duel duel) {
        removeDuel(duel);
        duelMessage(duel, "duello.sure-bitti");
        Player a = Bukkit.getPlayer(duel.a);
        Player b = Bukkit.getPlayer(duel.b);
        if (a != null) {
            plugin.questManager().addProgress(a, QuestManager.QuestType.DUELLO_OYNA, 1);
            plugin.teamManager().teleportToTeamSpawn(a);
        }
        if (b != null) {
            plugin.questManager().addProgress(b, QuestManager.QuestType.DUELLO_OYNA, 1);
            plugin.teamManager().teleportToTeamSpawn(b);
        }
    }

    public void cancelDuel(Duel duel, String messageKey, String... ph) {
        removeDuel(duel);
        duelMessage(duel, messageKey, ph);
        Player a = Bukkit.getPlayer(duel.a);
        Player b = Bukkit.getPlayer(duel.b);
        if (a != null) plugin.teamManager().teleportToTeamSpawn(a);
        if (b != null) plugin.teamManager().teleportToTeamSpawn(b);
    }

    public void cancelAll() {
        while (!duels.isEmpty()) {
            Duel duel = duels.values().iterator().next();
            cancelDuel(duel, "duello.duello-bitti");
        }
        requests.clear();
    }

    private void removeDuel(Duel duel) {
        if (duel.task != null) {
            duel.task.cancel();
            duel.task = null;
        }
        duels.remove(duel.a, duel);
        duels.remove(duel.b, duel);
    }

    private void duelMessage(Duel duel, String key, String... ph) {
        Player a = Bukkit.getPlayer(duel.a);
        Player b = Bukkit.getPlayer(duel.b);
        if (a != null) plugin.lang().send(a, key, ph);
        if (b != null) plugin.lang().send(b, key, ph);
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        requests.entrySet().removeIf(e -> e.getValue().challenger.equals(uuid) || e.getValue().target.equals(uuid));
        pendingRespawn.remove(uuid);
        Duel duel = duels.get(uuid);
        if (duel == null) return;
        UUID winnerId = duel.other(uuid);
        Player winner = Bukkit.getPlayer(winnerId);
        removeDuel(duel);
        if (winner != null && winner.isOnline()) {
            plugin.lang().send(winner, "duello.rakip-ayrildi");
            plugin.lang().send(winner, "duello.kazandin");
            sendTitle(winner, plugin.lang().get("duello.kazandin-baslik"), plugin.lang().get("duello.kazandin-alt"));
            plugin.questManager().addProgress(winner, QuestManager.QuestType.DUELLO_KAZAN, 1);
            plugin.questManager().addProgress(winner, QuestManager.QuestType.DUELLO_OYNA, 1);
            giveRewards(winner);
            scheduleReturn(winner);
        }
    }

    public String getPendingRespawnTeam(UUID uuid) {
        return pendingRespawn.get(uuid);
    }

    public void clearPendingRespawn(UUID uuid) {
        pendingRespawn.remove(uuid);
    }

    public void shutdown() {
        for (Duel duel : duels.values()) {
            if (duel.task != null) duel.task.cancel();
        }
        duels.clear();
        requests.clear();
        pendingRespawn.clear();
    }

    private void sendTitle(Player player, String title, String subtitle) {
        try {
            player.sendTitle(title, subtitle, 5, 40, 10);
        } catch (Exception ignored) {
        }
    }
}
