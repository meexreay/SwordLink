package ru.themixray.swordlink.spigot.listener;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class RePotCommand implements CommandExecutor {
    public ReusablePotionsListener reusablePotionsListener;

    public RePotCommand(JavaPlugin plugin, ReusablePotionsListener reusablePotionsListener) {
        PluginCommand command = plugin.getCommand("repot");
        command.setExecutor(this);

        this.reusablePotionsListener = reusablePotionsListener;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args
    ) {
        String player_name = args[0];
        String potion = args[1];

        if (reusablePotionsListener.reusable_options.containsKey(potion)) {
            Player player = Bukkit.getPlayer(player_name);
            reusablePotionsListener.givePotion(player, reusablePotionsListener.reusable_options.get(potion).item());
        }

        return true;
    }
}
