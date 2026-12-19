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

        // Convert MiniMessage named tags (e.g., <yellow>SOG</yellow>)
        for (Map.Entry<String, String> entry : MINI_TAGS.entrySet()) {
            result = result.replaceAll("(?i)" + Pattern.quote(entry.getKey()), entry.getValue());
        }
        // Remove closing tags like </yellow>, </red>, etc. and reset color
        result = result.replaceAll("(?i)</[a-z_#0-9]+>", "&r");

        // Convert MiniMessage hex tags like <#FFAA00>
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
            Sound sound = Sound.valueOf(plugin.getConfig().getString("sounds." + key, "UI_BUTTON_CLICK"));
            p.playSound(p.getLocation(), sound, 0.7f, 1.0f);
        } catch (Exception ignored) {}
    }

    private ItemStack createItem(Material mat, String name, List<String> lore) {
        return createItem(mat, name, lore, false);
    }

    private ItemStack createItem(Material mat, String name, List<String> lore, boolean enchanted) {
        ItemStack item = new ItemStack(mat == null ? Material.STONE : mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(name));
            if (lore != null) {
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

    private void fillBorder(Inventory inv) {
        if (!plugin.getConfig().getBoolean("gui.border.enabled", true)) return;
        Material mat = Material.matchMaterial(plugin.getConfig().getString("gui.border.material", "GRAY_STAINED_GLASS_PANE"));
        ItemStack pane = createItem(mat, plugin.getConfig().getString("gui.border.name", " "), null);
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

    public void openSmartMenu(Player player) {
        Team team = Team.getTeam(player);
        if (team == null) {
            openNoTeamMenu(player);
        } else {
            openMainMenu(player, team);
        }
    }

    // ==================== NO-TEAM MENU (27-SLOT) ====================
    public void openNoTeamMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, color(plugin.getConfig().getString("gui.no-team-title", "&8Create or Join a Team")));
        fillBorder(inv);

        inv.setItem(11, createItem(Material.ANVIL, "&a&lCreate Team", Arrays.asList("&7Click to create a new team", "&7using Virtual Anvil.")));
        inv.setItem(13, createItem(Material.PAPER, "&e&lView Invites", Arrays.asList("&7View your pending team invites.")));
        inv.setItem(15, createItem(Material.GOLDEN_HELMET, "&6&lTop Teams", Arrays.asList("&7View the server's top teams.")));
        inv.setItem(22, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close.")));

        player.openInventory(inv);
    }

    // ==================== MAIN MENU (54-SLOT) ====================
    public void openMainMenu(Player player, Team team) {
        Inventory inv = Bukkit.createInventory(null, 54, color(plugin.getConfig().getString("gui.main-title", "&8Team Management")));
        fillBorder(inv);

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("gui.main-items");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection itemSec = sec.getConfigurationSection(key);
                if (itemSec == null) continue;
                int slot = itemSec.getInt("slot");
                Material mat = Material.matchMaterial(itemSec.getString("material", "STONE"));
                String name = itemSec.getString("name", key);
                List<String> lore = new ArrayList<>();
                for (String line : itemSec.getStringList("lore")) {
                    lore.add(line
                            .replace("%team_name%", team.getName())
                            .replace("%team_tag%", team.getTag())
                            .replace("%team_online%", String.valueOf(team.getOnlineMembers().size()))
                            .replace("%team_members%", String.valueOf(team.getMembers().size()))
                            .replace("%team_score%", String.valueOf(team.getScore()))
                            .replace("%team_balance%", MoneyFormatter.formatShort(team.getMoney()))
                    );
                }
                inv.setItem(slot, createItem(mat, name, lore));
            }
        }
        player.openInventory(inv);
    }

    // ==================== TEAM OPTIONS MENU (54-SLOT) ====================
    public void openOptionsMenu(Player player, Team team) {
        Inventory inv = Bukkit.createInventory(null, 54, color(plugin.getConfig().getString("gui.options-title", "&8Team Options")));
        fillBorder(inv);

        inv.setItem(11, createItem(Material.WHITE_WOOL, "&b&lTeam Color", Arrays.asList("&7Pick your team's display color.", "", "&eClick to choose!")));
        inv.setItem(12, createItem(Material.NAME_TAG, "&e&lRename Team", Arrays.asList("&7Current: &f" + team.getName(), "", "&eClick to rename!")));
        inv.setItem(13, createItem(Material.OAK_SIGN, "&6&lTeam Tag / Show Name", Arrays.asList("&7Current: &f" + team.getTag(), "", "&eClick to change!")));
        inv.setItem(14, createItem(Material.WRITABLE_BOOK, "&a&lTeam Description", Arrays.asList("&7Current: &f" + team.getDescription(), "", "&eClick to edit!")));
        inv.setItem(15, createItem(Material.DIAMOND_SWORD, "&c&lTeam PvP: " + (team.isPvp() ? "&aON" : "&cOFF"), Arrays.asList("&7Toggle friendly fire.", "", "&eClick to toggle!")));
        inv.setItem(22, createItem(Material.IRON_DOOR, "&3&lOpen Team: " + (team.isOpen() ? "&aOPEN" : "&cINVITE ONLY"), Arrays.asList("&7Toggle whether anyone can join.", "", "&eClick to toggle!")));
        inv.setItem(40, createItem(Material.TNT, "&4&lDelete / Disband Team", Arrays.asList("&cPermanently delete this team.", "&cOwner only!")));

        inv.setItem(48, createItem(Material.ARROW, "&e&lBack", Collections.singletonList("&7Return to Main Menu")));
        inv.setItem(49, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close")));

        player.openInventory(inv);
    }

    // ==================== COLOR PICKER MENU (27-SLOT) ====================
    public void openColorMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, color(plugin.getConfig().getString("gui.color-title", "&8Select Team Color")));
        fillBorder(inv);

        Map<Integer, Object[]> colors = new LinkedHashMap<>();
        colors.put(10, new Object[]{Material.RED_WOOL, "&cRed"});
        colors.put(11, new Object[]{Material.ORANGE_WOOL, "&6Gold"});
        colors.put(12, new Object[]{Material.YELLOW_WOOL, "&eYellow"});
        colors.put(13, new Object[]{Material.LIME_WOOL, "&aGreen"});
        colors.put(14, new Object[]{Material.LIGHT_BLUE_WOOL, "&bAqua"});
        colors.put(15, new Object[]{Material.BLUE_WOOL, "&9Blue"});
        colors.put(16, new Object[]{Material.PURPLE_WOOL, "&5Purple"});

        for (Map.Entry<Integer, Object[]> entry : colors.entrySet()) {
            inv.setItem(entry.getKey(), createItem((Material) entry.getValue()[0], (String) entry.getValue()[1], Collections.singletonList("&7Click to set team color.")));
        }

        inv.setItem(21, createItem(Material.ARROW, "&e&lBack", Collections.singletonList("&7Return to Team Options")));
        inv.setItem(22, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close")));

        player.openInventory(inv);
    }

    // ==================== TEAM BANK MENU (54-SLOT) ====================
    public void openBankMenu(Player player, Team team) {
        Inventory inv = Bukkit.createInventory(null, 54, color(plugin.getConfig().getString("gui.bank-title", "&8Team Bank")));
        fillBorder(inv);

        Economy econ = plugin.getEconomy();
        String playerBal = econ != null ? MoneyFormatter.formatShort(econ.getBalance(player)) : "N/A";

        // Amethyst Shard for Team Balance
        inv.setItem(13, createItem(Material.AMETHYST_SHARD, "&d&lBank Balance", Arrays.asList(
                "&7Team Balance: &6$" + MoneyFormatter.formatShort(team.getMoney()),
                "&7Your Balance: &a$" + playerBal
        ), true));

        // Deposit Row (Enchanted Paper)
        inv.setItem(20, createItem(Material.PAPER, "&a&lDeposit $1K", Collections.singletonList("&7Click to deposit $1,000"), true));
        inv.setItem(21, createItem(Material.PAPER, "&a&lDeposit $10K", Collections.singletonList("&7Click to deposit $10,000"), true));
        inv.setItem(22, createItem(Material.PAPER, "&a&lDeposit $100K", Collections.singletonList("&7Click to deposit $100,000"), true));
        inv.setItem(23, createItem(Material.PAPER, "&a&lDeposit $1M", Collections.singletonList("&7Click to deposit $1,000,000"), true));
        inv.setItem(24, createItem(Material.ANVIL, "&a&lCustom Deposit", Collections.singletonList("&7Type any amount (e.g. 500k, 10m)")));

        // Withdraw Row (Enchanted Paper)
        inv.setItem(29, createItem(Material.PAPER, "&c&lWithdraw $1K", Collections.singletonList("&7Click to withdraw $1,000"), true));
        inv.setItem(30, createItem(Material.PAPER, "&c&lWithdraw $10K", Collections.singletonList("&7Click to withdraw $10,000"), true));
        inv.setItem(31, createItem(Material.PAPER, "&c&lWithdraw $100K", Collections.singletonList("&7Click to withdraw $100,000"), true));
        inv.setItem(32, createItem(Material.PAPER, "&c&lWithdraw $1M", Collections.singletonList("&7Click to withdraw $1,000,000"), true));
        inv.setItem(33, createItem(Material.ANVIL, "&c&lCustom Withdraw", Collections.singletonList("&7Type any amount (e.g. 500k, 10m)")));

        inv.setItem(48, createItem(Material.ARROW, "&e&lBack", Collections.singletonList("&7Return to Main Menu")));
        inv.setItem(49, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close")));

        player.openInventory(inv);
    }

    // ==================== MEMBERS MENU (54-SLOT) ====================
    public void openMembersMenu(Player player, Team team) {
        Inventory inv = Bukkit.createInventory(null, 54, color(plugin.getConfig().getString("gui.members-title", "&8Team Members")));
        fillBorder(inv);

        int[] innerSlots = {
                10,11,12,13,14,15,16,
                19,20,21,22,23,24,25,
                28,29,30,31,32,33,34
        };

        int idx = 0;
        for (TeamPlayer tp : team.getMembers().getClone()) {
            if (idx >= innerSlots.length) break;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(tp.getPlayer());
                String status = tp.getPlayer().isOnline() ? "&aOnline" : "&7Offline";
                meta.setDisplayName(color("&e" + tp.getPlayer().getName()));
                meta.setLore(Arrays.asList(
                        color("&7Rank: &b" + tp.getRank().name()),
                        color("&7Status: " + status),
                        "",
                        color("&eLeft-Click: &aPromote"),
                        color("&eRight-Click: &6Demote"),
                        color("&eShift+Right-Click: &cKick")
                ));
                head.setItemMeta(meta);
            }
            inv.setItem(innerSlots[idx++], head);
        }

        inv.setItem(40, createItem(Material.EMERALD, "&a&lInvite Player", Collections.singletonList("&7Click to invite a player via Anvil.")));
        inv.setItem(48, createItem(Material.ARROW, "&e&lBack", Collections.singletonList("&7Return to Main Menu")));
        inv.setItem(49, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close")));

        player.openInventory(inv);
    }

    // ==================== CONFIRM MENU (27-SLOT) ====================
    public void openConfirmMenu(Player player, String action) {
        confirmAction.put(player.getUniqueId(), action);
        Inventory inv = Bukkit.createInventory(null, 27, color(plugin.getConfig().getString("gui.confirm-title", "&cConfirm Action")));
        fillBorder(inv);

        inv.setItem(11, createItem(Material.LIME_WOOL, "&a&lCONFIRM", Collections.singletonList("&7Click to confirm: &e" + action)));
        inv.setItem(15, createItem(Material.RED_WOOL, "&c&lCANCEL", Collections.singletonList("&7Click to go back.")));
        inv.setItem(22, createItem(Material.BARRIER, "&c&lClose GUI", Collections.singletonList("&7Click to close.")));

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
        if (econ == null) {
            player.sendMessage(color("&cVault economy not found!"));
            return;
        }
        if (amount <= 0) {
            player.sendMessage(color(plugin.getConfig().getString("messages.prefix") + plugin.getConfig().getString("messages.invalid-amount")));
            playSound(player, "error");
            return;
        }
        if (!econ.has(player, amount)) {
            player.sendMessage(color(plugin.getConfig().getString("messages.prefix") + plugin.getConfig().getString("messages.not-enough-money")));
            playSound(player, "error");
            return;
        }
        econ.withdrawPlayer(player, amount);
        team.setMoney(team.getMoney() + amount);
        player.sendMessage(color(plugin.getConfig().getString("messages.prefix") +
                plugin.getConfig().getString("messages.deposited", "&aDeposited $%amount%").replace("%amount%", MoneyFormatter.formatShort(amount))));
        playSound(player, "success");
        openBankMenu(player, team);
    }

    private void handleWithdraw(Player player, Team team, double amount) {
        Economy econ = plugin.getEconomy();
        if (econ == null) {
            player.sendMessage(color("&cVault economy not found!"));
            return;
        }
        if (amount <= 0) {
            player.sendMessage(color(plugin.getConfig().getString("messages.prefix") + plugin.getConfig().getString("messages.invalid-amount")));
            playSound(player, "error");
            return;
        }
        if (team.getMoney() < amount) {
            player.sendMessage(color(plugin.getConfig().getString("messages.prefix") + plugin.getConfig().getString("messages.not-enough-team-money")));
            playSound(player, "error");
            return;
        }
        team.setMoney(team.getMoney() - amount);
        econ.depositPlayer(player, amount);
        player.sendMessage(color(plugin.getConfig().getString("messages.prefix") +
                plugin.getConfig().getString("messages.withdrawn", "&aWithdrew $%amount%").replace("%amount%", MoneyFormatter.formatShort(amount))));
        playSound(player, "success");
        openBankMenu(player, team);
    }

    // ==================== ENDER CHEST AUTO-BACK HANDLER ====================
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        UUID uuid = player.getUniqueId();
        if (returnFromEchest.contains(uuid)) {
            String title = event.getView().getTitle();
            String mainTitle = color(plugin.getConfig().getString("gui.main-title", "&8Team Management"));
            // Ignore the close event of the Main Menu itself when transitioning to Ender Chest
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

        String mainTitle = color(plugin.getConfig().getString("gui.main-title", "&8Team Management"));
        String noTeamTitle = color(plugin.getConfig().getString("gui.no-team-title", "&8Create or Join a Team"));
        String optionsTitle = color(plugin.getConfig().getString("gui.options-title", "&8Team Options"));
        String bankTitle = color(plugin.getConfig().getString("gui.bank-title", "&8Team Bank"));
        String membersTitle = color(plugin.getConfig().getString("gui.members-title", "&8Team Members"));
        String colorTitle = color(plugin.getConfig().getString("gui.color-title", "&8Select Team Color"));
        String confirmTitle = color(plugin.getConfig().getString("gui.confirm-title", "&cConfirm Action"));

        if (!title.equals(mainTitle) && !title.equals(noTeamTitle) && !title.equals(optionsTitle)
                && !title.equals(bankTitle) && !title.equals(membersTitle) && !title.equals(colorTitle)
                && !title.equals(confirmTitle)) {
            return;
        }

        event.setCancelled(true);
        if (clicked == null || clicked.getType() == Material.AIR) return;
        if (clicked.getType().name().endsWith("GLASS_PANE")) return;

        int slot = event.getRawSlot();
        if (clicked.getType() == Material.BARRIER) {
            playSound(player, "click");
            player.closeInventory();
            return;
        }

        Team team = Team.getTeam(player);

        // --- NO-TEAM MENU ---
        if (title.equals(noTeamTitle)) {
            playSound(player, "click");
            if (slot == 11) {
                openAnvil(player, "Enter Team Name", "MyTeam", name -> player.performCommand("team create " + name));
            } else if (slot == 13) {
                player.closeInventory();
                player.performCommand("team join");
            } else if (slot == 15) {
                player.closeInventory();
                player.performCommand("team top");
            }
            return;
        }

        if (team == null) {
            player.closeInventory();
            return;
        }

        // --- MAIN MENU ---
        if (title.equals(mainTitle)) {
            playSound(player, "click");
            ConfigurationSection sec = plugin.getConfig().getConfigurationSection("gui.main-items");
            if (sec == null) return;

            if (slot == sec.getInt("members.slot")) {
                openMembersMenu(player, team);
            } else if (slot == sec.getInt("team_bank.slot")) {
                openBankMenu(player, team);
            } else if (slot == sec.getInt("team_home.slot")) {
                player.closeInventory();
                if (event.isRightClick()) player.performCommand("team sethome");
                else player.performCommand("team home");
            } else if (slot == sec.getInt("ender_chest.slot")) {
                returnFromEchest.add(player.getUniqueId());
                player.closeInventory();
                player.performCommand("team echest");
            } else if (slot == sec.getInt("allies.slot")) {
                player.closeInventory();
                player.performCommand("team ally");
            } else if (slot == sec.getInt("team_warps.slot")) {
                player.closeInventory();
                player.performCommand("team warp");
            } else if (slot == sec.getInt("top_teams.slot")) {
                player.closeInventory();
                player.performCommand("team top");
            } else if (slot == sec.getInt("team_chat.slot")) {
                player.performCommand("team chat");
            } else if (slot == sec.getInt("team_options.slot")) {
                openOptionsMenu(player, team);
            } else if (slot == sec.getInt("leave_team.slot")) {
                openConfirmMenu(player, "LEAVE");
            }
            return;
        }

        // --- TEAM OPTIONS MENU ---
        if (title.equals(optionsTitle)) {
            playSound(player, "click");
            if (slot == 48) { openMainMenu(player, team); return; }
            if (slot == 11) {
                openColorMenu(player);
            } else if (slot == 12) {
                openAnvil(player, "New Team Name", ChatColor.stripColor(color(team.getName())), name -> player.performCommand("team name " + name));
            } else if (slot == 13) {
                openAnvil(player, "New Team Tag", ChatColor.stripColor(color(team.getTag())), tag -> player.performCommand("team tag " + tag));
            } else if (slot == 14) {
                openAnvil(player, "Team Description", "Best team!", desc -> player.performCommand("team description " + desc));
            } else if (slot == 15) {
                player.performCommand("team pvp");
                Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
            } else if (slot == 22) {
                player.performCommand("team open");
                Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
            } else if (slot == 40) {
                openConfirmMenu(player, "DISBAND");
            }
            return;
        }

        // --- COLOR PICKER MENU ---
        if (title.equals(colorTitle)) {
            playSound(player, "click");
            if (slot == 21) { openOptionsMenu(player, team); return; }
            Map<Integer, String> colorCodes = Map.of(
                    10, "c", 11, "6", 12, "e", 13, "a", 14, "b", 15, "9", 16, "5"
            );
            if (colorCodes.containsKey(slot)) {
                player.performCommand("team color " + colorCodes.get(slot));
                Bukkit.getScheduler().runTaskLater(plugin, () -> openOptionsMenu(player, team), 2L);
            }
            return;
        }

        // --- TEAM BANK MENU ---
        if (title.equals(bankTitle)) {
            if (slot == 48) { playSound(player, "click"); openMainMenu(player, team); return; }
            if (slot == 20) handleDeposit(player, team, 1_000);
            else if (slot == 21) handleDeposit(player, team, 10_000);
            else if (slot == 22) handleDeposit(player, team, 100_000);
            else if (slot == 23) handleDeposit(player, team, 1_000_000);
            else if (slot == 24) {
                openAnvil(player, "Deposit Amount", "10k", text -> handleDeposit(player, team, MoneyFormatter.parseAmount(text)));
            } else if (slot == 29) handleWithdraw(player, team, 1_000);
            else if (slot == 30) handleWithdraw(player, team, 10_000);
            else if (slot == 31) handleWithdraw(player, team, 100_000);
            else if (slot == 32) handleWithdraw(player, team, 1_000_000);
            else if (slot == 33) {
                openAnvil(player, "Withdraw Amount", "10k", text -> handleWithdraw(player, team, MoneyFormatter.parseAmount(text)));
            }
            return;
        }

        // --- MEMBERS MENU ---
        if (title.equals(membersTitle)) {
            playSound(player, "click");
            if (slot == 48) { openMainMenu(player, team); return; }
            if (slot == 40) {
                openAnvil(player, "Invite Player", "PlayerName", target -> player.performCommand("team invite " + target));
                return;
            }
            if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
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
            playSound(player, "click");
            String action = confirmAction.remove(player.getUniqueId());
            if (slot == 11 && action != null) {
                player.closeInventory();
                if (action.equals("LEAVE")) player.performCommand("team leave");
                else if (action.equals("DISBAND")) player.performCommand("team disband");
            } else if (slot == 15) {
                openMainMenu(player, team);
            }
        }
    }
}
