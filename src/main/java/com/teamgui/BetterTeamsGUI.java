package com.teamgui;

import com.teamgui.config.ConfigManager;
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
    private ConfigManager configManager;
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        setupEconomy();

        this.guiManager = new GuiManager(this);
        getServer().getPluginManager().registerEvents(new CommandListener(this), this);
        getServer().getPluginManager().registerEvents(this.guiManager, this);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderHook(this).register();
            getLogger().info("Hooked into PlaceholderAPI! Use %teamgui_balance_short% for clean balance.");
        }

        getLogger().info("BetterTeamsGUI v2.0.0 enabled with category-wise menu configs!");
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

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("betterteam")) {
            if (!sender.hasPermission("teamgui.admin")) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        configManager.getMainConfig().getString("messages.no-permission", "&cNo permission.")));
                return true;
            }
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                configManager.loadAll();
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&',
                        configManager.getMainConfig().getString("messages.prefix", "") +
                        configManager.getMainConfig().getString("messages.reloaded", "&aAll configs reloaded!")));
                return true;
            }
            sender.sendMessage(ChatColor.YELLOW + "Usage: /betterteam reload");
            return true;
        }
        return false;
    }
}
