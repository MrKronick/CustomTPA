package ru.mcplugins.tpa.gui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TPAMenuHolder implements InventoryHolder {

    private final int size;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private Inventory inventory;
    private UUID selected;

    public TPAMenuHolder(int size) {
        this.size = size;
    }

    public int getSize() {
        return size;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public UUID getSelected() {
        return selected;
    }

    public void setSelected(UUID selected) {
        this.selected = selected;
    }

    public void clearSlots() {
        slots.clear();
    }

    public void mapSlot(int slot, UUID sender) {
        slots.put(slot, sender);
    }

    public UUID senderAt(int slot) {
        return slots.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
