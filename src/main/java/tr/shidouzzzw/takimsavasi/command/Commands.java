package tr.shidouzzzw.takimsavasi.command;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import tr.shidouzzzw.takimsavasi.TakimSavasiPlugin;
import tr.shidouzzzw.takimsavasi.TeamManager;
import tr.shidouzzzw.takimsavasi.gui.QuestGui;
import tr.shidouzzzw.takimsavasi.gui.TeamMenuGui;
import tr.shidouzzzw.takimsavasi.gui.TeamSelectGui;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.model.TeamRank;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class Commands {
    private Commands() {
    }

    private static List<String> filter(List<String> options, String prefix) {
        List<String> out = new ArrayList<>();
        String lower = prefix.toLowerCase(Locale.ROOT);
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) out.add(option);
        }
        return out;
    }

    private static List<String> onlineNames() {
        List<String> names = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) names.add(player.getName());
        return names;
    }

    public static class Register implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Register(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "giris.zaten-girisli");
                return true;
            }
            if (args.length != 2) {
                plugin.lang().send(player, "giris.kullanim-kayit");
                return true;
            }
            int min = plugin.getConfig().getInt("giris.sifre-min-uzunluk", 4);
            int max = plugin.getConfig().getInt("giris.sifre-max-uzunluk", 32);
            String error = plugin.authManager().register(player, args[0], args[1]);
            if (error != null) {
                plugin.lang().send(player, error, "min", String.valueOf(min), "max", String.valueOf(max));
                return true;
            }
            plugin.lang().send(player, "giris.kayit-basarili");
            plugin.handleLoginSuccess(player);
            return true;
        }
    }

    public static class Login implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Login(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "giris.zaten-girisli");
                return true;
            }
            if (args.length != 1) {
                plugin.lang().send(player, "giris.kullanim-login");
                return true;
            }
            String error = plugin.authManager().login(player, args[0]);
            if (error != null) {
                plugin.lang().send(player, error);
                return true;
            }
            plugin.lang().send(player, "giris.giris-basarili");
            plugin.handleLoginSuccess(player);
            return true;
        }
    }

    public static class Takim implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Takim(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            if (plugin.teamManager().teamOf(player) == null) {
                plugin.lang().send(player, "takim.secim-acildi");
                new TeamSelectGui(plugin).open(player);
            } else {
                new TeamMenuGui(plugin, player).open(player);
            }
            return true;
        }
    }

    public static class Warp implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Warp(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            if (args.length == 0) {
                plugin.lang().send(player, "warp.liste", "liste", plugin.teamManager().warpList());
                return true;
            }
            TeamConfig team = plugin.teamManager().warpByName(args[0]);
            if (team == null) {
                plugin.lang().send(player, "warp.yok", "isim", args[0]);
                return true;
            }
            boolean member = team.getId().equals(plugin.teamManager().teamIdOf(player.getUniqueId()));
            if (!member && !player.hasPermission("takimsavasi.admin")) {
                plugin.lang().send(player, "warp.sadece-takim", "takim", team.getDisplayName());
                return true;
            }
            Location loc = team.getSpawn();
            if (loc == null) {
                plugin.lang().send(player, "warp.bolge-yok");
                return true;
            }
            player.teleport(loc);
            plugin.lang().send(player, "warp.isinlandin", "takim", team.getDisplayName());
            return true;
        }
    }

    public static class Topla implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Topla(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            TeamManager tm = plugin.teamManager();
            TeamConfig team = tm.teamOf(player);
            TeamRank rank = tm.rankOf(player.getUniqueId());
            if (team == null || rank == null || !rank.canGather()) {
                plugin.lang().send(player, "takim.topla-yetki-yok");
                return true;
            }
            int moved = 0;
            for (Player member : tm.onlineMembers(team.getId())) {
                if (member.getUniqueId().equals(player.getUniqueId())) continue;
                if (plugin.duelManager().isInDuel(member)) continue;
                member.teleport(player.getLocation());
                plugin.lang().send(member, "takim.topladi", "baskan", player.getName());
                moved++;
            }
            plugin.lang().send(player, "takim.topla-bildir");
            return true;
        }
    }

    public static class MeydanOku implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public MeydanOku(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            if (args.length != 1) {
                plugin.lang().send(player, "duello.kullanim");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                plugin.lang().send(player, "genel.oyuncu-bulunamadi", "oyuncu", args[0]);
                return true;
            }
            if (!plugin.authManager().isAuthenticated(target)) {
                plugin.lang().send(player, "genel.oyuncu-bulunamadi", "oyuncu", args[0]);
                return true;
            }
            plugin.duelManager().challenge(player, target);
            return true;
        }
    }

    public static class Kabul implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Kabul(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            plugin.duelManager().accept(player);
            return true;
        }
    }

    public static class Reddet implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Reddet(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            plugin.duelManager().deny(player);
            return true;
        }
    }

    public static class Hazir implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Hazir(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            plugin.duelManager().ready(player);
            return true;
        }
    }

    public static class Yardim implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Yardim(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            sender.sendMessage(plugin.lang().get("yardim.baslik"));
            for (String line : plugin.lang().getList("yardim.satirlar")) {
                sender.sendMessage(Text.color(line));
            }
            return true;
        }
    }

    public static class Gorev implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Gorev(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            new QuestGui(plugin, player).open(player);
            return true;
        }
    }

    public static class Rutbe implements CommandExecutor {
        private final TakimSavasiPlugin plugin;

        public Rutbe(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.lang().send(sender, "genel.sadece-oyuncu");
                return true;
            }
            if (!plugin.authManager().isAuthenticated(player)) {
                plugin.lang().send(player, "genel.giris-yapmadan");
                return true;
            }
            if (plugin.duelManager().isInDuel(player)) {
                plugin.lang().send(player, "genel.duello-sirasinda");
                return true;
            }
            TeamManager tm = plugin.teamManager();
            TeamConfig team = tm.teamOf(player);
            TeamRank actorRank = tm.rankOf(player.getUniqueId());
            if (team == null || actorRank == null) {
                plugin.lang().send(player, "takim.rutbe-yetki-yok");
                return true;
            }
            if (args.length == 0) {
                List<String> names = new ArrayList<>();
                for (TeamRank rank : team.sortedRanks()) names.add(rank.getColoredPrefix() + rank.getColoredName());
                if (names.isEmpty()) {
                    plugin.lang().send(player, "takim.rutbe-yok");
                } else {
                    plugin.lang().send(player, "takim.rutbe-listesi", "liste", String.join(" &7, ", names));
                }
                return true;
            }
            if (args.length < 2) {
                plugin.lang().send(player, "takim.rutbe-kullanim");
                return true;
            }
            if (!actorRank.canManageRanks()) {
                plugin.lang().send(player, "takim.rutbe-yetki-yok");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null) {
                plugin.lang().send(player, "genel.oyuncu-bulunamadi", "oyuncu", args[0]);
                return true;
            }
            if (target.getUniqueId().equals(player.getUniqueId())) {
                plugin.lang().send(player, "takim.rutbe-kendine");
                return true;
            }
            if (!team.getId().equals(tm.teamIdOf(target.getUniqueId()))) {
                plugin.lang().send(player, "takim.rutbe-ayni-takim-degil");
                return true;
            }
            TeamRank newRank = team.rankById(args[1]);
            if (newRank == null) {
                plugin.lang().send(player, "takim.rutbe-bilinmiyor", "rutbe", args[1]);
                return true;
            }
            TeamRank targetRank = tm.rankOf(target.getUniqueId());
            if (targetRank != null && targetRank.getPriority() >= actorRank.getPriority()) {
                plugin.lang().send(player, "takim.rutbe-ust");
                return true;
            }
            if (newRank.getPriority() >= actorRank.getPriority()) {
                plugin.lang().send(player, "takim.rutbe-ust");
                return true;
            }
            if (tm.setMemberRank(target.getUniqueId(), team.getId(), newRank.getId())) {
                plugin.lang().send(player, "takim.rutbe-verildi", "oyuncu", target.getName(), "rutbe", newRank.getColoredName());
                plugin.lang().send(target, "takim.rutbe-verildi", "oyuncu", target.getName(), "rutbe", newRank.getColoredName());
            }
            return true;
        }
    }

    public static class Admin implements CommandExecutor, TabCompleter {
        private final TakimSavasiPlugin plugin;

        public Admin(TakimSavasiPlugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
            if (!sender.hasPermission("takimsavasi.admin")) {
                plugin.lang().send(sender, "genel.yetki-yok");
                return true;
            }
            if (args.length == 0) {
                plugin.lang().send(sender, "ts.kullanim");
                return true;
            }
            String sub = args[0].toLowerCase(Locale.ROOT);
            switch (sub) {
                case "reload": {
                    plugin.reloadAll();
                    plugin.lang().send(sender, "ts.yeniden-yuklendi");
                    break;
                }
                case "setlobi": {
                    if (!(sender instanceof Player player)) {
                        plugin.lang().send(sender, "genel.sadece-oyuncu");
                        break;
                    }
                    plugin.getConfig().set("giris.lobi-konum", Text.formatLocation(player.getLocation()));
                    plugin.saveConfig();
                    plugin.lang().send(sender, "ts.lobi-ayarlandi");
                    break;
                }
                case "takimspawn": {
                    if (!(sender instanceof Player player)) {
                        plugin.lang().send(sender, "genel.sadece-oyuncu");
                        break;
                    }
                    if (args.length < 2) {
                        plugin.lang().send(sender, "ts.kullanim");
                        break;
                    }
                    TeamConfig team = plugin.teamManager().getTeam(args[1]);
                    if (team == null) {
                        plugin.lang().send(sender, "ts.gecersiz-takim", "takim", args[1]);
                        break;
                    }
                    plugin.updateTeamSpawn(team.getId(), Text.formatLocation(player.getLocation()));
                    plugin.lang().send(sender, "ts.takim-spawn-ayarlandi", "takim", team.getDisplayName());
                    break;
                }
                case "setarena": {
                    if (!(sender instanceof Player player)) {
                        plugin.lang().send(sender, "genel.sadece-oyuncu");
                        break;
                    }
                    if (args.length < 2 || (!args[1].equals("1") && !args[1].equals("2"))) {
                        plugin.lang().send(sender, "ts.kullanim");
                        break;
                    }
                    plugin.getConfig().set("duello.arena-spawn" + args[1], Text.formatLocation(player.getLocation()));
                    plugin.saveConfig();
                    plugin.lang().send(sender, "ts.arena-ayarlandi", "no", args[1]);
                    break;
                }
                case "rutbe": {
                    if (args.length < 4) {
                        plugin.lang().send(sender, "ts.kullanim");
                        break;
                    }
                    Player target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        plugin.lang().send(sender, "ts.oyuncu-cevrimdisi", "oyuncu", args[1]);
                        break;
                    }
                    TeamConfig team = plugin.teamManager().getTeam(args[2]);
                    if (team == null) {
                        plugin.lang().send(sender, "ts.gecersiz-takim", "takim", args[2]);
                        break;
                    }
                    TeamRank rank = team.rankById(args[3]);
                    if (rank == null) {
                        plugin.lang().send(sender, "ts.gecersiz-rutbe", "rutbe", args[3]);
                        break;
                    }
                    if (!team.getId().equals(plugin.teamManager().teamIdOf(target.getUniqueId()))) {
                        plugin.lang().send(sender, "takim.rutbe-ayni-takim-degil");
                        break;
                    }
                    if (!plugin.teamManager().setMemberRank(target.getUniqueId(), team.getId(), rank.getId())) {
                        plugin.lang().send(sender, "ts.gecersiz-rutbe", "rutbe", args[3]);
                        break;
                    }
                    plugin.lang().send(sender, "ts.rutbe-verildi", "oyuncu", target.getName(), "takim", team.getDisplayName(), "rutbe", rank.getColoredName());
                    break;
                }
                case "takimat": {
                    if (args.length < 3) {
                        plugin.lang().send(sender, "ts.kullanim");
                        break;
                    }
                    Player target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        plugin.lang().send(sender, "ts.oyuncu-cevrimdisi", "oyuncu", args[1]);
                        break;
                    }
                    if (args[2].equalsIgnoreCase("yok")) {
                        plugin.teamManager().forceTeam(target, null);
                        plugin.lang().send(sender, "ts.takimdan-cikarildi", "oyuncu", target.getName());
                        if (plugin.authManager().isAuthenticated(target)) {
                            plugin.lang().send(target, "takim.secim-acildi");
                            new TeamSelectGui(plugin).open(target);
                        }
                        break;
                    }
                    TeamConfig team = plugin.teamManager().getTeam(args[2]);
                    if (team == null) {
                        plugin.lang().send(sender, "ts.gecersiz-takim", "takim", args[2]);
                        break;
                    }
                    plugin.teamManager().forceTeam(target, team.getId());
                    plugin.teamManager().teleportToTeamSpawn(target);
                    plugin.lang().send(sender, "ts.takim-ayarlandi", "oyuncu", target.getName(), "takim", team.getDisplayName());
                    break;
                }
                case "sifirla": {
                    if (args.length < 2) {
                        plugin.lang().send(sender, "ts.kullanim");
                        break;
                    }
                    String name = args[1];
                    if (sender instanceof Player player && player.getName().equalsIgnoreCase(name)) {
                        plugin.lang().send(sender, "ts.kendini-sifirlayamazsin");
                        break;
                    }
                    UUID uuid = plugin.authManager().findUuidByName(name);
                    if (uuid == null) {
                        plugin.lang().send(sender, "ts.oyuncu-cevrimdisi", "oyuncu", name);
                        break;
                    }
                    plugin.authManager().resetPassword(uuid);
                    Player target = Bukkit.getPlayer(uuid);
                    if (target != null) {
                        plugin.teamManager().clearDisplay(target);
                        Location lobby = plugin.getLobbySpawn();
                        if (lobby != null) target.teleport(lobby);
                        plugin.lang().send(target, "giris.kayitli-degil", "oyuncu", target.getName());
                    }
                    plugin.lang().send(sender, "ts.sifirlandi", "oyuncu", name);
                    break;
                }
                case "duellobitir": {
                    plugin.duelManager().cancelAll();
                    plugin.lang().send(sender, "ts.duello-bitti");
                    break;
                }
                default: {
                    plugin.lang().send(sender, "ts.bilinmeyen-alt-komut", "alt", args[0]);
                    break;
                }
            }
            return true;
        }

        @Override
        public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
            if (!sender.hasPermission("takimsavasi.admin")) return Collections.emptyList();
            List<String> teams = new ArrayList<>(plugin.teamManager().getTeams().keySet());
            if (args.length == 1) {
                return filter(List.of("reload", "setlobi", "takimspawn", "setarena", "rutbe", "takimat", "sifirla", "duellobitir"), args[0]);
            }
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (args.length == 2) {
                if (sub.equals("takimspawn")) return filter(teams, args[1]);
                if (sub.equals("setarena")) return filter(List.of("1", "2"), args[1]);
                if (sub.equals("rutbe") || sub.equals("takimat") || sub.equals("sifirla")) return filter(onlineNames(), args[1]);
            }
            if (args.length == 3) {
                if (sub.equals("rutbe")) return filter(teams, args[2]);
                if (sub.equals("takimat")) {
                    List<String> options = new ArrayList<>(teams);
                    options.add("yok");
                    return filter(options, args[2]);
                }
            }
            if (args.length == 4 && sub.equals("rutbe")) {
                TeamConfig team = plugin.teamManager().getTeam(args[2]);
                if (team != null) return filter(new ArrayList<>(team.getRanks().keySet()), args[3]);
            }
            return Collections.emptyList();
        }
    }
}
