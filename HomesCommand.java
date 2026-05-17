package pl.blackcode.besthomesgui.command;

import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.blackcode.besthomesgui.data.HomesDataService;
import pl.blackcode.besthomesgui.gui.HomesGui;
import pl.blackcode.besthomesgui.hook.EssentialsHook;
import pl.blackcode.besthomesgui.service.MessageService;
import pl.blackcode.besthomesgui.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HomesCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;
    private final HomesGui homesGui;
    private final HomesDataService homesDataService;
    private final EssentialsHook essentialsHook;
    private final MessageService messages;

    public HomesCommand(
            JavaPlugin plugin,
            HomesGui homesGui,
            HomesDataService homesDataService,
            EssentialsHook essentialsHook,
            MessageService messages
    ) {
        this.plugin = plugin;
        this.homesGui = homesGui;
        this.homesDataService = homesDataService;
        this.essentialsHook = essentialsHook;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Ta komenda jest tylko dla gracza.");
            return true;
        }

        String commandName = command.getName().toLowerCase(Locale.ROOT);

        switch (commandName) {
            case "homes" -> handleHomes(player, args);
            case "home" -> handleHome(player, args);
            case "sethome" -> handleSetHome(player, args);
            case "delhome" -> handleDelHome(player, args);
            default -> homesGui.open(player);
        }

        return true;
    }

    private void handleHomes(Player player, String[] args) {
        if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("honeybear.homes.*")) {
                messages.send(player, "no-permission");
                return;
            }

            plugin.reloadConfig();
            messages.reload();

            messages.send(player, "reload-success");
            player.showTitle(Title.title(
                    TextUtil.mm("<#7DFF26><bold>ᴘʀᴢᴇʟᴀᴅᴏᴡᴀɴᴏ"),
                    TextUtil.mm("<gray>HoneyBear-HomesGui")
            ));
            return;
        }

        homesGui.open(player);
    }

    private void handleHome(Player player, String[] args) {
        if (args.length < 1) {
            homesGui.open(player);
            return;
        }

        String homeName = args[0];
        String exactHome = essentialsHook.findHome(player, homeName);

        if (exactHome == null) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);
            return;
        }

        player.performCommand("essentials:home " + exactHome);
    }

    private void handleSetHome(Player player, String[] args) {
        if (args.length < 1) {
            messages.send(player, "home-set-usage");
            player.sendMessage(TextUtil.mm("<gray>Użycie: <#ff9d47>/sethome <nazwa>"));
            return;
        }

        String requestedHomeName = args[0];
        String existingHome = essentialsHook.findHome(player, requestedHomeName);
        boolean overwriting = existingHome != null;

        if (!overwriting) {
            int currentHomes = essentialsHook.getHomes(player).size();
            int limit = essentialsHook.getHomeLimit(player);

            if (limit >= 0 && currentHomes >= limit) {
                int maxLimit = essentialsHook.getMaxConfiguredHomeLimit();

                if (limit >= maxLimit) {
                    messages.send(player, "home-limit-max", "%limit%", String.valueOf(maxLimit));
                } else {
                    messages.send(
                            player,
                            "home-limit-upgrade",
                            "%current%", String.valueOf(currentHomes),
                            "%limit%", String.valueOf(limit)
                    );
                }

                return;
            }
        }

        String finalHomeName = overwriting ? existingHome : requestedHomeName;
        Location location = player.getLocation();

        boolean saved = essentialsHook.setHome(player, finalHomeName, location);

        if (!saved) {
            messages.send(player, "no-essentials");
            return;
        }

        homesDataService.setCreatedDateIfAbsent(player.getUniqueId(), finalHomeName);

        if (overwriting) {
            messages.send(player, "home-overwritten", "%home%", finalHomeName);
        } else {
            messages.send(player, "home-set-success");
        }

        player.sendMessage(TextUtil.mm("<gray>Nazwa: <#FFD35C>" + finalHomeName));
        player.sendMessage(TextUtil.mm("<gray>Świat: " + formatWorldName(location.getWorld())));
        player.sendMessage(TextUtil.mm("<gray>Koordynaty: <#38ffe4>" + location.getBlockX() + "<gray>, <#38ffe4>" + location.getBlockY() + "<gray>, <#38ffe4>" + location.getBlockZ()));

        player.showTitle(Title.title(
                TextUtil.mm("<#7DFF26><bold>ᴅᴏᴍ ᴜꜱᴛᴀᴡɪᴏɴʏ"),
                TextUtil.mm("<gray>Zapisano <#FFD35C>" + finalHomeName)
        ));
    }

    private void handleDelHome(Player player, String[] args) {
        if (args.length < 1) {
            messages.send(player, "home-delete-usage");
            player.sendMessage(TextUtil.mm("<gray>Użycie: <#ff9d47>/delhome <nazwa>"));
            return;
        }

        String homeName = args[0];
        String exactHome = essentialsHook.findHome(player, homeName);

        if (exactHome == null) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);
            return;
        }

        boolean deleted = essentialsHook.deleteHome(player, exactHome);

        if (!deleted) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);
            return;
        }

        homesDataService.removeHome(player.getUniqueId(), exactHome);

        messages.send(player, "home-deleted", "%home%", exactHome);
        player.showTitle(Title.title(
                TextUtil.mm("<#ff4d4d><bold>ᴅᴏᴍ ᴜꜱᴜɴɪᴇᴛʏ"),
                TextUtil.mm("<gray>Usunięto <#FFD35C>" + exactHome)
        ));
    }

    private void sendCurrentHomes(Player player) {
        List<String> homes = essentialsHook.getHomes(player);

        player.sendMessage(TextUtil.mm("<gray>Twoje domy:"));

        if (homes.isEmpty()) {
            player.sendMessage(TextUtil.mm("<dark_gray>• <#ff4d4d>Brak zapisanych domów"));
            return;
        }

        for (String home : homes) {
            player.sendMessage(TextUtil.mm("<dark_gray>• <#FFD35C>" + home));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args
    ) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }

        String commandName = command.getName().toLowerCase(Locale.ROOT);

        if (commandName.equals("homes")) {
            if (args.length == 1 && player.hasPermission("honeybear.homes.*")) {
                return filter(List.of("reload"), args[0]);
            }

            return List.of();
        }

        if (commandName.equals("home") || commandName.equals("delhome")) {
            if (args.length == 1) {
                return filter(essentialsHook.getHomes(player), args[0]);
            }

            return List.of();
        }

        return List.of();
    }

    private List<String> filter(List<String> values, String typed) {
        String lowerTyped = typed.toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();

        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lowerTyped)) {
                completions.add(value);
            }
        }

        return completions;
    }

    private String formatWorldName(World world) {
        if (world == null) {
            return "<#ff4d4d>Nieznany";
        }

        String name = world.getName().toLowerCase(Locale.ROOT);

        if (name.equals("world") || name.endsWith("_world")) {
            return "<#2f8f46>Survival";
        }

        if (name.equals("world_nether") || name.endsWith("_nether")) {
            return "<#8B2E2E>Nether";
        }

        if (name.equals("world_the_end") || name.endsWith("_the_end") || name.endsWith("_end")) {
            return "<#A875FF>End";
        }

        return "<#FFD08A>" + world.getName();
    }
}