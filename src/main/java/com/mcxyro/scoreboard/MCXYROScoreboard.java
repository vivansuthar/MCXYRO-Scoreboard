
package com.mcxyro.scoreboard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Statistic;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class MCXYROScoreboard extends JavaPlugin implements Listener {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        for (int i = 0; i < 6; i++) {
            entries.add(ChatColor.values()[i].toString());
        }

        Bukkit.getPluginManager().registerEvents(this, this);

        if (getCommand("mcxyro") != null) {
            getCommand("mcxyro").setExecutor(this);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            createBoard(player);
        }

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateBoard(player);
            }
        }, 20L, 20L);

        getLogger().info("MCXYRO Scoreboard enabled!");
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(this,
                () -> createBoard(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Online count updates automatically.
    }

    private void createBoard(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();

        Objective objective = board.registerNewObjective(
                "mcxyro",
                Criteria.DUMMY,
                Component.text("MCXYRO", NamedTextColor.BLUE)
                        .decorate(TextDecoration.BOLD)
        );

        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        for (int i = 0; i < entries.size(); i++) {
            Team team = board.registerNewTeam("line" + i);
            String entry = entries.get(i);
            team.addEntry(entry);
            objective.getScore(entry).setScore(6 - i);
        }

        player.setScoreboard(board);
        updateBoard(player);
    }

    private void updateBoard(Player player) {
        Scoreboard board = player.getScoreboard();

        if (board.getObjective("mcxyro") == null) {
            createBoard(player);
            return;
        }

        List<String> lines = List.of(
                ChatColor.AQUA + "Player: " + ChatColor.WHITE + player.getName(),
                ChatColor.AQUA + "Rank: " + ChatColor.WHITE +
                        placeholder(player, "%luckperms_prefix%", "Player"),
                ChatColor.AQUA + "Money: " + ChatColor.GREEN +
                        placeholder(player, "%vault_eco_balance_formatted%", "N/A"),
                ChatColor.AQUA + "Playtime: " + ChatColor.WHITE +
                        playtime(player),
                ChatColor.AQUA + "Online: " + ChatColor.WHITE +
                        Bukkit.getOnlinePlayers().size(),
                ChatColor.BLUE + "MCXYRO Network"
        );

        for (int i = 0; i < lines.size(); i++) {
            Team team = board.getTeam("line" + i);
            if (team != null) {
                team.setPrefix(lines.get(i));
            }
        }
    }

    private String placeholder(Player player, String input, String fallback) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return fallback;
        }

        try {
            Class<?> papi = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            Method method = papi.getMethod(
                    "setPlaceholders", Player.class, String.class);
            Object result = method.invoke(null, player, input);
            String value = String.valueOf(result);

            if (value.equals(input) || value.isBlank()) {
                return fallback;
            }

            return ChatColor.translateAlternateColorCodes('&', value);
        } catch (Exception exception) {
            return fallback;
        }
    }

    private String playtime(Player player) {
        long ticks = player.getStatistic(Statistic.PLAY_ONE_MINUTE);
        long minutes = ticks / 20 / 60;
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;

        return hours + "h " + remainingMinutes + "m";
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("mcxyro")) {
            return false;
        }

        if (!sender.hasPermission("mcxyro.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission.");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();

            for (Player player : Bukkit.getOnlinePlayers()) {
                createBoard(player);
            }

            sender.sendMessage(ChatColor.BLUE + "MCXYRO scoreboard refreshed!");
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "Usage: /mcxyro reload");
        return true;
    }
}
