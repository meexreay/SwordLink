package ru.themixray.swordlink.spigot;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import de.tr7zw.nbtapi.NBTItem;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import ru.themixray.swordlink.spigot.event.ItemsGaveEvent;
import ru.themixray.swordlink.spigot.event.PreItemsGiveEvent;
import ru.themixray.swordlink.spigot.util.ItemsSerializer;
import ru.themixray.swordlink.util.SocketMessaging;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SocketMessagingImpl extends SocketMessaging {
    private SwordLinkInstance instance;

    public SocketMessagingImpl(SwordLinkInstance instance) {
        super(instance.password, instance.port);

        this.instance = instance;
    }

    public String getClass(Player player) {
        if (player.hasPermission("class.voin") && player.permissionValue("class.voin").toBooleanOrElse(false)) return "voin";
        if (player.hasPermission("class.merchant") && player.permissionValue("class.merchant").toBooleanOrElse(false)) return "merchant";
        if (player.hasPermission("class.miner") && player.permissionValue("class.miner").toBooleanOrElse(false)) return "miner";
        return "";
    }

    public void giveeffect(Player player, PotionEffect effect) {
        removeeffect(player,effect);
        player.addPotionEffect(effect);
    }

    public void removeeffect(Player player, PotionEffect effect) {
        if (!player.hasPotionEffect(effect.getType())) return;
        PotionEffect has_e = player.getPotionEffect(effect.getType());
        if (has_e.getAmplifier() != effect.getAmplifier() || has_e.getDuration() != effect.getDuration()) return;
        player.removePotionEffect(effect.getType());
    }

    @Override
    public void onRecv(int port, ByteArrayDataInput msg, ByteArrayDataOutput output) {
        String command = msg.readUTF();

        if (command.equals("GetItems")) {
            String player_name = msg.readUTF();

            Player player = Bukkit.getPlayer(player_name);
            List<ItemStack> items = new java.util.ArrayList<>(Arrays.stream(player.getInventory().getContents()).toList());
            items.removeIf(o -> o != null && new NBTItem(o).hasTag("ItemJoin Name"));
            output.writeUTF(ItemsSerializer.serializeItems(items.toArray(ItemStack[]::new)));
            output.writeUTF(getClass(player));
        } else if (command.equals("SetItems")) {
            String name = msg.readUTF();
            String data = msg.readUTF();
            String class_name = msg.readUTF();

            new BukkitRunnable() {
                public void run() {
                    try {
                        Player player = Bukkit.getPlayer(name);
                        if (data.isEmpty()) {
                            player.getInventory().clear();
                        } else {
                            ItemStack[] inventory = ItemsSerializer.deserializeItems(data);
                            PreItemsGiveEvent event = new PreItemsGiveEvent(player, inventory);
                            Bukkit.getPluginManager().callEvent(event);
                            inventory = event.inventory;
                            player.getInventory().setContents(inventory);
                        }
                        Bukkit.getPluginManager().callEvent(new ItemsGaveEvent(player));
                        if (class_name.equals("voin")) {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.merchant");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.miner");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission set class.voin");
                            giveeffect(player, new PotionEffect(PotionEffectType.INCREASE_DAMAGE, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.FAST_DIGGING, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.REGENERATION, PotionEffect.INFINITE_DURATION, 0));
                            player.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(30);
                        } else if (class_name.equals("miner")) {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.merchant");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission set class.miner");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.voin");
                            player.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(20);
                            removeeffect(player, new PotionEffect(PotionEffectType.INCREASE_DAMAGE, PotionEffect.INFINITE_DURATION, 0));
                            giveeffect(player, new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0));
                            giveeffect(player, new PotionEffect(PotionEffectType.FAST_DIGGING, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.REGENERATION, PotionEffect.INFINITE_DURATION, 0));
                        } else if (class_name.equals("merchant")) {
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission set class.merchant");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.miner");
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user "+name+" permission unset class.voin");
                            player.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(20);
                            removeeffect(player, new PotionEffect(PotionEffectType.INCREASE_DAMAGE, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0));
                            removeeffect(player, new PotionEffect(PotionEffectType.FAST_DIGGING, PotionEffect.INFINITE_DURATION, 0));
                            giveeffect(player, new PotionEffect(PotionEffectType.REGENERATION, PotionEffect.INFINITE_DURATION, 0));
                        }
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }
            }.runTask(instance);
        }
    }

    public static String translateHexCodes(String message) {
        Pattern pattern = Pattern.compile("#[a-fA-F0-9]{6}");
        Matcher matcher = pattern.matcher(message);
        while (matcher.find()) {
            String hexCode = message.substring(matcher.start(), matcher.end());
            String replaceSharp = hexCode.replace('#', 'x');

            char[] ch = replaceSharp.toCharArray();
            StringBuilder builder = new StringBuilder("");
            for (char c : ch) {
                builder.append("&" + c);
            }

            message = message.replace(hexCode, builder.toString());
            matcher = pattern.matcher(message);
        }
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
