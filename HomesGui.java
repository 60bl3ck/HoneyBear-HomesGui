package pl.blackcode.besthomesgui.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.blackcode.besthomesgui.data.HomesDataService;
import pl.blackcode.besthomesgui.hook.EssentialsHook;
import pl.blackcode.besthomesgui.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HomesGui {

    private static final int BED_HOME_SLOT = 49;

    private final JavaPlugin plugin;
    private final EssentialsHook essentialsHook;
    private final HomesDataService homesDataService;

    public HomesGui(JavaPlugin plugin, EssentialsHook essentialsHook, HomesDataService homesDataService) {
        this.plugin = plugin;
        this.essentialsHook = essentialsHook;
        this.homesDataService = homesDataService;
    }

    public void open(Player player) {
        int rows = plugin.getConfig().getInt("gui.rows", 6);
        String title = plugin.getConfig().getString("gui.title", "&0Twoje domy");

        HomesGuiHolder holder = new HomesGuiHolder(player.getUniqueId());
        Inventory inventory = Bukkit.createInventory(holder, rows * 9, TextUtil.mm(TextUtil.legacyToMini(title)));
        holder.setInventory(inventory);

        setInfoItem(inventory);
        setHomeItems(player, inventory, holder);

        player.openInventory(inventory);
    }

    private void setInfoItem(Inventory inventory) {
        int slot = plugin.getConfig().getInt("gui.info-slot", 4);
        Material material = material(plugin.getConfig().getString("items.info-material", "COMPASS"), Material.COMPASS);

        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(noItalic(TextUtil.mm("<#FFD35C><bold>ᴛᴡᴏᴊᴇ ᴅᴏᴍʏ")));
            meta.lore(noItalicLore(List.of(
                    TextUtil.mm("<gray>Lista Twoich zapisanych domów."),
                    TextUtil.mm(""),
                    TextUtil.mm("<#7a4a21>• <#FFD08A>Kliknij dom, aby się teleportować"),
                    TextUtil.mm("<#7a4a21>• <#FFD08A>Shift + kliknij, aby usunąć dom"),
                    TextUtil.mm("<#7a4a21>• <#FFD08A>Kolor łóżka zależy od biomu domu"),
                    TextUtil.mm("<#7a4a21>• <#FFD08A>Łóżko <#ff9d47>/home bed <#FFD08A>nie liczy się do limitu"),
                    TextUtil.mm("<#7a4a21>• <#FFD08A>Komenda <#ff9d47>/home <nazwa> <#FFD08A>działa dalej normalnie"),
                    TextUtil.mm(""),
                    TextUtil.mm("<#FFD35C>HoneyBear <dark_gray>• <#FFD08A>System domów")
            )));
        });

        inventory.setItem(slot, item);
    }

    private void setHomeItems(Player player, Inventory inventory, HomesGuiHolder holder) {
        List<String> homes = essentialsHook.getHomes(player);
        Location bedLocation = player.getBedSpawnLocation();

        if (homes.isEmpty() && bedLocation == null) {
            setEmptyItem(inventory);
            return;
        }

        List<Integer> slots = plugin.getConfig().getIntegerList("slots.homes");

        int index = 0;

        for (String homeName : homes) {
            if (index >= slots.size()) {
                break;
            }

            int slot = slots.get(index);
            Location location = essentialsHook.getHome(player, homeName);
            Material bedMaterial = getBedMaterial(location);

            ItemStack item = new ItemStack(bedMaterial);
            item.editMeta(meta -> {
                meta.displayName(noItalic(TextUtil.mm("<#FFD35C><bold>" + homeName)));

                List<Component> lore = new ArrayList<>();

                if (location != null) {
                    lore.add(TextUtil.mm("<gray>Świat: " + formatWorldName(location.getWorld())));

                    int x = location.getBlockX();
                    int y = location.getBlockY();
                    int z = location.getBlockZ();

                    lore.add(TextUtil.mm("<gray>Koordynaty: <#38ffe4>" + x + "<gray>, <#38ffe4>" + y + "<gray>, <#38ffe4>" + z));
                    lore.add(TextUtil.mm("<gray>Biom: <#FFD08A>" + formatBiomeName(location)));
                } else {
                    lore.add(TextUtil.mm("<gray>Świat: <#ff4d4d>Nieznany"));
                    lore.add(TextUtil.mm("<gray>Koordynaty: <#ff4d4d>Nieznane"));
                    lore.add(TextUtil.mm("<gray>Biom: <#ff4d4d>Nieznany"));
                }

                String created = homesDataService.getCreatedDate(player.getUniqueId(), homeName);

                lore.add(TextUtil.mm("<gray>Utworzono: <#FFD35C>" + created));
                lore.add(TextUtil.mm(""));
                lore.add(TextUtil.mm("<#7DFF26>▶ Kliknij, aby się teleportować"));
                lore.add(TextUtil.mm("<#ff4d4d>Shift + kliknij, aby usunąć"));

                meta.lore(noItalicLore(lore));
            });

            inventory.setItem(slot, item);
            holder.setHome(slot, homeName);

            index++;
        }

        if (bedLocation != null) {
            setBedHomeItem(player, inventory, holder, bedLocation);
        }
    }

    private void setBedHomeItem(Player player, Inventory inventory, HomesGuiHolder holder, Location location) {
        ItemStack item = new ItemStack(Material.BLUE_BED);

        item.editMeta(meta -> {
            meta.displayName(noItalic(TextUtil.mm("<#38ffe4><bold>bed")));

            List<Component> lore = new ArrayList<>();

            lore.add(TextUtil.mm("<gray>Specjalny dom z łóżka gracza."));
            lore.add(TextUtil.mm("<gray>Ten punkt działa jak <#FFD35C>/home bed<gray>."));
            lore.add(TextUtil.mm("<gray>Nie liczy się do limitu <#FFD35C>/sethome<gray>."));
            lore.add(TextUtil.mm(""));

            lore.add(TextUtil.mm("<gray>Świat: " + formatWorldName(location.getWorld())));

            int x = location.getBlockX();
            int y = location.getBlockY();
            int z = location.getBlockZ();

            lore.add(TextUtil.mm("<gray>Koordynaty: <#38ffe4>" + x + "<gray>, <#38ffe4>" + y + "<gray>, <#38ffe4>" + z));
            lore.add(TextUtil.mm("<gray>Biom: <#FFD08A>" + formatBiomeName(location)));
            lore.add(TextUtil.mm(""));
            lore.add(TextUtil.mm("<#7DFF26>▶ Kliknij, aby teleportować się do łóżka"));
            lore.add(TextUtil.mm("<#ff4d4d>Nie można usunąć tego punktu"));

            meta.lore(noItalicLore(lore));
        });

        inventory.setItem(BED_HOME_SLOT, item);
        holder.setHome(BED_HOME_SLOT, "bed");
    }

    private Material getBedMaterial(Location location) {
        if (location == null || location.getWorld() == null) {
            return material(plugin.getConfig().getString("items.home-material", "RED_BED"), Material.RED_BED);
        }

        String worldName = location.getWorld().getName().toLowerCase(Locale.ROOT);

        if (worldName.equals("world_the_nether") || worldName.endsWith("_nether")) {
            String biome = getBiomeKey(location);

            if (biome.contains("warped")) {
                return Material.CYAN_BED;
            }

            if (biome.contains("soul")) {
                return Material.GRAY_BED;
            }

            if (biome.contains("basalt")) {
                return Material.BLACK_BED;
            }

            return Material.RED_BED;
        }

        if (worldName.equals("world_the_end") || worldName.endsWith("_the_end") || worldName.endsWith("_end")) {
            return Material.PURPLE_BED;
        }

        String biome = getBiomeKey(location);

        if (biome.contains("cherry")) {
            return Material.PINK_BED;
        }

        if (biome.contains("desert") || biome.contains("beach")) {
            return Material.YELLOW_BED;
        }

        if (biome.contains("badlands") || biome.contains("savanna")) {
            return Material.ORANGE_BED;
        }

        if (biome.contains("snow") || biome.contains("frozen") || biome.contains("ice") || biome.contains("grove")) {
            return Material.WHITE_BED;
        }

        if (biome.contains("ocean") || biome.contains("river")) {
            return Material.BLUE_BED;
        }

        if (biome.contains("swamp") || biome.contains("mangrove")) {
            return Material.GREEN_BED;
        }

        if (biome.contains("dark") || biome.contains("deep_dark")) {
            return Material.BLACK_BED;
        }

        if (biome.contains("jungle") || biome.contains("lush")) {
            return Material.LIME_BED;
        }

        if (biome.contains("forest") || biome.contains("taiga") || biome.contains("plains") || biome.contains("meadow")) {
            return Material.GREEN_BED;
        }

        if (biome.contains("mushroom")) {
            return Material.RED_BED;
        }

        if (biome.contains("stony") || biome.contains("peak") || biome.contains("windswept")) {
            return Material.LIGHT_GRAY_BED;
        }

        return material(plugin.getConfig().getString("items.home-material", "RED_BED"), Material.RED_BED);
    }

    private String getBiomeKey(Location location) {
        if (location == null) {
            return "unknown";
        }

        try {
            Biome biome = location.getBlock().getComputedBiome();
            return biome.getKey().getKey().toLowerCase(Locale.ROOT);
        } catch (Exception exception) {
            return "unknown";
        }
    }

    private String formatBiomeName(Location location) {
        String key = getBiomeKey(location);

        if (key.equals("unknown")) {
            return "Nieznany";
        }

        return switch (key) {
            case "plains" -> "Równiny";
            case "sunflower_plains" -> "Słonecznikowe Równiny";
            case "snowy_plains" -> "Ośnieżone Równiny";
            case "ice_spikes" -> "Lodowe Kolce";
            case "forest" -> "Las";
            case "flower_forest" -> "Kwiecisty Las";
            case "birch_forest" -> "Brzozowy Las";
            case "old_growth_birch_forest" -> "Stary Brzozowy Las";
            case "dark_forest" -> "Ciemny Las";
            case "cherry_grove" -> "Wiśniowy Gaj";
            case "taiga" -> "Tajga";
            case "snowy_taiga" -> "Ośnieżona Tajga";
            case "old_growth_pine_taiga" -> "Stara Sosnowa Tajga";
            case "old_growth_spruce_taiga" -> "Stara Świerkowa Tajga";
            case "jungle" -> "Dżungla";
            case "sparse_jungle" -> "Rzadka Dżungla";
            case "bamboo_jungle" -> "Bambusowa Dżungla";
            case "desert" -> "Pustynia";
            case "savanna" -> "Sawanna";
            case "savanna_plateau" -> "Płaskowyż Sawanny";
            case "windswept_savanna" -> "Smagana Wiatrem Sawanna";
            case "swamp" -> "Bagno";
            case "mangrove_swamp" -> "Namorzynowe Bagno";
            case "beach" -> "Plaża";
            case "snowy_beach" -> "Ośnieżona Plaża";
            case "stony_shore" -> "Kamienisty Brzeg";
            case "river" -> "Rzeka";
            case "frozen_river" -> "Zamarznięta Rzeka";
            case "ocean" -> "Ocean";
            case "deep_ocean" -> "Głęboki Ocean";
            case "cold_ocean" -> "Zimny Ocean";
            case "deep_cold_ocean" -> "Głęboki Zimny Ocean";
            case "frozen_ocean" -> "Zamarznięty Ocean";
            case "deep_frozen_ocean" -> "Głęboki Zamarznięty Ocean";
            case "lukewarm_ocean" -> "Letni Ocean";
            case "deep_lukewarm_ocean" -> "Głęboki Letni Ocean";
            case "warm_ocean" -> "Ciepły Ocean";
            case "mushroom_fields" -> "Grzybowe Pola";
            case "meadow" -> "Łąka";
            case "grove" -> "Gaj";
            case "snowy_slopes" -> "Ośnieżone Zbocza";
            case "frozen_peaks" -> "Zamarznięte Szczyty";
            case "jagged_peaks" -> "Strzeliste Szczyty";
            case "stony_peaks" -> "Kamieniste Szczyty";
            case "windswept_hills" -> "Smagane Wiatrem Wzgórza";
            case "windswept_forest" -> "Smagany Wiatrem Las";
            case "windswept_gravelly_hills" -> "Żwirowe Wzgórza";
            case "badlands" -> "Badlandy";
            case "eroded_badlands" -> "Zerodowane Badlandy";
            case "wooded_badlands" -> "Zalesione Badlandy";
            case "dripstone_caves" -> "Jaskinie Naciekowe";
            case "lush_caves" -> "Bujne Jaskinie";
            case "deep_dark" -> "Głęboka Ciemność";
            case "nether_wastes" -> "Netherowe Pustkowia";
            case "crimson_forest" -> "Szkarłatny Las";
            case "warped_forest" -> "Spaczony Las";
            case "soul_sand_valley" -> "Dolina Dusz";
            case "basalt_deltas" -> "Bazaltowe Delty";
            case "the_end" -> "End";
            case "small_end_islands" -> "Małe Wyspy Endu";
            case "end_midlands" -> "Środkowe Wyspy Endu";
            case "end_highlands" -> "Wyżyny Endu";
            case "end_barrens" -> "Pustkowia Endu";
            default -> prettifyBiomeKey(key);
        };
    }

    private String prettifyBiomeKey(String key) {
        String[] parts = key.split("_");
        StringBuilder builder = new StringBuilder();

        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }

            if (!builder.isEmpty()) {
                builder.append(" ");
            }

            builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            builder.append(part.substring(1).toLowerCase(Locale.ROOT));
        }

        return builder.toString();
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

    private void setEmptyItem(Inventory inventory) {
        int slot = plugin.getConfig().getInt("gui.empty-slot", 22);
        Material material = material(plugin.getConfig().getString("items.empty-material", "BARRIER"), Material.BARRIER);

        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(noItalic(TextUtil.mm("<#ff4d4d><bold>ʙʀᴀᴋ ᴅᴏᴍᴏᴡ")));
            meta.lore(noItalicLore(List.of(
                    TextUtil.mm("<gray>Nie masz jeszcze żadnego zapisanego domu."),
                    TextUtil.mm(""),
                    TextUtil.mm("<gray>Ustaw pierwszy dom komendą:"),
                    TextUtil.mm("<#ff9d47>/sethome <nazwa>")
            )));
        });

        inventory.setItem(slot, item);
    }

    private Component noItalic(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    private List<Component> noItalicLore(List<Component> lore) {
        List<Component> fixed = new ArrayList<>();

        for (Component component : lore) {
            fixed.add(noItalic(component));
        }

        return fixed;
    }

    private Material material(String name, Material fallback) {
        if (name == null) {
            return fallback;
        }

        Material material = Material.matchMaterial(name.toUpperCase(Locale.ROOT));
        return material != null ? material : fallback;
    }
}