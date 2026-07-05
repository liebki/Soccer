package de.liebki.soccer.game;

import de.liebki.soccer.Config;
import de.liebki.soccer.Messages;
import de.liebki.soccer.Soccer;
import de.liebki.soccer.ball.Ball;
import de.liebki.soccer.skin.SkullSkin;
import de.liebki.soccer.tools.EffectUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameManager {
    private final Map<String, GameSession> games;
    private final Map<Long, String> ballAssignments;
    private final Map<UUID, GoalSelectionSession> selections;
    private final Map<UUID, ItemStack> storedHelmets;
    private final String team1HatUrl;
    private final String team2HatUrl;

    public GameManager() {
        this.games = new ConcurrentHashMap<String, GameSession>();
        this.ballAssignments = new ConcurrentHashMap<Long, String>();
        this.selections = new ConcurrentHashMap<UUID, GoalSelectionSession>();
        this.storedHelmets = new ConcurrentHashMap<UUID, ItemStack>();
        this.team1HatUrl = "http://textures.minecraft.net/texture/d2d4a69937e0beadc38426c0994b50d950406fd8da9f31c582d46f3b9bfc4c5b";
        this.team2HatUrl = "http://textures.minecraft.net/texture/30a6c7a0d658bb90e27b5934f62a5e15cc9c11c87ae1464a4e79ea66523ba361";
    }

    public List<String> getGameNames() {
        final List<String> names = new ArrayList<String>(this.games.keySet());
        names.sort(Comparator.naturalOrder());
        return names;
    }

    public synchronized void loadData() {
        this.games.clear();
        this.ballAssignments.clear();

        this.selections.clear();
        this.storedHelmets.clear();

        final File file = this.getDataFile();
        if (!file.exists()) {
            this.saveData();
            return;
        }

        final YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        final ConfigurationSection gamesSection = cfg.getConfigurationSection("games");

        if (gamesSection != null) {
            for (final String gameName : gamesSection.getKeys(false)) {
                final String key = normalize(gameName);
                final GameSession game = new GameSession(key);

                final ConfigurationSection gameSection = gamesSection.getConfigurationSection(gameName);
                if (gameSection != null) {
                    this.loadGoal(game, gameSection, 1);
                    this.loadGoal(game, gameSection, 2);
                }

                this.games.put(key, game);
            }
        }
    }

    public synchronized void saveData() {
        final File file = this.getDataFile();
        final YamlConfiguration cfg = new YamlConfiguration();

        for (final String gameName : this.getGameNames()) {
            final GameSession game = this.games.get(gameName);
            if (game == null) {
                continue;
            }

            final String base = "games." + gameName;
            final ConfigurationSection gameSection = cfg.createSection(base);

            this.writeGoal(gameSection, "goal1", game.getGoal(1));
            this.writeGoal(gameSection, "goal2", game.getGoal(2));
        }
        try {
            cfg.save(file);
        }
        catch (final IOException e) {
            Soccer.getInstance().getLogger().warning("Failed to save games.yml: " + e.getMessage());
        }
    }

    public void joinGame(final Player player, final String gameName) {
        this.joinGame(player, gameName, 1);
    }

    public boolean joinGame(final Player player, final String gameName, final int team) {
        if (this.getAnyGameForPlayer(player.getUniqueId()) != null) {
            return false;
        }

        final String key = normalize(gameName);
        final GameSession game = this.getOrCreateGame(key);

        if (game == null) {
            return false;
        }

        this.storeHelmetIfNeeded(player);
        game.joinTeam(player.getUniqueId(), team);

        this.equipTeamHat(player, team);
        this.saveData();

        return true;
    }

    public String leaveGame(final Player player) {
        final GameSession game = this.getAnyGameForPlayer(player.getUniqueId());
        if (game == null) {
            return null;
        }

        if (game.getPlayerTeam(player.getUniqueId()) != null) {
            game.leave(player.getUniqueId());
        }

        this.restoreStoredHelmet(player);
        return game.getName();
    }

    public boolean hasBothGoals(final String gameName) {
        final GameSession game = this.games.get(normalize(gameName));
        return game != null && game.hasBothGoals();
    }

    public boolean removeGoal(final String gameName, final int goalIndex) {
        final GameSession game = this.games.get(normalize(gameName));
        if (game == null) {
            return false;
        }

        game.removeGoal(goalIndex);
        this.saveData();

        return true;
    }

    public void startGoalSelection(final Player player, final String gameName, final int goalIndex) {
        final String key = normalize(gameName);
        if (this.getOrCreateGame(key) != null) {
            this.saveData();
        }

        this.selections.put(player.getUniqueId(), new GoalSelectionSession(key, goalIndex));
    }

    public boolean hasGoalSelection(final Player player) {
        return this.selections.containsKey(player.getUniqueId());
    }

    public GoalSelectionSession getSelection(final Player player) {
        return this.selections.get(player.getUniqueId());
    }

    public void cancelSelection(final Player player) {
        this.selections.remove(player.getUniqueId());
    }

    public boolean handleSelectionClick(final Player player, final Location location, final boolean leftClick) {
        final GoalSelectionSession session = this.selections.get(player.getUniqueId());
        if (session == null) {
            return false;
        }
        if (leftClick) {
            session.setFirst(location);
            player.sendMessage(Messages.get("prefix") + Messages.get("goal-pos1-set"));
        } else {
            session.setSecond(location);
            player.sendMessage(Messages.get("prefix") + Messages.get("goal-pos2-set"));
        }
        if (session.isComplete()) {
            final GameSession game = this.getOrCreateGame(session.getGameName());
            if (game == null) {
                return true;
            }

            game.setGoal(session.getGoalIndex(), new Cuboid(session.getFirst(), session.getSecond()));
            player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));

            this.selections.remove(player.getUniqueId());
            this.saveData();

            player.sendMessage(Messages.get("prefix") + Messages.get("goal-created", Map.of(
                    "%goal%", String.valueOf(session.getGoalIndex()),
                    "%game%", game.getName())));
        }

        return true;
    }

    public boolean activateHeldBall(final Player player, final String gameName) {
        final String key = normalize(gameName);
        final GameSession game = this.games.get(key);

        if (game == null || !game.hasBothGoals()) {
            return false;
        }

        final ItemStack item = player.getInventory().getItemInMainHand();
        if (SkullSkin.getSkin(item) == null) {
            return false;
        }

        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        final PersistentDataContainer container = meta.getPersistentDataContainer();
        final Long token = container.get(Soccer.getBallRandomKey(), PersistentDataType.LONG);

        if (token == null) {
            return false;
        }

        this.ballAssignments.put(token, key);
        return true;
    }

    public void handleBallUpdate(final Ball ball) {
        final Long token = ball.getBallToken();
        if (token == null) {
            return;
        }

        final String gameName = this.ballAssignments.get(token);
        if (gameName == null) {
            return;
        }

        final GameSession game = this.games.get(gameName);
        if (game == null || !game.hasBothGoals()) {
            return;
        }

        final Location loc = ball.getLocation();
        int enteredGoal = 0;

        if (game.getGoal(1).contains(loc)) {
            enteredGoal = 1;
        } else if (game.getGoal(2).contains(loc)) {
            enteredGoal = 2;
        }

        if (enteredGoal == 0) {
            ball.setLastGoalIndex(0);
            ball.setLastGoalGame(null);

            return;
        }

        if (enteredGoal == ball.getLastGoalIndex() && gameName.equals(ball.getLastGoalGame())) {
            return;
        }

        ball.setLastGoalIndex(enteredGoal);
        ball.setLastGoalGame(gameName);

        game.addPoint((enteredGoal == 1) ? 2 : 1);
        this.sendGoalMessages(game, ball, enteredGoal);

        EffectUtils.spawnParticle(loc.getWorld(), loc, Config.GOAL_PARTICLE, Config.EFFECTS_FALLBACK_PARTICLE,
                25, 0.35, 0.35, 0.35, 0.01,
                (enteredGoal == 1)
                        ? org.bukkit.Color.fromRGB(Config.GOAL_COLOR_1_R, Config.GOAL_COLOR_1_G, Config.GOAL_COLOR_1_B)
                        : org.bukkit.Color.fromRGB(Config.GOAL_COLOR_2_R, Config.GOAL_COLOR_2_G, Config.GOAL_COLOR_2_B));
    }

    public List<String> getStats(final String gameName) {
        final GameSession game = this.games.get(normalize(gameName));
        if (game == null) {
            return List.of();
        }

        final List<String> lines = new ArrayList<String>();
        lines.add("game: " + game.getName());

        lines.add("team 1 - points: " + game.getPoints(1));
        this.appendTeamMembers(lines, game.getTeamPlayers(1));

        lines.add("team 2 - points: " + game.getPoints(2));
        this.appendTeamMembers(lines, game.getTeamPlayers(2));

        return lines;
    }

    public void renderGoalMarkers(final long tick) {
        if (this.games.isEmpty()) {
            return;
        }

        final double pulse = 0.03 + (Math.sin(tick / 8.0) + 1.0) * 0.03;
        for (final GameSession game : this.games.values()) {
            this.renderFieldMarker(game, tick, pulse);
        }
    }

    private void sendGoalMessages(final GameSession game, final Ball ball, final int goal) {
        String scorer = "Unknown";
        final UUID toucher = ball.getLastToucher();

        final Map<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("%game%", game.getName());

        placeholders.put("%goal%", String.valueOf(goal));
        if (toucher != null) {
            final Player lastPlayer = Bukkit.getPlayer(toucher);
            if (lastPlayer != null) {
                scorer = lastPlayer.getName();
            }
            if (lastPlayer != null && this.isPlayerInGame(game.getName(), toucher)) {
                lastPlayer.sendMessage(Messages.get("prefix") + Messages.get("goal-scorer", Map.of("%game%", game.getName())));
            }
        }

        placeholders.put("%player%", scorer);
        final org.bukkit.Sound goalSound = EffectUtils.resolveSound(Config.GOAL_SOUND, Config.BOUNCE_SOUND);
        for (final UUID member : this.getPlayersInGame(game.getName())) {
            final Player online = Bukkit.getPlayer(member);
            if (online != null) {
                online.sendMessage(Messages.get("prefix") + Messages.get("goal-broadcast", placeholders));
                if (goalSound != null) {
                    online.playSound(online.getLocation(), goalSound, 1.0f, 1.0f);
                }
            }
        }
    }

    public boolean isPlayerInGame(final String gameName, final UUID playerId) {
        final GameSession game = this.games.get(normalize(gameName));
        return game != null && game.getPlayerTeam(playerId) != null;
    }

    public Set<UUID> getPlayersInGame(final String gameName) {
        final GameSession game = this.games.get(normalize(gameName));
        if (game == null) {
            return Set.of();
        }

        final Set<UUID> players = new HashSet<UUID>();
        players.addAll(game.getTeamPlayers(1));

        players.addAll(game.getTeamPlayers(2));
        return players;
    }

    private static String normalize(final String gameName) {
        return gameName.toLowerCase();
    }

    public GameSession getOrCreateGame(final String gameName) {
        final String key = normalize(gameName);
        return this.games.computeIfAbsent(key, GameSession::new);
    }

    public GameSession getGame(final String gameName) {
        return this.games.get(normalize(gameName));
    }

    private void loadGoal(final GameSession game, final ConfigurationSection gameSection, final int goalIndex) {
        final ConfigurationSection goalSection = gameSection.getConfigurationSection("goal" + goalIndex);
        if (goalSection == null) {
            return;
        }

        final String world = goalSection.getString("world");
        if (world == null) {
            return;
        }

        if (!goalSection.contains("minX") || !goalSection.contains("minY") || !goalSection.contains("minZ")
                || !goalSection.contains("maxX") || !goalSection.contains("maxY") || !goalSection.contains("maxZ")) {
            return;
        }

        game.setGoal(goalIndex, new Cuboid(
                world,
                goalSection.getInt("minX"),
                goalSection.getInt("minY"),
                goalSection.getInt("minZ"),
                goalSection.getInt("maxX"),
                goalSection.getInt("maxY"),
                goalSection.getInt("maxZ")));
    }

    private void writeGoal(final ConfigurationSection gameSection, final String path, final Cuboid goal) {
        if (goal == null) {
            return;
        }

        final ConfigurationSection goalSection = gameSection.createSection(path);
        goalSection.set("world", goal.getWorldName());
        goalSection.set("minX", goal.getMinX());
        goalSection.set("minY", goal.getMinY());
        goalSection.set("minZ", goal.getMinZ());
        goalSection.set("maxX", goal.getMaxX());
        goalSection.set("maxY", goal.getMaxY());
        goalSection.set("maxZ", goal.getMaxZ());
    }

    private File getDataFile() {
        return new File(Soccer.getInstance().getDataFolder(), "games.yml");
    }

    private void returnHelmetToInventory(final Player player) {
        final ItemStack helmet = player.getInventory().getHelmet();
        if (helmet == null || helmet.getType() == Material.AIR) {
            return;
        }

        final Map<Integer, ItemStack> leftovers = player.getInventory().addItem(helmet);
        for (final ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }

        player.getInventory().setHelmet(new ItemStack(Material.AIR));
    }

    private void equipTeamHat(final Player player, final int team) {
        if (team != 1 && team != 2) {
            return;
        }
        player.getInventory().setHelmet(this.createTeamHat(team));
    }

    public boolean isTeamHat(final ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        final PersistentDataContainer container = meta.getPersistentDataContainer();
        return container.has(Soccer.getTeamHatKey(), PersistentDataType.INTEGER);
    }

    public boolean isPlayerInAnyGame(final UUID playerId) {
        return this.getAnyGameForPlayer(playerId) != null;
    }

    public Integer getPlayerTeamInAnyGame(final UUID playerId) {
        final GameSession game = this.getAnyGameForPlayer(playerId);
        return (game != null) ? game.getPlayerTeam(playerId) : null;
    }

    public void refreshTeamHat(final Player player) {
        final Integer team = this.getPlayerTeamInAnyGame(player.getUniqueId());
        if (team != null) {
            this.equipTeamHat(player, team);
        }
    }

    private GameSession getAnyGameForPlayer(final UUID playerId) {
        for (final GameSession game : this.games.values()) {
            if (game.getPlayerTeam(playerId) != null) {
                return game;
            }
        }
        return null;
    }

    private void storeHelmetIfNeeded(final Player player) {
        final ItemStack helmet = player.getInventory().getHelmet();
        if (helmet == null || helmet.getType() == Material.AIR || this.isTeamHat(helmet)) {
            return;
        }
        this.storedHelmets.putIfAbsent(player.getUniqueId(), helmet.clone());
    }

    private void restoreStoredHelmet(final Player player) {
        final ItemStack stored = this.storedHelmets.remove(player.getUniqueId());
        if (stored == null) {
            player.getInventory().setHelmet(new ItemStack(Material.AIR));
            return;
        }
        player.getInventory().setHelmet(new ItemStack(Material.AIR));
        final Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stored);
        for (final ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }
    }

    private ItemStack createTeamHat(final int team) {
        final String url = (team == 1) ? this.team1HatUrl : this.team2HatUrl;
        final String name = (team == 1) ? "&aTeam 1" : "&cTeam 2";

        final ItemStack hat = SkullSkin.createDecorativeHead(url, name);
        final ItemMeta meta = hat.getItemMeta();

        if (meta != null) {
            meta.getPersistentDataContainer().set(Soccer.getTeamHatKey(), PersistentDataType.INTEGER, team);
            hat.setItemMeta(meta);
        }
        return hat;
    }

    private void appendTeamMembers(final List<String> lines, final Set<UUID> members) {
        if (members.isEmpty()) {
            lines.add("- none");
            return;
        }

        for (final UUID member : members) {
            final Player player = Bukkit.getPlayer(member);
            lines.add("- " + ((player != null) ? player.getName() : member.toString()));
        }
    }

    private void renderFieldMarker(final GameSession game, final long tick, final double pulse) {
        final Cuboid goal1 = game.getGoal(1);
        final Cuboid goal2 = game.getGoal(2);

        if (goal1 == null || goal2 == null) {
            return;
        }

        if (!goal1.getWorldName().equals(goal2.getWorldName())) {
            return;
        }

        final org.bukkit.World world = Bukkit.getWorld(goal1.getWorldName());
        if (world == null) {
            return;
        }

        final int minX = Math.min(goal1.getMinX(), goal2.getMinX()) - 1;
        final int maxX = Math.max(goal1.getMaxX(), goal2.getMaxX()) + 1;

        final int minZ = Math.min(goal1.getMinZ(), goal2.getMinZ()) - 1;
        final int maxZ = Math.max(goal1.getMaxZ(), goal2.getMaxZ()) + 1;

        final int minY = Math.min(goal1.getMinY(), goal2.getMinY());
        final int maxY = Math.max(goal1.getMaxY(), goal2.getMaxY());

        final int layers = Math.clamp(maxY - minY + 1, 2, 6);
        final int movingLayer = (int)(tick % layers);

        final double y = minY + 0.15 + (movingLayer * 0.22) + pulse;
        this.spawnFieldEdge(world, minX, maxX, minZ, y);

        this.spawnFieldEdge(world, minX, maxX, maxZ, y);
        this.spawnFieldEdge(world, minZ, maxZ, minX, y, true);

        this.spawnFieldEdge(world, minZ, maxZ, maxX, y, true);
    }

    private void spawnFieldEdge(final org.bukkit.World world, final double start, final double end, final double fixed, final double y) {
        this.spawnFieldEdge(world, start, end, fixed, y, false);
    }

    private void spawnFieldEdge(final org.bukkit.World world, final double start, final double end, final double fixed, final double y, final boolean zAxis) {
        for (double value = start; value <= end; value += 3.0) {
            final double x = zAxis ? fixed + 0.5 : value + 0.5;
            final double z = zAxis ? value + 0.5 : fixed + 0.5;
            
            EffectUtils.spawnParticle(world, new Location(world, x, y, z), Config.FIELD_PARTICLE, Config.EFFECTS_FALLBACK_PARTICLE,
                    1, 0.0, 0.0, 0.0, 0.0, org.bukkit.Color.fromRGB(Config.FIELD_COLOR_R, Config.FIELD_COLOR_G, Config.FIELD_COLOR_B));
        }
    }
}
