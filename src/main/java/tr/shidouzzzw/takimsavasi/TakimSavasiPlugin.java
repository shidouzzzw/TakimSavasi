package tr.shidouzzzw.takimsavasi;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import tr.shidouzzzw.takimsavasi.command.Commands;
import tr.shidouzzzw.takimsavasi.gui.TeamSelectGui;
import tr.shidouzzzw.takimsavasi.listener.AuthListener;
import tr.shidouzzzw.takimsavasi.listener.ChatListener;
import tr.shidouzzzw.takimsavasi.listener.GuiListener;
import tr.shidouzzzw.takimsavasi.listener.TeamListener;
import tr.shidouzzzw.takimsavasi.util.Text;
import tr.shidouzzzw.takimsavasi.world.VoidChunkGenerator;

import java.io.File;
import java.io.IOException;

public final class TakimSavasiPlugin extends JavaPlugin {
    private Lang lang;
    private DataStore dataStore;
    private AuthManager authManager;
    private TeamManager teamManager;
    private DuelManager duelManager;
    private QuestManager questManager;
    private String lobbyWorldName = "";
    private String duelWorldName = "";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveIfMissing("teams.yml");
        saveIfMissing("messages.yml");

        this.lang = new Lang(this);
        this.lang.reload();
        this.dataStore = new DataStore(this);
        this.dataStore.load();
        this.authManager = new AuthManager(this);
        this.teamManager = new TeamManager(this);
        this.duelManager = new DuelManager(this);
        this.questManager = new QuestManager(this);
        this.questManager.loadDefs();

        setupWorlds();
        this.teamManager.load();

        registerCommand("register", new Commands.Register(this));
        registerCommand("login", new Commands.Login(this));
        registerCommand("takim", new Commands.Takim(this));
        registerCommand("warp", new Commands.Warp(this));
        registerCommand("topla", new Commands.Topla(this));
        registerCommand("meydanoku", new Commands.MeydanOku(this));
        registerCommand("kabul", new Commands.Kabul(this));
        registerCommand("reddet", new Commands.Reddet(this));
        registerCommand("hazir", new Commands.Hazir(this));
        registerCommand("yardim", new Commands.Yardim(this));
        registerCommand("gorev", new Commands.Gorev(this));
        registerCommand("rutbe", new Commands.Rutbe(this));
        registerCommand("ts", new Commands.Admin(this));

