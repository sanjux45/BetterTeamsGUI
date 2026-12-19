package com.teamgui.config;

import com.teamgui.BetterTeamsGUI;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {

    private final BetterTeamsGUI plugin;
    private final Map<String, FileConfiguration> menuConfigs = new HashMap<>();

    private static final String[] MENU_FILES = {
            "main_menu",
            "no_team_menu",
            "bank_menu",
            "options_menu",
            "color_menu",
            "members_menu",
            "confirm_menu"
    };

    public ConfigManager(BetterTeamsGUI plugin) {
        this.plugin = plugin;
        loadAll();
    }

    public void loadAll() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        File menusDir = new File(plugin.getDataFolder(), "menus");
        if (!menusDir.exists()) {
            menusDir.mkdirs();
        }

        menuConfigs.clear();
        for (String name : MENU_FILES) {
            String resourcePath = "menus/" + name + ".yml";
            File file = new File(plugin.getDataFolder(), resourcePath);
            if (!file.exists()) {
                plugin.saveResource(resourcePath, false);
            }
            menuConfigs.put(name, YamlConfiguration.loadConfiguration(file));
        }
    }

    public FileConfiguration getMenu(String name) {
        return menuConfigs.get(name);
    }

    public FileConfiguration getMainConfig() {
        return plugin.getConfig();
    }
}
