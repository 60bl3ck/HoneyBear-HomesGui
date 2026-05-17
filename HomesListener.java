package pl.blackcode.besthomesgui.listener;

import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.TabCompleteEvent;
import org.bukkit.plugin.java.JavaPlugin;
import pl.blackcode.besthomesgui.BestHomesGUIPlugin;
import pl.blackcode.besthomesgui.data.HomesDataService;
import pl.blackcode.besthomesgui.gui.HomesGui;
import pl.blackcode.besthomesgui.gui.HomesGuiHolder;
import pl.blackcode.besthomesgui.hook.EssentialsHook;
import pl.blackcode.besthomesgui.service.MessageService;
import pl.blackcode.besthomesgui.util.TextUtil;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HomesListener implements Listener {

    private static final String BED_HOME_NAME = "bed";

    private final JavaPlugin plugin;
    private final HomesGui homesGui;
    private final HomesDataService homesDataService;
    private final EssentialsHook essentialsHook;
    private final MessageService messages;

    public HomesListener(
            JavaPlugin plugin,
            HomesGui homesGui,
            HomesDataService homesDataService,
            EssentialsHook essentialsHook
    ) {
        this.plugin = plugin;
        this.homesGui = homesGui;
        this.homesDataService = homesDataService;
        this.essentialsHook = essentialsHook;
        this.messages = ((BestHomesGUIPlugin) plugin).getMessageService();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof HomesGuiHolder holder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!holder.getOwner().equals(player.getUniqueId())) {
            return;
        }

        String homeName = holder.getHome(event.getRawSlot());

        if (homeName == null) {
            return;
        }

        if (isBedHome(homeName)) {
            if (event.isShiftClick()) {
                messages.send(player, "bed-cannot-delete");
                return;
            }

            handleBedTeleport(player);
            return;
        }

        if (event.isShiftClick()) {
            handleDeleteHome(player, homeName, true);
            return;
        }

        String exactHome = essentialsHook.findHome(player, homeName);

        if (exactHome == null) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            Bukkit.getScheduler().runTaskLater(plugin, () -> homesGui.open(player), 2L);
            return;
        }

        player.closeInventory();
        player.performCommand("essentials:home " + exactHome);
        sendTeleportSuccess(player, exactHome);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Player player = event.getPlayer();
        String raw = event.getMessage();

        if (!raw.startsWith("/")) {
            return;
        }

        String withoutSlash = raw.substring(1).trim();

        if (withoutSlash.isEmpty()) {
            return;
        }

        String[] split = withoutSlash.split("\\s+");
        String command = split[0].toLowerCase(Locale.ROOT);

        if (command.contains(":")) {
            return;
        }

        switch (command) {
            case "homes" -> {
                event.setCancelled(true);
                handleHomes(player, split);
            }

            case "home" -> {
                event.setCancelled(true);
                handleHome(player, split);
            }

            case "sethome" -> {
                event.setCancelled(true);
                handleSetHome(player, split);
            }

            case "delhome" -> {
                event.setCancelled(true);
                handleDelHome(player, split);
            }

            default -> {
                // nic
            }
        }
    }

    private void handleHomes(Player player, String[] split) {
        if (split.length >= 2 && split[1].equalsIgnoreCase("reload")) {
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

    private void handleHome(Player player, String[] split) {
        if (split.length < 2) {
            homesGui.open(player);
            return;
        }

        String homeName = split[1];

        if (isBedHome(homeName)) {
            handleBedTeleport(player);
            return;
        }

        String exactHome = essentialsHook.findHome(player, homeName);

        if (exactHome == null) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);
            return;
        }

        player.performCommand("essentials:home " + exactHome);
        sendTeleportSuccess(player, exactHome);
    }

    private void handleBedTeleport(Player player) {
        Location bedLocation = player.getBedSpawnLocation();

        if (bedLocation == null || bedLocation.getWorld() == null) {
            messages.send(player, "bed-not-set");
            return;
        }

        player.closeInventory();
        player.performCommand("essentials:home bed");
        sendTeleportSuccess(player, "bed");
    }

    private void handleSetHome(Player player, String[] split) {
        if (split.length < 2) {
            messages.send(player, "home-set-usage");
            player.sendMessage(TextUtil.mm("<gray>Użycie: <#ff9d47>/sethome <nazwa>"));
            return;
        }

        String requestedHomeName = split[1];

        if (isBedHome(requestedHomeName)) {
            messages.send(player, "home-does-not-exist", "%home%", requestedHomeName);
            player.sendMessage(TextUtil.mm("<gray>Nazwa <#FFD35C>bed <gray>jest zarezerwowana dla łóżka."));
            return;
        }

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

    private void handleDelHome(Player player, String[] split) {
        if (split.length < 2) {
            messages.send(player, "home-delete-usage");
            player.sendMessage(TextUtil.mm("<gray>Użycie: <#ff9d47>/delhome <nazwa>"));
            return;
        }

        String homeName = split[1];

        if (isBedHome(homeName)) {
            messages.send(player, "bed-cannot-delete");
            return;
        }

        handleDeleteHome(player, homeName, false);
    }

    private void handleDeleteHome(Player player, String homeName, boolean reopenGui) {
        String exactHome = essentialsHook.findHome(player, homeName);

        if (exactHome == null) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);

            if (reopenGui) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> homesGui.open(player), 2L);
            }

            return;
        }

        boolean deleted = essentialsHook.deleteHome(player, exactHome);

        if (!deleted) {
            messages.send(player, "home-does-not-exist", "%home%", homeName);
            sendCurrentHomes(player);

            if (reopenGui) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> homesGui.open(player), 2L);
            }

            return;
        }

        homesDataService.removeHome(player.getUniqueId(), exactHome);

        player.closeInventory();

        messages.send(player, "home-deleted", "%home%", exactHome);
        player.showTitle(Title.title(
                TextUtil.mm("<#ff4d4d><bold>ᴅᴏᴍ ᴜꜱᴜɴɪᴇᴛʏ"),
                TextUtil.mm("<gray>Usunięto <#FFD35C>" + exactHome)
        ));

        if (reopenGui) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> homesGui.open(player), 2L);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onTabComplete(TabCompleteEvent event) {
        if (!(event.getSender() instanceof Player player)) {
            return;
        }

        String buffer = event.getBuffer();

        if (!buffer.startsWith("/")) {
            return;
        }

        String withoutSlash = buffer.substring(1);
        String[] split = withoutSlash.split("\\s+", -1);

        if (split.length == 0) {
            return;
        }

        String command = split[0].toLowerCase(Locale.ROOT);

        if (command.contains(":")) {
            return;
        }

        if (command.equals("homes")) {
            if (split.length == 2) {
                String typed = split[1].toLowerCase(Locale.ROOT);
                List<String> completions = new ArrayList<>();

                if ("reload".startsWith(typed) && player.hasPermission("honeybear.homes.*")) {
                    completions.add("reload");
                }

                event.setCompletions(completions);
            }

            return;
        }

        if (!command.equals("home") && !command.equals("delhome")) {
            return;
        }

        if (split.length != 2) {
            return;
        }

        String typed = split[1].toLowerCase(Locale.ROOT);
        List<String> completions = new ArrayList<>();

        if (command.equals("home") && "bed".startsWith(typed) && player.getBedSpawnLocation() != null) {
            completions.add("bed");
        }

        for (String home : essentialsHook.getHomes(player)) {
            if (home.toLowerCase(Locale.ROOT).startsWith(typed)) {
                completions.add(home);
            }
        }

        event.setCompletions(completions);
    }

    private void sendCurrentHomes(Player player) {
        List<String> homes = essentialsHook.getHomes(player);

        player.sendMessage(TextUtil.mm("<gray>Twoje domy:"));

        if (player.getBedSpawnLocation() != null) {
            player.sendMessage(TextUtil.mm("<dark_gray>• <#38ffe4>bed <dark_gray>(łóżko)"));
        }

        if (homes.isEmpty()) {
            player.sendMessage(TextUtil.mm("<dark_gray>• <#ff4d4d>Brak zapisanych domów"));
            return;
        }

        for (String home : homes) {
            player.sendMessage(TextUtil.mm("<dark_gray>• <#FFD35C>" + home));
        }
    }

    private void sendTeleportSuccess(Player player, String homeName) {
        messages.send(player, "home-teleported", "%home%", homeName);

        player.showTitle(Title.title(
                TextUtil.mm("<#7DFF26><bold>ᴛᴇʟᴇᴘᴏʀᴛᴀᴄᴊᴀ"),
                TextUtil.mm("<gray>Przeniesiono do <#FFD35C>" + homeName),
                Title.Times.times(
                        Duration.ofMillis(150),
                        Duration.ofMillis(1500),
                        Duration.ofMillis(150)
                )
        ));
    }

    private boolean isBedHome(String homeName) {
        return homeName != null && homeName.equalsIgnoreCase(BED_HOME_NAME);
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