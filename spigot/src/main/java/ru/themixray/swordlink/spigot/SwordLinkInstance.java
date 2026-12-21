package ru.themixray.swordlink.spigot;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import ru.themixray.swordlink.spigot.listener.ReusablePotionsListener;
import ru.themixray.swordlink.util.SocketMessaging;
import ru.themixray.swordlink.util.UnrealConfig;

import java.io.IOException;
import java.util.HashMap;

import static ru.themixray.swordlink.spigot.util.ItemsSerializer.deserializeItems;
import static ru.themixray.swordlink.spigot.util.ItemsSerializer.serializeItems;

public class SwordLinkInstance extends JavaPlugin implements Listener {
    public int velocity_port;
    public String password;
    public int port;

    public SocketMessaging messaging;

    @Override
    public void onEnable() {
        getLogger().info("SwordLink started");

        UnrealConfig config = new UnrealConfig(this, getDataFolder().toPath(), "config.yml");

        velocity_port = ((Number)config.get("velocity_port")).intValue();
        port = ((Number)config.get("port")).intValue();
        password = (String) config.get("password");

        messaging = new SocketMessagingImpl(this);

        new ReusablePotionsListener(config, this);

        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        messaging.close();
    }

    public static boolean removeItems(Player player, Material type, int amount) {
        if(player.getInventory().all(type).values().stream().mapToInt(ItemStack::getAmount).sum()<amount)return false;
        player.getInventory().removeItem(new ItemStack(type,amount));
        return true;
    }

    public static void addItems(Player player, Material type, int amount) {
        addItems(player, new ItemStack(type, amount));
    }

    public static void addItems(Player player, ItemStack item) {
        HashMap<Integer, ItemStack> nope=player.getInventory().addItem(item);
        for(ItemStack v:nope.values())player.getWorld().dropItemNaturally(player.getLocation(),v);
    }
}