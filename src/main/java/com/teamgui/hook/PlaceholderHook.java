package com.teamgui.hook;

import com.booksaw.betterTeams.Team;
import com.teamgui.BetterTeamsGUI;
import com.teamgui.util.MoneyFormatter;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class PlaceholderHook extends PlaceholderExpansion {

    private final BetterTeamsGUI plugin;

    public PlaceholderHook(BetterTeamsGUI plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "teamgui";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Sanjeev";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        Team team = Team.getTeam(player);
        if (team == null) return "None";

        if (params.equalsIgnoreCase("balance_short")) {
            return MoneyFormatter.formatShort(team.getMoney());
        }
        if (params.equalsIgnoreCase("team_name")) {
            return team.getName();
        }
        return null;
    }
}
