package com.teamgui.gui;

import com.booksaw.betterTeams.Team;
import com.booksaw.betterTeams.TeamPlayer;
import com.teamgui.BetterTeamsGUI;
import com.teamgui.util.MoneyFormatter;
import net.milkbowl.vault.economy.Economy;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GuiManager implements Listener {

    private final BetterTeamsGUI plugin;
    private final Map<UUID, String> confirmAction = new HashMap<>();
    private final Set<UUID> returnFromEchest = new HashSet<>();

    private static final Pattern HEX_TAG_PATTERN = Pattern.compile("<(#[a-fA-F0-9]{6})>");
    private static final Map<String, String> MINI_TAGS = new LinkedHashMap<>();

    static {
        MINI_TAGS.put("<black>", "&0");
        MINI_TAGS.put("<dark_blue>", "&1");
        MINI_TAGS.put("<dark_green>", "&2");
        MINI_TAGS.put("<dark_aqua>", "&3");
        MINI_TAGS.put("<dark_red>", "&4");
        MINI_TAGS.put("<dark_purple>", "&5");
        MINI_TAGS.put("<gold>", "&6");
        MINI_TAGS.put("<gray>", "&7");
        MINI_TAGS.put("<grey>", "&7");
        MINI_TAGS.put("<dark_gray>", "&8");
        MINI_TAGS.put("<dark_grey>", "&8");
        MINI_TAGS.put("<blue>", "&9");
        MINI_TAGS.put("<green>", "&a");
        MINI_TAGS.put("<aqua>", "&b");
        MINI_TAGS.put("<red>", "&c");
        MINI_TAGS.put("<light_purple>", "&d");
        MINI_TAGS.put("<yellow>", "&e");
        MINI_TAGS.put("<white>", "&f");
        MINI_TAGS.put("<bold>", "&l");
        MINI_TAGS.put("<b>", "&l");
        MINI_TAGS.put("<italic>", "&o");
        MINI_TAGS.put("<i>", "&o");
        MINI_TAGS.put("<underlined>", "&n");
        MINI_TAGS.put("<u>", "&n");
        MINI_TAGS.put("<strikethrough>", "&m");
        MINI_TAGS.put("<st>", "&m");
        MINI_TAGS.put("<obfuscated>", "&k");
        MINI_TAGS.put("<reset>", "&r");
    }

    public GuiManager(BetterTeamsGUI plugin) {
        this.plugin = plugin;
    }

    public String color(String s) {
        if (s == null) return "";
        String result = s;

        for (Map.Entry<String, String> entry : MINI_TAGS.entrySet()) {
            result = result.replaceAll("(?i)" + Pattern.quote(entry.getKey()), entry.getValue());
        }
        result = result.replaceAll("(?i)</[a-z_#0-9]+>", "&r");

        Matcher matcher = HEX_TAG_PATTERN.matcher(result);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            try {
                matcher.appendReplacement(sb, net.md_5.bungee.api.ChatColor.of(hex).toString());
            } catch (Exception e) {
                matcher.appendReplacement(sb, "");
            }
        }
        matcher.appendTail(sb);

        return ChatColor.translateAlternateColorCodes('&', sb.toString());
    }

    private void playSound(Player p, String key) {
        try {
            Sound sound = Sound.valueOf(plugin.getConfigManager().getMainConfig().getString("sounds." + key, "UI_BUTTON_CLICK"));
            p.playSound(p.getLocation(), sound, 0.7f, 1.0f);
        } catch (Exception ignored) {}
    }

    private ItemStack createItem(Material mat, String name, List<String> lore, boolean enchanted) {
        ItemStack item = new ItemStack(mat == null ? Material.STONE : mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            if (lore != null && !lore.isEmpty()) {
                List<String> colored = new ArrayList<>();
                for (String line : lore) colored.add(color(line));
                meta.setLore(colored);
            }
            if (enchanted) {
                meta.addEnchant(Enchantment.MENDING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack buildConfiguredItem(ConfigurationSection sec, Map<String, String> placeholders) {
        if (sec == null) return new ItemStack(Material.STONE);
        Material mat = Material.matchMaterial(sec.getString("material", "STONE"));
        String name = applyPlaceholders(sec.getString("name", ""), placeholders);
        boolean enchanted = sec.getBoolean("enchanted", false);
        List<String> lore = new ArrayList<>();
        for (String line : sec.getStringList("lore")) {
            lore.add(applyPlaceholders(line, placeholders));
        }
        return createItem(mat, name, lore, enchanted);
    }

    private String applyPlaceholders(String text, Map<String, String> placeholders) {
        if (text == null) return "";
        if (placeholders == null) return text;
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue() == null ? "" : entry.getValue());
        }
        return result;
    }

    private Map<String, String> getTeamPlaceholders(Player player, Team team) {
        Map<String, String> map = new HashMap<>();
        Economy econ = plugin.getEconomy();
        String playerBal = econ != null ? MoneyFormatter.formatShort(econ.getBalance(player)) : "N/A";
        map.put("%player_balance%", playerBal);
        if (team != null) {
            map.put("%team_name%", team.getName());
            map.put("%team_tag%", team.getTag());
            map.put("%team_description%", team.getDescription());
            map.put("%team_online%", String.valueOf(team.getOnlineMembers().size()));
            map.put("%team_members%", String.valueOf(team.getMembers().size()));
            map.put("%team_score%", String.valueOf(team.getScore()));
            map.put("%team_balance%", MoneyFormatter.formatShort(team.getMoney()));
            map.put("%team_pvp%", team.isPvp() ? "&aON" : "&cOFF");
            map.put("%team_open%", team.isOpen() ? "&aOPEN" : "&cINVITE ONLY");
        }
        return map;
    }

    private void fillBorder(Inventory inv, FileConfiguration cfg) {
        if (!cfg.getBoolean("border.enabled", true)) return;
        Material mat = Material.matchMaterial(cfg.getString("border.material", "GRAY_STAINED_GLASS_PANE"));
        String name = cfg.getString("border.name", " ");
        boolean enchanted = cfg.getBoolean("border.enchanted", false);
        ItemStack pane = createItem(mat, name, null, enchanted);
        int size = inv.getSize();
        int rows = size / 9;
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
                inv.setItem(i, pane);
            }
        }
    }

    private int validSize(int size, int fallback) {
        if (size >= 9 && size <= 54 && size % 9 == 0) return size;
        return fallback;
    }

    public void openSmartMenu(Player player) {
        Team team = Team.getTeam(player);
        if (team == null) {
            openNoTeamMenu(player);
        } else {
            openMainMenu(player, team);
        }
    }

    // ==================== 1. NO-TEAM MENU ====================
    public void openNoTeamMenu(Player player) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("no_team_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 27), 27), color(cfg.getString("title", "&8Create or Join a Team")));
        fillBorder(inv, cfg);

        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, null));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 2. MAIN MENU ====================
    public void openMainMenu(Player player, Team team) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("main_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 54), 54), color(cfg.getString("title", "&8Team Management")));
        fillBorder(inv, cfg);

        Map<String, String> ph = getTeamPlaceholders(player, team);
        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, ph));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 3. TEAM OPTIONS MENU ====================
    public void openOptionsMenu(Player player, Team team) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("options_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 54), 54), color(cfg.getString("title", "&8Team Options")));
        fillBorder(inv, cfg);

        Map<String, String> ph = getTeamPlaceholders(player, team);
        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, ph));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 4. COLOR PICKER MENU ====================
    public void openColorMenu(Player player) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("color_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 27), 27), color(cfg.getString("title", "&8Select Team Color")));
        fillBorder(inv, cfg);

        ConfigurationSection colors = cfg.getConfigurationSection("colors");
        if (colors != null) {
            for (String key : colors.getKeys(false)) {
                ConfigurationSection sec = colors.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, null));
                }
            }
        }

        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, null));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 5. TEAM BANK MENU ====================
    public void openBankMenu(Player player, Team team) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("bank_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 54), 54), color(cfg.getString("title", "&8Team Bank")));
        fillBorder(inv, cfg);

        Map<String, String> ph = getTeamPlaceholders(player, team);
        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, ph));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 6. MEMBERS MENU ====================
    public void openMembersMenu(Player player, Team team) {
        FileConfiguration cfg = plugin.getConfigManager().getMenu("members_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 54), 54), color(cfg.getString("title", "&8Team Members")));
        fillBorder(inv, cfg);

        List<Integer> memberSlots = cfg.getIntegerList("member-slots");
        String headNameFmt = cfg.getString("member-head.name", "&e%player_name%");
        List<String> headLoreFmt = cfg.getStringList("member-head.lore");

        int idx = 0;
        for (TeamPlayer tp : team.getMembers().getClone()) {
            if (idx >= memberSlots.size()) break;
            int slot = memberSlots.get(idx++);
            if (slot < 0 || slot >= inv.getSize()) continue;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(tp.getPlayer());
                String pName = tp.getPlayer().getName() != null ? tp.getPlayer().getName() : "Unknown";
                String status = tp.getPlayer().isOnline() ? "&aOnline" : "&7Offline";
                Map<String, String> ph = Map.of(
                        "%player_name%", pName,
                        "%player_rank%", tp.getRank().name(),
                        "%player_status%", status
                );
                meta.setDisplayName(color(applyPlaceholders(headNameFmt, ph)));
                List<String> lore = new ArrayList<>();
                for (String line : headLoreFmt) {
                    lore.add(color(applyPlaceholders(line, ph)));
                }
                meta.setLore(lore);
                head.setItemMeta(meta);
            }
            inv.setItem(slot, head);
        }

        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, null));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== 7. CONFIRM MENU ====================
    public void openConfirmMenu(Player player, String action) {
        confirmAction.put(player.getUniqueId(), action);
        FileConfiguration cfg = plugin.getConfigManager().getMenu("confirm_menu");
        Inventory inv = Bukkit.createInventory(null, validSize(cfg.getInt("size", 27), 27), color(cfg.getString("title", "&cConfirm Action")));
        fillBorder(inv, cfg);

        Map<String, String> ph = Map.of("%action%", action);
        ConfigurationSection items = cfg.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection sec = items.getConfigurationSection(key);
                if (sec == null) continue;
                int slot = sec.getInt("slot", -1);
                if (slot >= 0 && slot < inv.getSize()) {
                    inv.setItem(slot, buildConfiguredItem(sec, ph));
                }
            }
        }
        player.openInventory(inv);
    }

    // ==================== VIRTUAL ANVIL HELPER ====================
    private void openAnvil(Player player, String title, String defaultText, java.util.function.Consumer<String> onComplete) {
        new AnvilGUI.Builder()
                .plugin(plugin)
                .title(title)
                .text(defaultText)
                .itemLeft(new ItemStack(Material.PAPER))
                .onClick((slot, stateSnapshot) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return Collections.emptyList();
                    }
                    String text = stateSnapshot.getText().trim();
                    Bukkit.getScheduler().runTask(plugin, () -> onComplete.accept(text));
                    return Collections.singletonList(AnvilGUI.ResponseAction.close());
                })
                .open(player);
    }

    // ==================== BANK TRANSACTIONS ====================
    private void handleDeposit(Player player, Team team, double amount) {
        Economy econ = plugin.getEconomy();
        FileConfiguration mainCfg = plugin.getConfigManager().getMainConfig();
        String prefix = mainCfg.getString("messages.prefix", "");
        if (econ == null) {
            player.sendMessage(color(prefix + "&cVault economy not found!"));
            return;
        }
        if (amount <= 0) {
            player.sendMessage(color(prefix + mainCfg.getString("messages.invalid-amount")));
            playSound(player, "error");
            return;
        }
        if (!econ.has(player, amount)) {
            player.sendMessage(color(prefix + mainCfg.getString("messages.not-enough-money")));
            playSound(player, "error");
            return;
        }
        econ.withdrawPlayer(player, amount);
        team.setMoney(team.getMoney() + amount);
        player.sendMessage(color(prefix + mainCfg.getString("messages.deposited", "&aDeposited $%amount%")
                .replace("%amount%", MoneyFormatter.formatShort(amount))));
        playSound(player, "success");
        openBankMenu(player, team);
    }

    private void handleWithdraw(Player player, Team team, double amount) {
        Economy econ = plugin.getEconomy();
        FileConfiguration mainCfg = plugin.getConfigManager().getMainConfig();
        String prefix = mainCfg.getString("messages.prefix", "");
        if (econ == null) {
            player.sendMessage(color(prefix + "&cVault economy not found!"));
            return;
        }
        if (amount <= 0) {
            player.sendMessage(color(prefix + mainCfg.getString("messages.invalid-amount")));
            playSound(player, "error");
            return;
        }
        if (team.getMoney() < amount) {
            player.sendMessage(color(prefix + mainCfg.getString("messages.not-enough-team-money")));
            playSound(player, "error");
            return;
        }
        team.setMoney(team.getMoney() - amount);
        econ.depositPlayer(player, amount);
        player.sendMessage(color(prefix + mainCfg.getString("messages.withdrawn", "&aWithdrew $%amount%")
                .replace("%amount%", MoneyFormatter.formatShort(amount))));
        playSound(player, "success");
        openBankMenu(player, team);
    }

    // ==================== ENDER CHEST AUTO-BACK ====================
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        UUID uuid = player.getUniqueId();
        if (returnFromEchest.contains(uuid)) {
            String title = event.getView().getTitle();
            String mainTitle = color(plugin.getConfigManager().getMenu("main_menu").getString("title", "&8Team Management"));
            if (title.equals(mainTitle)) return;

            returnFromEchest.remove(uuid);
            Team team = Team.getTeam(player);
            if (team != null) {
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (player.isOnline()) {
                        openMainMenu(player, team);
                    }
                }, 1L);
            }
        }
    }

    // ==================== CLICK HANDLER ====================
    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        ItemStack clicked = event.getCurrentItem();

        FileConfiguration mainCfg = plugin.getConfigManager().getMainConfig();
        FileConfiguration mainMenu = plugin.getConfigManager().getMenu("main_menu");
        FileConfiguration noTeamMenu = plugin.getConfigManager().getMenu("no_team_menu");
        FileConfiguration optionsMenu = plugin.getConfigManager().getMenu("options_menu");
        FileConfiguration bankMenu = plugin.getConfigManager().getMenu("bank_menu");
        FileConfiguration membersMenu = plugin.getConfigManager().getMenu("members_menu");
        FileConfiguration colorMenu = plugin.getConfigManager().getMenu("color_menu");
        FileConfiguration confirmMenu = plugin.getConfigManager().getMenu("confirm_menu");

        String mainTitle = color(mainMenu.getString("title", "&8Team Management"));
        String noTeamTitle = color(noTeamMenu.getString("title", "&8Create or Join a Team"));
        String optionsTitle = color(optionsMenu.getString("title", "&8Team Options"));
        String bankTitle = color(bankMenu.getString("title", "&8Team Bank"));
        String membersTitle = color(membersMenu.getString("title", "&8Team Members"));
        String colorTitle = color(colorMenu.getString("title", "&8Select Team Color"));
        String confirmTitle = color(confirmMenu.getString("title", "&cConfirm Action"));

        if (!title.equals(mainTitle) && !title.equals(noTeamTitle) && !title.equals(optionsTitle)
                && !title.equals(bankTitle) && !title.equals(membersTitle) && !title.equals(colorTitle)
                && !title.equals(confirmTitle)) {
            return;
        }

        event.setCancelled(true);
        if (clicked == null || clicked.getType() == Material.AIR) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) return;

        // --- NO-TEAM MENU ---
        if (title.equals(noTeamTitle)) {
            if (slot == noTeamMenu.getInt("items.close.slot", 22)) {
                playSound(player, "click");
                player.closeInventory();
            } else if (slot == noTeamMenu.getInt("items.create_team.slot", 11)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.create-team", "Enter Team Name"),
                        mainCfg.getString("anvil-titles.create-team-default", "MyTeam"),
                        name -> player.performCommand("team create " + name));
            } else if (slot == noTeamMenu.getInt("items.view_invites.slot", 13)) {
                playSound(player, "click");
                player.closeInventory();
                player.performCommand("team join");
            } else if (slot == noTeamMenu.getInt("items.top_teams.slot", 15)) {
                playSound(player, "click");
                player.closeInventory();
                player.performCommand("team top");
            }
            return;
        }

        Team team = Team.getTeam(player);
        if (team == null) {
            player.closeInventory();
            return;
        }

        // --- MAIN MENU ---
        if (title.equals(mainTitle)) {
            if (slot == mainMenu.getInt("items.close.slot", 49)) {
                playSound(player, "click");
                player.closeInventory();
            } else if (slot == mainMenu.getInt("items.members.slot", 12)) {
                playSound(player, "click");
                openMembersMenu(player, team);
            } else if (slot == mainMenu.getInt("items.team_bank.slot", 13)) {
                playSound(player, "click");
                openBankMenu(player, team);
            } else if (slot == mainMenu.getInt("items.team_home.slot", 14)) {
                playSound(player, "click");
                player.closeInventory();
                if (event.isRightClick()) player.performCommand("team sethome");
                else player.performCommand("team home");
            } else if (slot == mainMenu.getInt("items.ender_chest.slot", 15)) {
                playSound(player, "click");
                returnFromEchest.add(player.getUniqueId());
                player.closeInventory();
                player.performCommand("team echest");
            } else if (slot == mainMenu.getInt("items.allies.slot", 20)) {
                playSound(player, "click");
                player.closeInventory();
                player.performCommand("team ally");
            } else if (slot == mainMenu.getInt("items.team_warps.slot", 21)) {
                playSound(player, "click");
                player.closeInventory();
                player.performCommand("team warp");
            } else if (slot == mainMenu.getInt("items.top_teams.slot", 22)) {
                playSound(player, "click");
                player.closeInventory();
                player.performCommand("team top");
            } else if (slot == mainMenu.getInt("items.team_chat.slot", 23)) {
                playSound(player, "click");
                player.performCommand("team chat");
            } else if (slot == mainMenu.getInt("items.team_options.slot", 24)) {
                playSound(player, "click");
                openOptionsMenu(player, team);
            } else if (slot == mainMenu.getInt("items.leave_team.slot", 40)) {
                playSound(player, "click");
                openConfirmMenu(player, "LEAVE");
            }
            return;
        }

        // --- TEAM OPTIONS MENU ---
        if (title.equals(optionsTitle)) {
            if (slot == optionsMenu.getInt("items.close.slot", 49)) {
                playSound(player, "click");
                player.closeInventory();
            } else if (slot == optionsMenu.getInt("items.back.slot", 48)) {
                playSound(player, "click");
                openMainMenu(player, team);
            } else if (slot == optionsMenu.getInt("items.team_color.slot", 11)) {
                playSound(player, "click");
                openColorMenu(player);
            } else if (slot == optionsMenu.getInt("items.rename_team.slot", 12)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.rename-team", "New Team Name"),
                        ChatColor.stripColor(color(team.getName())),
                        name -> player.performCommand("team name " + name));
            } else if (slot == optionsMenu.getInt("items.team_tag.slot", 13)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.team-tag", "New Team Tag"),
                        ChatColor.stripColor(color(team.getTag())),
                        tag -> player.performCommand("team tag " + tag));
            } else if (slot == optionsMenu.getInt("items.team_description.slot", 14)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.team-description", "Team Description"),
                        mainCfg.getString("anvil-titles.team-description-default", "Best team!"),
                        desc -> player.performCommand("team description " + desc));
            } else if (slot == optionsMenu.getInt("items.pvp_toggle.slot", 15)) {
                playSound(player, "click");
                player.performCommand("team pvp");
                Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
            } else if (slot == optionsMenu.getInt("items.open_toggle.slot", 22)) {
                playSound(player, "click");
                player.performCommand("team open");
                Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
            } else if (slot == optionsMenu.getInt("items.delete_team.slot", 40)) {
                playSound(player, "click");
                openConfirmMenu(player, "DISBAND");
            }
            return;
        }

        // --- COLOR PICKER MENU ---
        if (title.equals(colorTitle)) {
            if (slot == colorMenu.getInt("items.close.slot", 22)) {
                playSound(player, "click");
                player.closeInventory();
                return;
            }
            if (slot == colorMenu.getInt("items.back.slot", 21)) {
                playSound(player, "click");
                openOptionsMenu(player, team);
                return;
            }
            ConfigurationSection colors = colorMenu.getConfigurationSection("colors");
            if (colors != null) {
                for (String key : colors.getKeys(false)) {
                    ConfigurationSection sec = colors.getConfigurationSection(key);
                    if (sec != null && sec.getInt("slot", -1) == slot) {
                        playSound(player, "click");
                        String code = sec.getString("color-code", "f");
                        player.performCommand("team color " + code);
                        Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
                        return;
                    }
                }
            }
            return;
        }

        // --- TEAM BANK MENU ---
        if (title.equals(bankTitle)) {
            if (slot == bankMenu.getInt("items.close.slot", 49)) {
                playSound(player, "click");
                player.closeInventory();
                return;
            }
            if (slot == bankMenu.getInt("items.back.slot", 48)) {
                playSound(player, "click");
                openMainMenu(player, team);
                return;
            }
            if (slot == bankMenu.getInt("items.custom_deposit.slot", 24)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.custom-deposit", "Deposit Amount"),
                        mainCfg.getString("anvil-titles.custom-deposit-default", "10k"),
                        text -> handleDeposit(player, team, MoneyFormatter.parseAmount(text)));
                return;
            }
            if (slot == bankMenu.getInt("items.custom_withdraw.slot", 33)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.custom-withdraw", "Withdraw Amount"),
                        mainCfg.getString("anvil-titles.custom-withdraw-default", "10k"),
                        text -> handleWithdraw(player, team, MoneyFormatter.parseAmount(text)));
                return;
            }
            ConfigurationSection items = bankMenu.getConfigurationSection("items");
            if (items != null) {
                for (String key : items.getKeys(false)) {
                    ConfigurationSection sec = items.getConfigurationSection(key);
                    if (sec == null || sec.getInt("slot", -1) != slot) continue;
                    if (key.startsWith("deposit_")) {
                        handleDeposit(player, team, sec.getDouble("amount", 0));
                        return;
                    } else if (key.startsWith("withdraw_")) {
                        handleWithdraw(player, team, sec.getDouble("amount", 0));
                        return;
                    }
                }
            }
            return;
        }

        // --- MEMBERS MENU ---
        if (title.equals(membersTitle)) {
            if (slot == membersMenu.getInt("items.close.slot", 49)) {
                playSound(player, "click");
                player.closeInventory();
                return;
            }
            if (slot == membersMenu.getInt("items.back.slot", 48)) {
                playSound(player, "click");
                openMainMenu(player, team);
                return;
            }
            if (slot == membersMenu.getInt("items.invite.slot", 40)) {
                playSound(player, "click");
                openAnvil(player, mainCfg.getString("anvil-titles.invite-player", "Invite Player"),
                        mainCfg.getString("anvil-titles.invite-player-default", "PlayerName"),
                        target -> player.performCommand("team invite " + target));
                return;
            }
            if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
                playSound(player, "click");
                String targetName = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                if (event.isShiftClick() && event.isRightClick()) {
                    player.performCommand("team kick " + targetName);
                } else if (event.isLeftClick()) {
                    player.performCommand("team promote " + targetName);
                } else if (event.isRightClick()) {
                    player.performCommand("team demote " + targetName);
                }
                Bukkit.getScheduler().runTaskLater(plugin, () -> openMembersMenu(player, team), 2L);
            }
            return;
        }

        // --- CONFIRM MENU ---
        if (title.equals(confirmTitle)) {
            if (slot == confirmMenu.getInt("items.close.slot", 22)) {
                playSound(player, "click");
                player.closeInventory();
                return;
            }
            String action = confirmAction.remove(player.getUniqueId());
            if (slot == confirmMenu.getInt("items.confirm.slot", 11) && action != null) {
                playSound(player, "click");
                player.closeInventory();
                if (action.equals("LEAVE")) player.performCommand("team leave");
                else if (action.equals("DISBAND")) player.performCommand("team disband");
            } else if (slot == confirmMenu.getInt("items.cancel.slot", 15)) {
                playSound(player, "click");
                openMainMenu(player, team);
            }
        }
    }
}
