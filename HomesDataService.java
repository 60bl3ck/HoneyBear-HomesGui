package pl.blackcode.besthomesgui.data;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class HomesDataService {

    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration config;

    public HomesDataService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "homes-data.yml");

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public String getCreatedDate(UUID uuid, String homeName) {
        String path = path(uuid, homeName) + ".created";
        return config.getString(path, plugin.getConfig().getString("homes.unknown-date", "Nieznane"));
    }

    public void setCreatedDateIfAbsent(UUID uuid, String homeName) {
        String path = path(uuid, homeName) + ".created";

        if (config.isSet(path)) {
            return;
        }

        String format = plugin.getConfig().getString("homes.date-format", "dd.MM.yyyy HH:mm:ss");
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern(format));

        config.set(path, now);
        save();
    }

    public void removeHome(UUID uuid, String homeName) {
        config.set(path(uuid, homeName), null);
        save();
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Nie udalo sie zapisac homes-data.yml: " + exception.getMessage());
        }
    }

    private String path(UUID uuid, String homeName) {
        return "players." + uuid + ".homes." + homeName.toLowerCase();
    }
}