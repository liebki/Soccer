package de.liebki.soccer;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class Messages
{
    public static YamlConfiguration cfg;
    
    private static Logger logger() {
        return Soccer.getInstance().getLogger();
    }
    
    public static void load() {
        final File file = new File(Soccer.getInstance().getDataFolder(), "messages.yml");
        try {
            if (!file.exists()) {
                Soccer.getInstance().saveResource("messages.yml", false);
            }

            Messages.cfg = YamlConfiguration.loadConfiguration(file);
            if (Messages.cfg == null) {
                Messages.cfg = new YamlConfiguration();
            }
            
            addDefaultIfMissing("prefix", "&6[Soccer] &r");
            addDefaultIfMissing("no-permission", "&cYou do not have permission to use this command!");
            addDefaultIfMissing("only-players", "&cThis command can only be used by players!");
            addDefaultIfMissing("must-hold-ball", "&cYou must hold a soccer ball in your hand!");
            addDefaultIfMissing("player-not-found", "&cPlayer not found!");
            addDefaultIfMissing("config-reloaded", "&aConfiguration reloaded!");
            addDefaultIfMissing("give-success", "&aGave a soccer ball to %player%.");
            addDefaultIfMissing("give-received", "&aYou received a soccer ball from %sender%.");
            addDefaultIfMissing("skin-reset", "&aSkin reset to default.");
            addDefaultIfMissing("skin-url", "&aSkin set to custom URL.");
            addDefaultIfMissing("skin-player", "&aSkin set to %player%'s skin.");
            addDefaultIfMissing("skin-no-skin", "&cPlayer has no skin!");
            addDefaultIfMissing("skin-failed", "&cFailed to apply skin!");
            addDefaultIfMissing("invalid-url", "&cInvalid URL! Please use a valid texture URL from textures.minecraft.net.");
            addDefaultIfMissing("credits", "&eSoccer &7is built upon the MIT plugin &bhttps://modrinth.com/plugin/physicalball &7by &eRazerAtheriez&7. Based on the original work by &eEvgenii Egorin (2023)&7, licensed under the MIT License.");
            addDefaultIfMissing("games-list", "&eGames: &f%games%");
            addDefaultIfMissing("game-usage", "&cUsage: /soccer game join <game> <1|2> &7| &c/soccer game leave");
            addDefaultIfMissing("game-joined-team", "&aJoined game &e%game%&a on team &e%team%&a.");
            addDefaultIfMissing("game-left", "&aLeft game &e%game%&a.");
            addDefaultIfMissing("player-joined-game", "&e%player% &7joined game &e%game%&7.");
            addDefaultIfMissing("player-left-game", "&e%player% &7left game &e%game%&7.");
            addDefaultIfMissing("already-in-game", "&cYou are already in a game! Use /soccer game leave first.");
            addDefaultIfMissing("not-in-game", "&cYou are not in any game.");
            addDefaultIfMissing("game-not-found", "&cGame &e%game% &cnot found.");
            addDefaultIfMissing("team-invalid", "&cTeam must be 1 or 2.");
            addDefaultIfMissing("stats-usage", "&cUsage: /soccer stats <game>");
            addDefaultIfMissing("activate-usage", "&cUsage: /soccer activate <game>");
            addDefaultIfMissing("activate-needs-goals", "&cGame &e%game% &cmust have goal 1 and goal 2 first.");
            addDefaultIfMissing("activate-success", "&aSoccer ball activated for game &e%game%&a.");
            addDefaultIfMissing("goal-usage", "&cUsage: /soccer goal <create|remove> <1|2> <game>");
            addDefaultIfMissing("goal-invalid-index", "&cGoal index must be 1 or 2.");
            addDefaultIfMissing("goal-tool-given", "&aGoal tool given. Left-click=pos1, right-click=pos2 for goal &e%goal% &ain game &e%game%&a.");
            addDefaultIfMissing("goal-pos1-set", "&aGoal position 1 set.");
            addDefaultIfMissing("goal-pos2-set", "&aGoal position 2 set.");
            addDefaultIfMissing("goal-created", "&aGoal &e%goal% &acreated for game &e%game%&a.");
            addDefaultIfMissing("goal-removed", "&aGoal &e%goal% &aremoved from game &e%game%&a.");
            addDefaultIfMissing("goal-scorer", "&aGOAL! You scored in game &e%game%&a!");
            addDefaultIfMissing("goal-broadcast", "&6GOAL! &e%player% &7scored in game &e%game% &7through goal &e%goal%&7.");
            addDefaultIfMissing("menu.title", "&7>> Skin Menu <<");
            addDefaultIfMissing("menu.page_format", "Page %page%");
            addDefaultIfMissing("menu.already_selected", "&7Skin already selected");
            addDefaultIfMissing("menu.no_permission", "&c☒ No Access");
            addDefaultIfMissing("menu.no_permission_msg", "&7You don't have access to this skin!");
            addDefaultIfMissing("menu.can_select", "&7Click to select this skin");
            addDefaultIfMissing("menu.select_success", "&aYou selected skin: &e%skin%");
            addDefaultIfMissing("usage", List.of(
                    "&e/soccer reload &7- Reloads the plugin configuration.",
                    "&e/soccer give [player] &7- Gives a soccer ball to yourself or another player.",
                    "&e/soccer games &7- Lists all games.",
                    "&e/soccer game join <game> <1|2> &7- Join a game on a team.",
                    "&e/soccer game leave &7- Leave your current game.",
                    "&e/soccer stats <game> &7- Show live team stats for a game.",
                    "&e/soccer activate <game> &7- Activates held ball for a game.",
                    "&e/soccer goal create <1|2> <game> &7- Create goal area with iron axe.",
                    "&e/soccer goal remove <1|2> <game> &7- Remove a goal area.",
                    "&e/soccer skin &7- Resets the soccer ball skin to default.",
                    "&e/soccer skin menu &7- Opens the skin selection menu.",
                    "&e/soccer skin <url> [name] &7- Sets a custom skin by URL.",
                    "&e/soccer skin <player> &7- Sets the soccer ball skin to a player's skin.",
                    "&e/soccer credits &7- Show plugin credits."
            ));
            addDefaultIfMissing("progress-bar.segments", 8);
            addDefaultIfMissing("progress-bar.filled", "\u25a0");
            addDefaultIfMissing("progress-bar.empty", "\u25a1");
            addDefaultIfMissing("progress-bar.colors.low", "&a");
            addDefaultIfMissing("progress-bar.colors.mid", "&6");
            addDefaultIfMissing("progress-bar.colors.high", "&c");
            addDefaultIfMissing("progress-bar.format", "%color%%bar%");
        }

        catch (final Exception e) {
            Messages.cfg = new YamlConfiguration();
            logger().warning("Failed to load messages.yml: " + e.getMessage());
        }
    }
    
    private static void addDefaultIfMissing(final String path, final Object def) {
        if (!Messages.cfg.contains(path)) {
            Messages.cfg.set(path, def);
        }
    }
    
    public static String get(final String path) {
        if (Messages.cfg == null) {
            logger().warning("Messages config is null when requesting: " + path);
            return String.valueOf(ChatColor.RED) + "Message not configured.";
        }

        if (!Messages.cfg.contains(path)) {
            logger().warning("Missing message path: " + path);
            return String.valueOf(ChatColor.RED) + "Message not found.";
        }
        
        final String msg = Messages.cfg.getString(path, "&cMissing message: " + path);
        return ChatColor.translateAlternateColorCodes('&', msg);
    }
    
    public static String get(final String path, final Map<String, String> placeholders) {
        final String raw = getRaw(path);
        if (raw == null) {
            return String.valueOf(ChatColor.RED) + "Message not found.";
        }

        final List<String> keys = new ArrayList<String>(placeholders.keySet());
        keys.sort((a, b) -> Integer.compare(b.length(), a.length()));
        
        String msg = raw;
        for (final String key : keys) {
            msg = msg.replace(key, placeholders.get(key));
        }
        
        return ChatColor.translateAlternateColorCodes('&', msg);
    }
    
    private static String getRaw(final String path) {
        if (Messages.cfg == null) {
            return null;
        }

        return Messages.cfg.getString(path, (String)null);
    }
    
    public static void send(final Player player, final String path, final Map<String, String> placeholders) {
        player.sendMessage(get(path, placeholders));
    }
    
    public static List<String> getList(final String path) {
        if (Messages.cfg == null) {
            logger().warning("Messages config is null when requesting list: " + path);
            return List.of(String.valueOf(ChatColor.RED) + "Message list not configured.");
        }
        
        if (!Messages.cfg.contains(path)) {
            logger().warning("Missing message list path: " + path);
            return List.of(String.valueOf(ChatColor.RED) + "Message list not found.");
        }
        
        final List<String> list = Messages.cfg.getStringList(path);
        return list.stream().map((String line) -> ChatColor.translateAlternateColorCodes('&', line)).collect(Collectors.toList());
    }
}
