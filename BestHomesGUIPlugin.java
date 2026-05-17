package pl.blackcode.besthomesgui;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import pl.blackcode.besthomesgui.command.HomesCommand;
import pl.blackcode.besthomesgui.data.HomesDataService;
import pl.blackcode.besthomesgui.gui.HomesGui;
import pl.blackcode.besthomesgui.hook.EssentialsHook;
import pl.blackcode.besthomesgui.listener.HomesListener;
import pl.blackcode.besthomesgui.service.MessageService;

public final class BestHomesGUIPlugin extends JavaPlugin {

    private EssentialsHook essentialsHook;
    private HomesDataService homesDataService;
    private MessageService messageService;
    private HomesGui homesGui;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("messages.yml", false);

        this.messageService = new MessageService(this);
        this.homesDataService = new HomesDataService(this);
        this.essentialsHook = new EssentialsHook(this);
        this.homesGui = new HomesGui(this, essentialsHook, homesDataService);

        if (!essentialsHook.isAvailable()) {
            getLogger().warning("EssentialsX nie został znaleziony! Plugin wymaga EssentialsX.");
        }

        HomesCommand homesCommand = new HomesCommand(this, homesGui, homesDataService, essentialsHook, messageService);

        registerCommand("homes", homesCommand);
        registerCommand("home", homesCommand);
        registerCommand("sethome", homesCommand);
        registerCommand("delhome", homesCommand);

        getServer().getPluginManager().registerEvents(
                new HomesListener(this, homesGui, homesDataService, essentialsHook),
                this
        );

        getLogger().info("HoneyBear-HomesGui zostal wlaczony.");
    }

    @Override
    public void onDisable() {
        if (homesDataService != null) {
            homesDataService.save();
        }

        getLogger().info("HoneyBear-HomesGui zostal wylaczony.");
    }

    private void registerCommand(String name, HomesCommand executor) {
        PluginCommand command = getCommand(name);

        if (command == null) {
            getLogger().warning("Nie znaleziono komendy w plugin.yml: " + name);
            return;
        }

        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    public MessageService getMessageService() {
        return messageService;
    }
}