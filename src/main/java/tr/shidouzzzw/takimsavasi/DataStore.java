package tr.shidouzzzw.takimsavasi;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public class DataStore {
    private final TakimSavasiPlugin plugin;
    private final File file;
    private YamlConfiguration data;

    public DataStore(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException ex) {
                plugin.getLogger().warning("data.yml olusturulamadi: " + ex.getMessage());
            }
        }
        data = YamlConfiguration.loadConfiguration(file);
    }

    public YamlConfiguration get() {
        return data;
    }

    public void save() {
        if (data == null) return;
        try {
            data.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("data.yml kaydedilemedi: " + ex.getMessage());
        }
    }
}
