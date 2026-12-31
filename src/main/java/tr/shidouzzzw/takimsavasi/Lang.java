package tr.shidouzzzw.takimsavasi;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import tr.shidouzzzw.takimsavasi.util.Text;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class Lang {
    private final TakimSavasiPlugin plugin;
    private FileConfiguration messages;
    private String prefix = "";

    public Lang(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        messages = YamlConfiguration.loadConfiguration(file);
        InputStream in = plugin.getResource("messages.yml");
        if (in != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            messages.setDefaults(defaults);
        }
        prefix = Text.color(messages.getString("onek", ""));
    }

    public String raw(String path) {
        return messages.getString(path, path);
    }

    public String rawApplied(String path, String... ph) {
        return Text.apply(raw(path), ph);
    }

    public String get(String path, String... ph) {
        return Text.color(Text.apply(raw(path), ph));
    }

    public List<String> getList(String path) {
        return messages.getStringList(path);
    }

    public void send(CommandSender sender, String path, String... ph) {
        String msg = get(path, ph);
        if (!msg.isEmpty()) sender.sendMessage(prefix + msg);
    }

    public String getPrefix() {
        return prefix;
    }
}
