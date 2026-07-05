package de.liebki.soccer;

import de.liebki.soccer.game.GameManager;
import de.liebki.soccer.skin.SkinChanger;
import de.liebki.soccer.skin.SkullSkin;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.regex.Pattern;

public class CommandListener implements CommandExecutor, TabCompleter
{
    private static final String PERMISSION_PREFIX = "soccer";
    private static final Pattern URL_PATTERN;
    
    public boolean onCommand(final CommandSender sender, final Command command, final String label, final String[] args) {
        if (!command.getName().equalsIgnoreCase("soccer")) {
            return false;
        }

        if (!this.hasPermission(sender, "use")) {
            sender.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
            return true;
        }

        if (args.length == 0) {
            for (String line : Messages.getList("usage")) {
                sender.sendMessage(Messages.get("prefix") + line);
            }
            return true;
        }

        final String lowerCase = args[0].toLowerCase();
        final GameManager gameManager = Soccer.getGameManager();

        switch (lowerCase) {
            case "reload": {
                if (!this.hasPermission(sender, "reload")) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
                    return true;
                }

                Soccer.getBallsContainer().dropAllBalls();
                Soccer.loadConfig();

                Messages.load();
                this.sendMsgToOps(Messages.get("prefix") + Messages.get("config-reloaded"));

                break;
            }
            case "give": {
                if (!this.hasPermission(sender, "give")) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
                    return true;
                }

                final Player target;
                final String senderName = (sender instanceof Player) ? ((Player)sender).getName() : "Console";

                if (args.length >= 2) {
                    target = Bukkit.getPlayerExact(args[1]);
                } else {
                    if (!(sender instanceof Player)) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("only-players"));
                        return true;
                    }
                    target = (Player)sender;
                }

                if (target == null) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("player-not-found"));
                    return true;
                }

                final ItemStack ball = Soccer.getSkullsContainer().getSkull(Config.DEFAULT_SKULLSKIN).getItem();
                final Map<Integer, ItemStack> leftovers = target.getInventory().addItem(ball);

                for (final ItemStack leftover : leftovers.values()) {
                    target.getWorld().dropItemNaturally(target.getLocation(), leftover);
                }

                sender.sendMessage(Messages.get("prefix") + Messages.get("give-success", Map.of("%player%", target.getName())));
                if (target != sender) {
                    target.sendMessage(Messages.get("prefix") + Messages.get("give-received", Map.of("%sender%", senderName)));
                }

                return true;
            }
            case "skin": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("only-players"));
                    return true;
                }

                final Player player = (Player)sender;
                if (!this.hasPermission(player, "skin")) {
                    player.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
                    return true;
                }

                final ItemStack inHand = player.getInventory().getItemInMainHand();
                final SkullSkin current = SkullSkin.getSkin(inHand);

                if (current == null) {
                    player.sendMessage(Messages.get("prefix") + Messages.get("must-hold-ball"));
                    return true;
                }

                if (args.length >= 2 && args[1].equalsIgnoreCase("menu")) {
                    if (!this.hasPermission(player, "skin.menu")) {
                        player.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
                        return true;
                    }

                    SkinChanger.openMenu(player, current);
                    return true;
                } else {
                    if (args.length == 1) {
                        final ItemStack def = Soccer.getSkullsContainer().getSkull(Config.DEFAULT_SKULLSKIN).getItem();
                        player.getInventory().setItemInMainHand(def);

                        player.sendMessage(Messages.get("prefix") + Messages.get("skin-reset"));
                        return true;
                    }

                    final String arg = args[1];
                    if (!arg.startsWith("http://") && !arg.startsWith("https://")) {
                        return true;
                    }

                    if (!this.hasPermission(player, "skin.url")) {
                        player.sendMessage(Messages.get("prefix") + Messages.get("no-permission"));
                        return true;
                    }

                    if (!CommandListener.URL_PATTERN.matcher(arg).matches()) {
                        Messages.send(player, "invalid-url", new HashMap<String, String>());
                        return true;
                    }

                    final String url = arg;
                    final String displayName = (args.length >= 3) ? args[2] : "CustomSkin";

                    final String id = "customUrl_" + String.valueOf(UUID.randomUUID());
                    final SkullSkin skin = new SkullSkin(id, url, displayName, "", "");

                    player.getInventory().setItemInMainHand(skin.getItem());
                    Messages.send(player, "skin-url", new HashMap<String, String>());

                    return true;
                }
            }
            case "games": {
                final List<String> names = gameManager.getGameNames();
                final String joined = names.isEmpty() ? "-" : String.join(", ", names);

                sender.sendMessage(Messages.get("prefix") + Messages.get("games-list", Map.of("%games%", joined)));
                return true;
            }
            case "stats": {
                if (args.length < 2) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("stats-usage"));
                    return true;
                }

                final String game = args[1];
                if (gameManager.getGame(game) == null) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("game-not-found", Map.of("%game%", game.toLowerCase())));
                    return true;
                }

                final List<String> stats = new ArrayList<String>(gameManager.getStats(game));
                if (!stats.isEmpty()) {
                    stats.set(0, "game: " + game);
                }

                for (final String line : stats) {
                    sender.sendMessage(Messages.get("prefix") + line);
                }

                return true;
            }
            case "game": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("only-players"));
                    return true;
                }

                if (args.length < 2) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("game-usage"));
                    return true;
                }

                final Player player2 = (Player)sender;
                final String action = args[1].toLowerCase();

                if (action.equals("join")) {
                    if (args.length < 4) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("game-usage"));
                        return true;
                    }

                    final String game = args[2];
                    final int team;

                    try {
                        team = Integer.parseInt(args[3]);
                    }
                    catch (final NumberFormatException ex) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("team-invalid"));
                        return true;
                    }

                    if (team != 1 && team != 2) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("team-invalid"));
                        return true;
                    }

                    final boolean joined = gameManager.joinGame(player2, game, team);
                    if (!joined) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("already-in-game"));
                        return true;
                    }

                    sender.sendMessage(Messages.get("prefix") + Messages.get("game-joined-team", Map.of(
                            "%game%", game.toLowerCase(),
                            "%team%", String.valueOf(team))));
                    // broadcast to remaining players in the game
                    for (final UUID member : gameManager.getPlayersInGame(game)) {
                        final Player online = Bukkit.getPlayer(member);
                        if (online != null && !online.equals(player2)) {
                            online.sendMessage(Messages.get("prefix") + Messages.get("player-joined-game", Map.of(
                                    "%player%", player2.getName(),
                                    "%game%", game.toLowerCase())));
                        }
                    }
                    return true;
                }

                if (action.equals("leave")) {
                    final String leftGame = gameManager.leaveGame(player2);
                    if (leftGame == null) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("not-in-game"));
                        return true;
                    }

                    sender.sendMessage(Messages.get("prefix") + Messages.get("game-left", Map.of("%game%", leftGame)));
                    // broadcast to remaining players in the game
                    for (final UUID member : gameManager.getPlayersInGame(leftGame)) {
                        final Player online = Bukkit.getPlayer(member);
                        if (online != null) {
                            online.sendMessage(Messages.get("prefix") + Messages.get("player-left-game", Map.of(
                                    "%player%", player2.getName(),
                                    "%game%", leftGame)));
                        }
                    }
                    return true;
                }

                sender.sendMessage(Messages.get("prefix") + Messages.get("game-usage"));
                return true;
            }
            case "activate": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("only-players"));
                    return true;
                }

                if (args.length < 2) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("activate-usage"));
                    return true;
                }

                final Player player2 = (Player)sender;
                final String game = args[1];
                
                if (!gameManager.hasBothGoals(game)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("activate-needs-goals", Map.of("%game%", game.toLowerCase())));
                    return true;
                }

                if (!gameManager.activateHeldBall(player2, game)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("must-hold-ball"));
                    return true;
                }

                sender.sendMessage(Messages.get("prefix") + Messages.get("activate-success", Map.of("%game%", game.toLowerCase())));
                return true;
            }
            case "goal": {
                if (!(sender instanceof Player)) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("only-players"));
                    return true;
                }

                if (args.length < 4) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("goal-usage"));
                    return true;
                }

                final Player player2 = (Player)sender;
                final String action = args[1].toLowerCase();

                final int goalIndex;
                try {
                    goalIndex = Integer.parseInt(args[2]);
                }
                catch (final NumberFormatException ex) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("goal-invalid-index"));
                    return true;
                }

                if (goalIndex != 1 && goalIndex != 2) {
                    sender.sendMessage(Messages.get("prefix") + Messages.get("goal-invalid-index"));
                    return true;
                }

                final String game = args[3];
                if (action.equals("create")) {
                    gameManager.startGoalSelection(player2, game, goalIndex);
                    player2.getInventory().addItem(new ItemStack(Material.IRON_AXE));

                    sender.sendMessage(Messages.get("prefix") + Messages.get("goal-tool-given", Map.of("%goal%", String.valueOf(goalIndex), "%game%", game.toLowerCase())));
                    return true;
                }

                if (action.equals("remove")) {
                    if (!gameManager.removeGoal(game, goalIndex)) {
                        sender.sendMessage(Messages.get("prefix") + Messages.get("game-not-found", Map.of("%game%", game.toLowerCase())));
                        return true;
                    }

                    sender.sendMessage(Messages.get("prefix") + Messages.get("goal-removed", Map.of("%goal%", String.valueOf(goalIndex), "%game%", game.toLowerCase())));
                    return true;
                }

                sender.sendMessage(Messages.get("prefix") + Messages.get("goal-usage"));
                return true;
            }
        }
        return true;
    }
    
    private void sendMsgToOps(final String msg) {
        for (final Player player : Bukkit.getOnlinePlayers()) {
            if (player.isOp()) {
                player.sendMessage(msg);
            }
        }
    }
    
    public List<String> onTabComplete(final CommandSender sender, final Command cmd, final String alias, final String[] args) {
        final List<String> list = new ArrayList<String>();
        if (!this.hasPermission(sender, "use")) {
            return list;
        }

        if (args.length == 1) {
            if (this.hasPermission(sender, "reload")) {
                list.add("reload");
            }
            if (this.hasPermission(sender, "give")) {
                list.add("give");
            }
            if (this.hasPermission(sender, "skin")) {
                list.add("skin");
            }

            list.add("games");
            list.add("game");
            list.add("goal");
            list.add("stats");
            list.add("activate");
        }
        else if (args.length == 2 && args[0].equalsIgnoreCase("give") && this.hasPermission(sender, "give")) {
            for (final Player player : Bukkit.getOnlinePlayers()) {
                list.add(player.getName());
            }
        }
        else if (args.length == 2 && args[0].equalsIgnoreCase("skin") && this.hasPermission(sender, "skin")) {
            if (this.hasPermission(sender, "skin.menu")) {
                list.add("menu");
            }
            
            if (this.hasPermission(sender, "skin.url")) {
                list.add("<url>");
            }
        }
        else if (args.length == 2 && args[0].equalsIgnoreCase("game")) {
            list.add("join");
            list.add("leave");
        }
        else if (args.length == 2 && args[0].equalsIgnoreCase("goal")) {
            list.add("create");
            list.add("remove");
        }
        else if (args.length == 3 && args[0].equalsIgnoreCase("goal")) {
            list.add("1");
            list.add("2");
        }
        else if (args.length == 4 && args[0].equalsIgnoreCase("game") && args[1].equalsIgnoreCase("join")) {
            list.add("1");
            list.add("2");
        }
        else if ((args.length == 2 && args[0].equalsIgnoreCase("activate"))
                || (args.length == 2 && args[0].equalsIgnoreCase("stats"))
                || (args.length == 3 && args[0].equalsIgnoreCase("game"))
                || (args.length == 4 && args[0].equalsIgnoreCase("goal"))) {
            list.addAll(Soccer.getGameManager().getGameNames());
        }
        return list;
    }
    
    static {
        URL_PATTERN = Pattern.compile("^https?://textures\\.minecraft\\.net/texture/[a-zA-Z0-9]+$");
    }

    private boolean hasPermission(final CommandSender sender, final String node) {
        return !(sender instanceof Player) || sender.isOp() || sender.hasPermission(PERMISSION_PREFIX + ".use");
    }
}
