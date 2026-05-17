package pl.blackcode.besthomesgui.service;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pl.blackcode.besthomesgui.util.TextUtil;

import java.io.File;

public final class MessageService {

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration config;

    public MessageService(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "messages.yml");
        reload();
    }

    public void reload() {
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public Component get(String path, String... replacements) {
        String prefix = config.getString("prefix", "");
        String message = config.getString(path, path);

        String finalMessage = prefix + message;

        for (int i = 0; i + 1 < replacements.length; i += 2) {
            finalMessage = finalMessage.replace(replacements[i], replacements[i + 1]);
        }

        return TextUtil.mm(finalMessage);
    }

    public void send(CommandSender sender, String path, String... replacements) {
        sender.sendMessage(get(path, replacements));
    }
}