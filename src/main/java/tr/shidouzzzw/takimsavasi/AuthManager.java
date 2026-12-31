package tr.shidouzzzw.takimsavasi;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class AuthManager {
    private static final int ITERATIONS = 65536;
    private static final int KEY_BITS = 256;

    private final TakimSavasiPlugin plugin;
    private final Set<UUID> authenticated = new HashSet<>();
    private final SecureRandom random = new SecureRandom();

    public AuthManager(TakimSavasiPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isRequired() {
        return plugin.getConfig().getBoolean("giris.zorunlu", true);
    }

    public boolean isAuthenticated(Player player) {
        return !isRequired() || authenticated.contains(player.getUniqueId());
    }

    public void authenticate(Player player) {
        authenticated.add(player.getUniqueId());
    }

    public void logout(UUID uuid) {
        authenticated.remove(uuid);
    }

    private String basePath(UUID uuid) {
        return "oyuncular." + uuid + ".";
    }

    public boolean isRegistered(UUID uuid) {
        return plugin.getDataStore().get().getString(basePath(uuid) + "sifre-hash") != null;
    }

    public String register(Player player, String password, String password2) {
        if (isRegistered(player.getUniqueId())) return "giris.zaten-kayitli";
        if (!password.equals(password2)) return "giris.sifreler-uyusmuyor";
        int min = plugin.getConfig().getInt("giris.sifre-min-uzunluk", 4);
        int max = plugin.getConfig().getInt("giris.sifre-max-uzunluk", 32);
        if (password.length() < min) return "giris.sifre-kisa";
        if (password.length() > max) return "giris.sifre-uzun";
        byte[] salt = new byte[16];
        random.nextBytes(salt);
        String saltB64 = Base64.getEncoder().encodeToString(salt);
        String hashB64 = Base64.getEncoder().encodeToString(hash(password, salt));
        String base = basePath(player.getUniqueId());
        plugin.getDataStore().get().set(base + "ad", player.getName());
        plugin.getDataStore().get().set(base + "sifre-tuz", saltB64);
        plugin.getDataStore().get().set(base + "sifre-hash", hashB64);
        plugin.getDataStore().save();
        authenticated.add(player.getUniqueId());
        return null;
    }

    public String login(Player player, String password) {
        UUID uuid = player.getUniqueId();
        if (!isRegistered(uuid)) return "giris.once-kayit";
        String base = basePath(uuid);
        String saltB64 = plugin.getDataStore().get().getString(base + "sifre-tuz");
        String hashB64 = plugin.getDataStore().get().getString(base + "sifre-hash");
        if (saltB64 == null || hashB64 == null) return "giris.once-kayit";
        byte[] salt;
        byte[] expected;
        try {
            salt = Base64.getDecoder().decode(saltB64);
            expected = Base64.getDecoder().decode(hashB64);
        } catch (IllegalArgumentException ex) {
            return "giris.sifre-yanlis";
        }
        byte[] actual = hash(password, salt);
        if (!MessageDigest.isEqual(expected, actual)) return "giris.sifre-yanlis";
        authenticated.add(uuid);
        return null;
    }

    private static byte[] hash(String password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Sifre ozeti hesaplanamadi", ex);
        }
    }

    public UUID findUuidByName(String name) {
        ConfigurationSection players = plugin.getDataStore().get().getConfigurationSection("oyuncular");
        if (players == null) return null;
        for (String key : players.getKeys(false)) {
            ConfigurationSection sec = players.getConfigurationSection(key);
            if (sec == null) continue;
            String stored = sec.getString("ad", "");
            if (stored.equalsIgnoreCase(name)) {
                try {
                    return UUID.fromString(key);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return null;
    }

    public boolean resetPassword(UUID uuid) {
        String base = basePath(uuid);
        if (!isRegistered(uuid)) return false;
        plugin.getDataStore().get().set(base + "sifre-tuz", null);
        plugin.getDataStore().get().set(base + "sifre-hash", null);
        plugin.getDataStore().save();
        authenticated.remove(uuid);
        return true;
    }
}
