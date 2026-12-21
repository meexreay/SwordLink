package ru.themixray.swordlink.spigot.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;

public class PreItemsGiveEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public final Player player;
    public ItemStack[] inventory;

    public PreItemsGiveEvent(Player player, ItemStack[] inventory) {
        this.player = player;
        this.inventory = inventory;
    }
}
