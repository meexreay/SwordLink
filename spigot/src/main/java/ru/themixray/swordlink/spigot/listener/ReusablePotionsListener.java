package ru.themixray.swordlink.spigot.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.*;
import ru.themixray.swordlink.spigot.SocketMessagingImpl;
import ru.themixray.swordlink.spigot.SwordLinkInstance;
import ru.themixray.swordlink.util.SocketMessaging;
import ru.themixray.swordlink.util.UnrealConfig;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static ru.themixray.swordlink.spigot.SocketMessagingImpl.translateHexCodes;

public class ReusablePotionsListener implements Listener {
    public static final NamespacedKey namespacedKey = NamespacedKey.minecraft("reusable_option");
    public static final NamespacedKey namespacedKeyUsages = NamespacedKey.minecraft("reusable_option_usages");

    public Map<String,RePot> reusable_options;

    public RePotCommand command;

    public record RePot(PotionEffect effect, ItemStack item) {};

    public ReusablePotionsListener(UnrealConfig conf, JavaPlugin plugin) {
        command = new RePotCommand(plugin, this);

        reusable_options = new HashMap<>();
        ((Map<String,Map<String,Object>>)conf.get("reusable_potions")).entrySet().stream().forEach(this::parsePotion);

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void parsePotion(Map.Entry<String,Map<String,Object>> e) {
        PotionEffectType effect_type = Registry.POTION_EFFECT_TYPE
                .get(NamespacedKey.minecraft((String) e.getValue().get("potion_type")));
        PotionEffect effect = new PotionEffect(
                effect_type,
                ((Number) e.getValue().get("potion_duration")).intValue(),
                ((Number) e.getValue().get("potion_amplifier")).intValue()
        );

        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setDisplayName(translateHexCodes((String) e.getValue().get("name")));
        meta.setLore(((List<String>) e.getValue().get("lore")).stream().map(SocketMessagingImpl::translateHexCodes).toList());
        meta.setBasePotionData(new PotionData(PotionType.getByEffect(effect_type)));
        meta.addCustomEffect(effect, false);
        meta.setColor(effect_type.getColor());
        item.setItemMeta(meta);

        reusable_options.put(e.getKey(), new RePot(effect, item));
    }

    public boolean isPotion(ItemStack item) {
        return item.getItemMeta() != null && item.getItemMeta().getPersistentDataContainer().has(namespacedKey);
    }

    public void givePotion(Player player, ItemStack base) {
        ItemStack item = base.clone();
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(namespacedKey, PersistentDataType.BOOLEAN, true);
        meta.getPersistentDataContainer().set(namespacedKeyUsages, PersistentDataType.SHORT, (short)5);
        item.setItemMeta(meta);
        SwordLinkInstance.addItems(player, item);
    }

    public short getUsages(ItemStack item) {
        return item.getItemMeta().getPersistentDataContainer().get(namespacedKeyUsages, PersistentDataType.SHORT);
    }

    public ItemStack decreaseUsages(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(namespacedKey, PersistentDataType.BOOLEAN, true);
        meta.getPersistentDataContainer().set(namespacedKeyUsages, PersistentDataType.SHORT, (short)(getUsages(item)-1));
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();

        if (isPotion(item)) {
            if (getUsages(item) > 0) {
                event.setReplacement(decreaseUsages(item));
            }
        }
    }
}
