package com.teamgui.listener;

import com.teamgui.BetterTeamsGUI;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class CommandListener implements Listener {

    private final BetterTeamsGUI plugin;

    public CommandListener(BetterTeamsGUI plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().trim().toLowerCase();
        if (msg.equals("/team") || msg.equals("/teams")) {
            Player player = event.getPlayer();
            if (!player.hasPermission("teamgui.use")) {
                return;
            }
            event.setCancelled(true);
            plugin.getGuiManager().openSmartMenu(player);
        }
    }
}
