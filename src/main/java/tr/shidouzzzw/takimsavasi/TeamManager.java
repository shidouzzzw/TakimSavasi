package tr.shidouzzzw.takimsavasi;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import tr.shidouzzzw.takimsavasi.model.TeamConfig;
import tr.shidouzzzw.takimsavasi.model.TeamRank;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class TeamManager {
    public enum JoinResult { OK, OK_LEADER, ALREADY_IN_TEAM, FULL, NO_TEAM }

    private final TakimSavasiPlugin plugin;
    private final Map<String, TeamConfig> teams = new LinkedHashMap<>();
    private final Map<UUID, String> playerTeams = new LinkedHashMap<>();
    private final Map<UUID, String> playerRanks = new LinkedHashMap<>();

    public TeamManager(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        teams.clear();
        playerTeams.clear();
        playerRanks.clear();

        File file = new File(plugin.getDataFolder(), "teams.yml");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        boolean defGlow = plugin.getConfig().getBoolean("takim.glow-varsayilan", true);
        boolean defFf = plugin.getConfig().getBoolean("takim.dost-atesi-varsayilan", false);
        for (String key : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(key);
            if (sec == null) continue;
            String id = key.toLowerCase(Locale.ROOT);
            teams.put(id, new TeamConfig(id, sec, defGlow, defFf));
        }

        ConfigurationSection players = plugin.getDataStore().get().getConfigurationSection("oyuncular");
        if (players != null) {
            for (String key : players.getKeys(false)) {
                UUID uuid;
                try {
                    uuid = UUID.fromString(key);
                } catch (IllegalArgumentException ex) {
                    continue;
                }
                String teamId = players.getString(key + ".takim");
                if (teamId == null) continue;
                teamId = teamId.toLowerCase(Locale.ROOT);
                TeamConfig team = teams.get(teamId);
                if (team == null) continue;
                String rankId = players.getString(key + ".rutbe", team.getDefaultRankId());
                if (team.rankById(rankId) == null) rankId = team.getDefaultRankId();
                playerTeams.put(uuid, teamId);
                playerRanks.put(uuid, rankId);
            }
        }
        setupScoreboard();
    }

    private String scoreboardTeamName(TeamConfig team) {
        String raw = "ts_" + team.getId();
        return raw.length() > 16 ? raw.substring(0, 16) : raw;
    }

    private void setupScoreboard() {
        if (Bukkit.getScoreboardManager() == null) return;
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        for (TeamConfig team : teams.values()) {
            Team st = sb.getTeam(scoreboardTeamName(team));
            if (st == null) st = sb.registerNewTeam(scoreboardTeamName(team));
            for (String entry : new ArrayList<>(st.getEntries())) st.removeEntry(entry);
            st.setColor(team.getColor());
        }
    }

    public TeamConfig getTeam(String id) {
        return id == null ? null : teams.get(id.toLowerCase(Locale.ROOT));
    }

    public Map<String, TeamConfig> getTeams() {
        return teams;
    }

    public TeamConfig teamOf(UUID uuid) {
        String id = playerTeams.get(uuid);
        return id == null ? null : teams.get(id);
    }

    public TeamConfig teamOf(Player player) {
        return teamOf(player.getUniqueId());
    }

    public String teamIdOf(UUID uuid) {
        return playerTeams.get(uuid);
    }

    public TeamRank rankOf(UUID uuid) {
        TeamConfig team = teamOf(uuid);
        if (team == null) return null;
        String rid = playerRanks.get(uuid);
        TeamRank rank = team.rankById(rid == null ? team.getDefaultRankId() : rid);
        return rank == null ? team.rankById(team.getDefaultRankId()) : rank;
    }

    public boolean isLeader(UUID uuid) {
        TeamConfig team = teamOf(uuid);
        TeamRank rank = rankOf(uuid);
        return team != null && rank != null && rank.getId().equals(team.getLeaderRankId());
    }

    public int memberCount(String teamId) {
        int count = 0;
        for (String id : playerTeams.values()) {
            if (id.equals(teamId)) count++;
        }
        return count;
    }

    public boolean hasLeader(String teamId) {
        TeamConfig team = getTeam(teamId);
        if (team == null) return false;
        for (Map.Entry<UUID, String> entry : playerTeams.entrySet()) {
            if (entry.getValue().equals(teamId) && team.getLeaderRankId().equals(playerRanks.get(entry.getKey()))) return true;
        }
        return false;
    }

    public List<Player> onlineMembers(String teamId) {
        List<Player> out = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (teamId.equals(teamIdOf(player.getUniqueId()))) out.add(player);
        }
        return out;
    }

    public String storedName(UUID uuid) {
        String name = plugin.getDataStore().get().getString("oyuncular." + uuid + ".ad");
        if (name != null) return name;
        String offline = Bukkit.getOfflinePlayer(uuid).getName();
        return offline == null ? "Bilinmeyen" : offline;
    }

    public String leaderName(String teamId) {
        TeamConfig team = getTeam(teamId);
        if (team == null) return plugin.lang().raw("takim.lideryok");
        for (Map.Entry<UUID, String> entry : playerTeams.entrySet()) {
            if (entry.getValue().equals(teamId) && team.getLeaderRankId().equals(playerRanks.get(entry.getKey()))) {
                return storedName(entry.getKey());
            }
        }
        return plugin.lang().raw("takim.lideryok");
    }

    private void persist(UUID uuid, String name, String teamId, String rankId) {
        String base = "oyuncular." + uuid + ".";
        plugin.getDataStore().get().set(base + "takim", teamId);
        plugin.getDataStore().get().set(base + "rutbe", rankId);
        if (name != null) plugin.getDataStore().get().set(base + "ad", name);
    }

    private void persistMember(UUID uuid, String name, String teamId, String rankId) {
        persist(uuid, name, teamId, rankId);
        plugin.getDataStore().save();
    }

    public JoinResult joinTeam(Player player, String teamId) {
        TeamConfig team = getTeam(teamId);
        if (team == null) return JoinResult.NO_TEAM;
        if (teamOf(player) != null) return JoinResult.ALREADY_IN_TEAM;
        if (memberCount(team.getId()) >= team.getMaxMembers()) return JoinResult.FULL;
        boolean leaderExists = hasLeader(team.getId());
        String rankId = leaderExists ? team.getDefaultRankId() : team.getLeaderRankId();
        playerTeams.put(player.getUniqueId(), team.getId());
        playerRanks.put(player.getUniqueId(), rankId);
        persistMember(player.getUniqueId(), player.getName(), team.getId(), rankId);
        applyDisplay(player);
        String members = String.valueOf(memberCount(team.getId()));
        String max = String.valueOf(team.getMaxMembers());
        for (Player online : onlineMembers(team.getId())) {
            if (online.getUniqueId().equals(player.getUniqueId())) continue;
            plugin.lang().send(online, "takim.yeni-uye", "takim", team.getDisplayName(), "oyuncu", player.getName(), "uye", members, "max", max);
        }
        return leaderExists ? JoinResult.OK : JoinResult.OK_LEADER;
    }

    public void leaveTeam(Player player) {
        removeMember(player.getUniqueId(), true);
        clearDisplay(player);
        plugin.getDataStore().save();
    }

    private void removeMember(UUID uuid, boolean announceSuccessor) {
        String teamId = playerTeams.get(uuid);
        if (teamId == null) return;
        TeamConfig team = getTeam(teamId);
        boolean wasLeader = team != null && isLeader(uuid);
        playerTeams.remove(uuid);
        playerRanks.remove(uuid);
        String base = "oyuncular." + uuid + ".";
        plugin.getDataStore().get().set(base + "takim", null);
        plugin.getDataStore().get().set(base + "rutbe", null);
        if (team == null || !wasLeader) return;
        UUID successor = pickSuccessor(teamId, team);
        if (successor != null) {
            playerRanks.put(successor, team.getLeaderRankId());
            persist(successor, null, teamId, team.getLeaderRankId());
            Player online = Bukkit.getPlayer(successor);
            if (online != null) {
                applyDisplay(online);
                if (announceSuccessor) {
                    plugin.lang().send(online, "takim.yeni-lider", "takim", team.getDisplayName(), "oyuncu", storedName(successor));
                }
            }
        }
    }

    private UUID pickSuccessor(String teamId, TeamConfig team) {
        UUID best = null;
        TeamRank bestRank = null;
        for (Map.Entry<UUID, String> entry : playerTeams.entrySet()) {
            if (!entry.getValue().equals(teamId)) continue;
            TeamRank rank = team.rankById(playerRanks.get(entry.getKey()));
            if (rank == null) rank = team.rankById(team.getDefaultRankId());
            if (rank == null) continue;
            if (best == null || rank.getPriority() > bestRank.getPriority()) {
                best = entry.getKey();
                bestRank = rank;
            }
        }
        return best;
    }

    public boolean forceTeam(Player player, String teamId) {
        if (teamOf(player) != null) {
            removeMember(player.getUniqueId(), true);
            clearDisplay(player);
        }
        if (teamId == null) {
            plugin.getDataStore().save();
            return true;
        }
        TeamConfig team = getTeam(teamId);
        if (team == null) {
            plugin.getDataStore().save();
            return false;
        }
        boolean leaderExists = hasLeader(team.getId());
        String rankId = leaderExists ? team.getDefaultRankId() : team.getLeaderRankId();
        playerTeams.put(player.getUniqueId(), team.getId());
        playerRanks.put(player.getUniqueId(), rankId);
        persistMember(player.getUniqueId(), player.getName(), team.getId(), rankId);
        applyDisplay(player);
        return true;
    }

    public boolean setMemberRank(UUID uuid, String teamId, String rankId) {
        TeamConfig team = getTeam(teamId);
        if (team == null) return false;
        TeamRank rank = team.rankById(rankId);
        if (rank == null) return false;
        if (!team.getId().equals(teamIdOf(uuid))) return false;
        if (rank.getId().equals(team.getLeaderRankId())) {
            for (UUID other : new ArrayList<>(playerTeams.keySet())) {
                if (other.equals(uuid) || !team.getId().equals(playerTeams.get(other))) continue;
                if (team.getLeaderRankId().equals(playerRanks.get(other))) {
                    playerRanks.put(other, team.getDefaultRankId());
                    persist(other, null, team.getId(), team.getDefaultRankId());
                    Player online = Bukkit.getPlayer(other);
                    if (online != null) applyDisplay(online);
                }
            }
        }
        playerRanks.put(uuid, rank.getId());
        persist(uuid, null, team.getId(), rank.getId());
        plugin.getDataStore().save();
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) applyDisplay(online);
        return true;
    }

    public void applyDisplay(Player player) {
        TeamConfig team = teamOf(player);
        Scoreboard sb = Bukkit.getScoreboardManager() != null ? Bukkit.getScoreboardManager().getMainScoreboard() : null;
        if (sb != null) {
            for (TeamConfig t : teams.values()) {
                Team st = sb.getTeam(scoreboardTeamName(t));
                if (st != null && st.hasEntry(player.getName())) st.removeEntry(player.getName());
            }
        }
        if (team == null) {
            player.setGlowing(false);
            resetName(player);
            return;
        }
        TeamRank rank = rankOf(player.getUniqueId());
        String prefix = rank == null ? "" : rank.getColoredPrefix();
        String crown = isLeader(player.getUniqueId()) && team.isCrown() ? Text.color(team.getCrownPrefix()) : "";
        String coloredName = Text.color(Text.apply(team.getNameFormat(), "oyuncu", player.getName(), "takim", team.getDisplayName(), "rutbe", prefix));
        String full = prefix + crown + coloredName;
        try {
            player.setDisplayName(full);
        } catch (Exception ex) {
            player.setDisplayName(coloredName);
        }
        try {
            player.setPlayerListName(full);
        } catch (Exception ex) {
            try {
                player.setPlayerListName(coloredName);
            } catch (Exception ignored) {
                player.setPlayerListName(player.getName());
            }
        }
        if (sb != null) {
            Team st = sb.getTeam(scoreboardTeamName(team));
            if (st == null) st = sb.registerNewTeam(scoreboardTeamName(team));
            st.setColor(team.getColor());
            if (!st.hasEntry(player.getName())) st.addEntry(player.getName());
        }
        player.setGlowing(team.isGlow());
    }

    public void clearDisplay(Player player) {
        Scoreboard sb = Bukkit.getScoreboardManager() != null ? Bukkit.getScoreboardManager().getMainScoreboard() : null;
        if (sb != null) {
            for (TeamConfig t : teams.values()) {
                Team st = sb.getTeam(scoreboardTeamName(t));
                if (st != null && st.hasEntry(player.getName())) st.removeEntry(player.getName());
            }
        }
        player.setGlowing(false);
        resetName(player);
    }

    public void resetName(Player player) {
        try {
            player.setDisplayName(player.getName());
        } catch (Exception ignored) {
        }
        try {
            player.setPlayerListName(player.getName());
        } catch (Exception ignored) {
        }
    }

    public void preparePlayer(Player player) {
        if (!plugin.authManager().isAuthenticated(player) || teamOf(player) == null) {
            clearDisplay(player);
        } else {
            applyDisplay(player);
        }
    }

    public void handleQuit(Player player) {
        Scoreboard sb = Bukkit.getScoreboardManager() != null ? Bukkit.getScoreboardManager().getMainScoreboard() : null;
        if (sb != null) {
            for (TeamConfig t : teams.values()) {
                Team st = sb.getTeam(scoreboardTeamName(t));
                if (st != null && st.hasEntry(player.getName())) st.removeEntry(player.getName());
            }
        }
        player.setGlowing(false);
    }

    public boolean teleportToTeamSpawn(Player player) {
        TeamConfig team = teamOf(player);
        if (team == null) return false;
        Location loc = team.getSpawn();
        if (loc == null) return false;
        return player.teleport(loc);
    }

    public TeamConfig warpByName(String name) {
        if (name == null) return null;
        for (TeamConfig team : teams.values()) {
            if (team.getWarpName().equalsIgnoreCase(name)) return team;
        }
        return null;
    }

    public String warpList() {
        List<String> names = new ArrayList<>();
        for (TeamConfig team : teams.values()) names.add(team.getWarpName());
        return String.join(", ", names);
    }

    public void broadcastTeam(String teamId, String path, String... ph) {
        for (Player online : onlineMembers(teamId)) {
            plugin.lang().send(online, path, ph);
        }
    }
}
