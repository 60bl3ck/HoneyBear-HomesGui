package pl.blackcode.besthomesgui.hook;

import com.earth2me.essentials.Essentials;
import com.earth2me.essentials.User;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EssentialsHook {

    private final JavaPlugin plugin;
    private final Essentials essentials;

    public EssentialsHook(JavaPlugin plugin) {
        this.plugin = plugin;

        Plugin found = Bukkit.getPluginManager().getPlugin("Essentials");

        if (found instanceof Essentials essentialsPlugin) {
            this.essentials = essentialsPlugin;
        } else {
            this.essentials = null;
        }
    }

    public boolean isAvailable() {
        return essentials != null && essentials.isEnabled();
    }

    public List<String> getHomes(Player player) {
        if (!isAvailable()) {
            return Collections.emptyList();
        }

        try {
            User user = essentials.getUser(player);
            List<String> homes = new ArrayList<>();

            for (String home : user.getHomes()) {
                if (home == null || home.isBlank()) {
                    continue;
                }

                try {
                    Location location = user.getHome(home);

                    if (location != null && location.getWorld() != null) {
                        homes.add(home);
                    }
                } catch (Exception ignored) {
                    // Pomijamy uszkodzone/stare wpisy.
                }
            }

            homes.sort(String.CASE_INSENSITIVE_ORDER);
            return homes;
        } catch (Exception exception) {
            plugin.getLogger().warning("Nie udalo sie pobrac home'ow gracza " + player.getName() + ": " + exception.getMessage());
            return Collections.emptyList();
        }
    }

    public String findHome(Player player, String name) {
        if (name == null || name.isBlank()) {
            return null;
        }

        for (String home : getHomes(player)) {
            if (home.equalsIgnoreCase(name)) {
                return home;
            }
        }

        return null;
    }

    public Location getHome(Player player, String name) {
        if (!isAvailable()) {
            return null;
        }

        try {
            String exactHome = findHome(player, name);

            if (exactHome == null) {
                return null;
            }

            User user = essentials.getUser(player);
            Location location = user.getHome(exactHome);

            if (location == null || location.getWorld() == null) {
                return null;
            }

            return location;
        } catch (Exception exception) {
            return null;
        }
    }

    public boolean hasHome(Player player, String name) {
        return findHome(player, name) != null;
    }

    public boolean setHome(Player player, String name, Location location) {
        if (!isAvailable()) {
            return false;
        }

        try {
            User user = essentials.getUser(player);
            user.setHome(name, location);
            user.save();
            return true;
        } catch (Exception exception) {
            plugin.getLogger().warning("Nie udalo sie ustawic home '" + name + "' gracza " + player.getName() + ": " + exception.getMessage());
            return false;
        }
    }

    public boolean deleteHome(Player player, String name) {
        if (!isAvailable()) {
            return false;
        }

        try {
            String exactHome = findHome(player, name);

            if (exactHome == null) {
                return false;
            }

            User user = essentials.getUser(player);
            user.delHome(exactHome);
            user.save();
            return true;
        } catch (Exception exception) {
            plugin.getLogger().warning("Nie udalo sie usunac home '" + name + "' gracza " + player.getName() + ": " + exception.getMessage());
            return false;
        }
    }

    public int getHomeLimit(Player player) {
        if (!isAvailable()) {
            return 1;
        }

        if (hasExactPermission(player, "essentials.sethome.multiple.unlimited")) {
            return -1;
        }

        /*
         * PRIORYTET PLUGINU:
         * Nie bierzemy sethome-multiple.default z Essentials,
         * bo na serwerze Essentials ma default: 3.
         *
         * Dla tego pluginu:
         * brak permisji = 1 home
         */
        int limit = 1;
        int maxLimit = getMaxConfiguredHomeLimit();

        /*
         * Permisja upgrade-X daje dokładnie X home.
         *
         * essentials.sethome.multiple.upgrade-1 = 1 home
         * essentials.sethome.multiple.upgrade-2 = 2 home
         * essentials.sethome.multiple.upgrade-3 = 3 home
         * essentials.sethome.multiple.upgrade-4 = 4 home
         * essentials.sethome.multiple.upgrade-5 = 5 home
         */
        for (int i = 1; i <= maxLimit; i++) {
            if (hasExactPermission(player, "essentials.sethome.multiple.upgrade-" + i)) {
                limit = Math.max(limit, i);
            }
        }

        return limit;
    }

    public int getMaxConfiguredHomeLimit() {
        if (!isAvailable()) {
            return 5;
        }

        ConfigurationSection section = essentials.getConfig().getConfigurationSection("sethome-multiple");

        if (section == null) {
            return 5;
        }

        int max = 1;

        for (String key : section.getKeys(false)) {
            int value = section.getInt(key, max);

            if (value > max) {
                max = value;
            }
        }

        return Math.max(max, 1);
    }

    private boolean hasExactPermission(Player player, String permission) {
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (info.getPermission().equalsIgnoreCase(permission) && info.getValue()) {
                return true;
            }
        }

        return false;
    }
}