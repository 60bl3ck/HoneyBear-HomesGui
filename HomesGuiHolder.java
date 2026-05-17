package pl.blackcode.besthomesgui.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class HomesGuiHolder implements InventoryHolder {

    private final UUID owner;
    private final Map<Integer, String> homesBySlot = new HashMap<>();
    private Inventory inventory;

    public HomesGuiHolder(UUID owner) {
        this.owner = owner;
    }

    public UUID getOwner() {
        return owner;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public void setHome(int slot, String homeName) {
        homesBySlot.put(slot, homeName);
    }

    public String getHome(int slot) {
        return homesBySlot.get(slot);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}