        Bukkit.getPluginManager().registerEvents(new AuthListener(this), this);
        Bukkit.getPluginManager().registerEvents(new ChatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new TeamListener(this), this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(this), this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            teamManager.preparePlayer(player);
        }
        getLogger().info("TakimSavasi acildi. Takimlar: " + String.join(", ", teamManager.getTeams().keySet()));
    }

    @Override
    public void onDisable() {
        if (duelManager != null) duelManager.shutdown();
        if (dataStore != null) dataStore.save();
    }

    private void saveIfMissing(String name) {
        if (!new File(getDataFolder(), name).exists()) {
            try {
                saveResource(name, false);
            } catch (IllegalArgumentException ex) {
                getLogger().warning(name + " kaydedilemedi: " + ex.getMessage());
            }
        }
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Komut plugin.yml icinde yok: " + name);
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) command.setTabCompleter(completer);
    }

    public void reloadAll() {
        reloadConfig();
        lang.reload();
        questManager.loadDefs();
        setupWorlds();
        teamManager.load();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (authManager.isAuthenticated(player)) teamManager.applyDisplay(player);
            else teamManager.clearDisplay(player);
        }
    }

    public void handleLoginSuccess(Player player) {
        if (teamManager.teamOf(player) != null) {
            teamManager.applyDisplay(player);
            teamManager.teleportToTeamSpawn(player);
        } else {
            teamManager.clearDisplay(player);
            lang.send(player, "takim.secim-acildi");
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (player.isOnline() && authManager.isAuthenticated(player) && teamManager.teamOf(player) == null) {
                    new TeamSelectGui(this).open(player);
                }
            }, 1L);
        }
    }

    private World createVoidWorld(String name) {
        WorldCreator creator = new WorldCreator(name);
        creator.generator(new VoidChunkGenerator());
        creator.generateStructures(false);
        World world = creator.createWorld();
        if (world == null) getLogger().warning("Bos dunya olusturulamadi: " + name);
        return world;
    }

    public void setupWorlds() {
        lobbyWorldName = "";
        duelWorldName = "";

        String lobbyName = getConfig().getString("giris.baslangic-dunyasi", "");
        if (lobbyName != null && !lobbyName.isBlank()) {
            lobbyName = lobbyName.trim();
            World lobby = Bukkit.getWorld(lobbyName);
            boolean manage = getConfig().getBoolean("giris.lobi-olustur", true);
            if (lobby == null && manage) lobby = createVoidWorld(lobbyName);
            if (lobby != null) {
                lobbyWorldName = lobby.getName();
                if (manage) buildLobby(lobby);
            }
        }

        String duelName = getConfig().getString("duello.dunya", "");
        if (duelName != null && !duelName.isBlank()) {
            duelName = duelName.trim();
            World duel = Bukkit.getWorld(duelName);
            boolean build = getConfig().getBoolean("duello.arena-olustur", true);
            if (duel == null && build) duel = createVoidWorld(duelName);
            if (duel != null) {
                duelWorldName = duel.getName();
                applyDuelRules(duel);
                if (build) buildArena(duel);
            }
        }
    }

    private void buildLobby(World world) {
        int radius = Math.max(3, getConfig().getInt("giris.lobi-platform-yaricap", 8));
        int y = getConfig().getInt("giris.lobi-platform-yuksekligi", 65);
        Location configured = Text.parseLocation(getConfig().getString("giris.lobi-konum", ""));
        int bx = 0;
        int bz = 0;
        if (configured != null && configured.getWorld() != null && configured.getWorld().getName().equals(world.getName())) {
            bx = configured.getBlockX();
            bz = configured.getBlockZ();
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > radius) continue;
                Material mat;
                if (dist > radius - 1.0) mat = Material.STONE_BRICKS;
                else if (dx == 0 || dz == 0 || dist <= 1.5) mat = Material.SMOOTH_QUARTZ;
                else mat = Material.QUARTZ_BLOCK;
                world.getBlockAt(bx + dx, y, bz + dz).setType(mat, false);
                world.getBlockAt(bx + dx, y + 1, bz + dz).setType(Material.AIR, false);
                world.getBlockAt(bx + dx, y + 2, bz + dz).setType(Material.AIR, false);
            }
        }
        world.setSpawnLocation(bx, y + 1, bz);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.MOB_GRIEFING, false);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        world.setGameRule(GameRule.KEEP_INVENTORY, false);
        world.setDifficulty(Difficulty.PEACEFUL);
    }

    private void applyDuelRules(World world) {
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.MOB_GRIEFING, false);
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, true);
        world.setGameRule(GameRule.KEEP_INVENTORY, false);
        world.setDifficulty(Difficulty.NORMAL);
    }

    private void buildArena(World world) {
        int radius = Math.max(6, getConfig().getInt("duello.arena-yaricap", 12));
        int spawnY = getConfig().getInt("duello.arena-yukseklik", 65);
        int floorY = spawnY - 1;
        for (int dx = -(radius + 2); dx <= radius + 2; dx++) {
            for (int dz = -(radius + 2); dz <= radius + 2; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= radius + 0.5) {
                    Material mat;
                    if (dist > radius - 0.5) mat = Material.STONE_BRICKS;
                    else if ((dx + dz) % 4 == 0) mat = Material.POLISHED_ANDESITE;
                    else mat = Material.SMOOTH_STONE;
                    world.getBlockAt(dx, floorY, dz).setType(mat, false);
                    for (int wy = 0; wy <= 4; wy++) {
                        world.getBlockAt(dx, spawnY + wy, dz).setType(Material.AIR, false);
                    }
                } else if (dist <= radius + 1.6) {
                    for (int wy = 0; wy <= 4; wy++) {
                        world.getBlockAt(dx, floorY + wy, dz).setType(Material.BARRIER, false);
                    }
                }
            }
        }
        world.setSpawnLocation(0, spawnY, 0);
    }

    public Location getLobbySpawn() {
        Location loc = Text.parseLocation(getConfig().getString("giris.lobi-konum", ""));
        if (loc != null) return loc;
        if (!lobbyWorldName.isEmpty()) {
            World world = Bukkit.getWorld(lobbyWorldName);
            if (world != null) return world.getSpawnLocation();
        }
        return null;
    }

    public Location getDuelSpawn(int index) {
        Location loc = Text.parseLocation(getConfig().getString("duello.arena-spawn" + (index + 1), ""));
        if (loc != null) return loc;
        World world = Bukkit.getWorld(duelWorldName.isEmpty() ? getConfig().getString("duello.dunya", "") : duelWorldName);
        if (world == null) return null;
        int y = getConfig().getInt("duello.arena-yuksekligi", 65);
        if (index == 0) return new Location(world, 0.5, y, -8.5, 0f, 0f);
        return new Location(world, 0.5, y, 8.5, 180f, 0f);
    }

    public boolean isLobbyWorld(World world) {
        return world != null && !lobbyWorldName.isEmpty() && world.getName().equals(lobbyWorldName);
    }

    public boolean isProtectedWorld(World world) {
        if (world == null) return false;
        if (isLobbyWorld(world) && getConfig().getBoolean("giris.lobi-koruma", true)) return true;
        return !duelWorldName.isEmpty() && world.getName().equals(duelWorldName) && getConfig().getBoolean("duello.arena-olustur", true);
    }

    public void updateTeamSpawn(String teamId, String raw) {
        File file = new File(getDataFolder(), "teams.yml");
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        cfg.set(teamId + ".spawn", raw);
        try {
            cfg.save(file);
        } catch (IOException ex) {
            getLogger().warning("teams.yml kaydedilemedi: " + ex.getMessage());
        }
        teamManager.load();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (authManager.isAuthenticated(player)) teamManager.applyDisplay(player);
            else teamManager.clearDisplay(player);
        }
    }

    public Lang lang() {
        return lang;
    }

    public DataStore getDataStore() {
        return dataStore;
    }

    public AuthManager authManager() {
        return authManager;
    }

    public TeamManager teamManager() {
        return teamManager;
    }

    public DuelManager duelManager() {
        return duelManager;
    }

    public QuestManager questManager() {
        return questManager;
    }
}
