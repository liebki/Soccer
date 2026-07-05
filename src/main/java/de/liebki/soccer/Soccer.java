package de.liebki.soccer;

import de.liebki.soccer.ball.Ball;
import de.liebki.soccer.ball.BallsContainer;
import de.liebki.soccer.game.GameManager;
import de.liebki.soccer.skin.SkinChanger;
import de.liebki.soccer.skin.SkullsContainer;
import de.liebki.soccer.tools.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Iterator;
import java.util.Map;

public final class Soccer extends JavaPlugin
{
    private static Soccer instance;
    private static NamespacedKey ballKey;
    private static NamespacedKey ballRandomKey;
    private static NamespacedKey ballRecipeKey;
    private static NamespacedKey teamHatKey;
    private static final SkullsContainer skullsContainer;
    private static final TCContainer tcContainer;
    private static final BallsContainer ballsContainer;
    private static final GameManager gameManager;

    public void onEnable() {
        Soccer.instance = this;

        Soccer.ballKey = new NamespacedKey((Plugin)Soccer.instance, "BBNB_Ball");
        Soccer.ballRandomKey = new NamespacedKey((Plugin)Soccer.instance, "BBNB_Ball_random");
        Soccer.ballRecipeKey = new NamespacedKey((Plugin)Soccer.instance, "ball_recipe");
        Soccer.teamHatKey = new NamespacedKey((Plugin)Soccer.instance, "team_hat");

        this.saveConfigFile("config.yml");
        this.saveConfigFile("messages.yml");
        this.saveConfigFile("skins.yml");
        this.saveConfigFile("games.yml");

        loadConfig();
        Messages.load();

        Bukkit.getPluginManager().registerEvents((Listener)new EventListener(), (Plugin)this);
        Bukkit.getPluginManager().registerEvents((Listener)new SkinChanger(), (Plugin)this);

        this.getCommand("soccer").setExecutor((CommandExecutor)new CommandListener());
        this.getCommand("soccer").setTabCompleter((TabCompleter)new CommandListener());

        this.addBallRecipe();
        this.startTicker();
        this.registerMetrics();
    }

    private void registerMetrics() {
        int pluginId = 32400;
        Metrics metrics = new Metrics(this, pluginId);
    }
    
    public void onDisable() {
        Soccer.gameManager.saveData();
        Soccer.ballsContainer.dropAllBalls();
        this.removeBallRecipe();
    }
    
    private void saveConfigFile(final String fileName) {
        final File file = new File(this.getDataFolder(), fileName);
        if (!file.exists()) {
            this.saveResource(fileName, false);
        }
    }
    
    private void addBallRecipe() {
        if (!Config.BALL_RECIPE_ENABLED) {
            return;
        }

        final ItemStack result = getSkullsContainer().getSkull(Config.DEFAULT_SKULLSKIN).getItem();
        final ShapedRecipe recipe = new ShapedRecipe(Soccer.ballRecipeKey, result);
        
        if (!Config.BALL_RECIPE_SHAPE.isEmpty()) {
            recipe.shape((String[])Config.BALL_RECIPE_SHAPE.toArray(new String[0]));
        }
        
        for (final Map.Entry<Character, Material> entry : Config.BALL_RECIPE_INGREDIENTS.entrySet()) {
            recipe.setIngredient((char)entry.getKey(), (Material)entry.getValue());
        }
        
        Bukkit.addRecipe((Recipe)recipe);
    }
    
    private void removeBallRecipe() {
        final Iterator<Recipe> it = Bukkit.recipeIterator();
        while (it.hasNext()) {
            final Recipe r = it.next();
            if (r instanceof final ShapedRecipe shaped) {
                if (!shaped.getKey().equals((Object)Soccer.ballRecipeKey)) {
                    continue;
                }
                it.remove();
            }
        }
    }
    
    public static void loadConfig() {
        Soccer.skullsContainer.parseSkulls();
        Config.init();
        SkinChanger.loadConfig();
        Soccer.gameManager.loadData();
    }
    
    public static Soccer getInstance() {
        return Soccer.instance;
    }
    
    public static NamespacedKey getBallKey() {
        return Soccer.ballKey;
    }
    
    public static NamespacedKey getBallRandomKey() {
        return Soccer.ballRandomKey;
    }

    public static NamespacedKey getTeamHatKey() {
        return Soccer.teamHatKey;
    }
    
    public static TCContainer getTcContainer() {
        return Soccer.tcContainer;
    }
    
    public static BallsContainer getBallsContainer() {
        return Soccer.ballsContainer;
    }
    
    public static SkullsContainer getSkullsContainer() {
        return Soccer.skullsContainer;
    }
    
    public static GameManager getGameManager() {
        return Soccer.gameManager;
    }

    private void startTicker() {
        final long[] tick = new long[] { 0L };
        this.getServer().getScheduler().runTaskTimer((Plugin)this, () -> {
            ++tick[0];
            for (final Ball ball : Soccer.ballsContainer.getAllBalls()) {
                ball.update();
            }
            
            for (final ThrowController controller : Soccer.tcContainer.getAllControllers()) {
                controller.update();
            }

            if (tick[0] % 10L == 0L) {
                Soccer.gameManager.renderGoalMarkers(tick[0]);
            }
        }, 1L, 1L);
    }

    static {
        skullsContainer = new SkullsContainer();
        tcContainer = new TCContainer();
        ballsContainer = new BallsContainer();
        gameManager = new GameManager();
    }
}
