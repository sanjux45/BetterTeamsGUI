package com.teamgui;

import com.teamgui.gui.GuiManager;
import com.teamgui.hook.PlaceholderHook;
import com.teamgui.listener.CommandListener;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class BetterTeamsGUI extends JavaPlugin {

    private Economy economy;
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        setupEconomy();

        this.guiManager = new GuiManager(this);
        getServer().getPluginManager().registerEvents(new CommandListener(this), this);
        getServer().getPluginManager().registerEvents(this.guiManager, this);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("Hooked into PlaceholderAPI! Use %teamgui_balance_short% for clean balance.");
        }

        getLogger().info("BetterTeamsGUI v1.1.0 enabled successfully!");
    }

    private void setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
            getLogger().info("Hooked into Vault Economy: " + economy.getName());
        }
    }

    public Economy getEconomy() {
        return economy;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("teamgui")) {
            if (!sender.hasPermission("teamgui.admin")) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', getConfig().getString("messages.no-permission", "&cNo permission.")));
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                reloadConfig();
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        getConfig().getString("messages.prefix", "") + getConfig().getString("messages.reloaded", "&aReloaded!")));
                return true;
            }
            sender.sendMessage(ChatColor.YELLOW + "Usage: /teamgui reload");
            return true;
        }
        return false;
    }
}
