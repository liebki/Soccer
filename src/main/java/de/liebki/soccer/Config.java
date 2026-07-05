package de.liebki.soccer;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.MemorySection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.logging.Logger;

public class Config
{
    public static String DEFAULT_SKULLSKIN;
    public static double RADIAN;
    public static int DESPAWN_TIME;
    public static int IPT;
    public static double GRAVITY;
    public static String BALL_NAME;
    public static List<String> BALL_LORE;
    public static List<String> BALL_RECIPE_SHAPE;
    public static Map<Character, Material> BALL_RECIPE_INGREDIENTS;
    public static boolean BALL_RECIPE_ENABLED;
    public static double DEFAULT_BOUNCE_ENERGY_LOSS;
    public static boolean ENABLE_HAND_INTERACTION;
    public static double MAX_SPEED;
    public static double MAX_ROT_SPEED;
    public static double ROT_SPEED_PROPORTION;
    public static double ROT_BREAKING_SPEED;
    public static boolean ENABLE_KICK_BY_WALK;
    public static boolean ENABLE_KICK_BY_SHIFT;
    public static double THROW_CHECKING_SPEED;
    public static double MAX_THROW_POWER;
    public static double MIN_THROW_POWER;
    public static final List<Material> TRANSPARENT_MATERIALS;
    public static final Map<Material, Double> BOUNCE_ENERGY_LOSSES;
    public static String BOUNCE_SOUND;
    public static String GOAL_PARTICLE;
    public static String GOAL_SOUND;
    public static String FIELD_PARTICLE;
    public static String BALL_PUNCH_PARTICLE;
    public static String EFFECTS_FALLBACK_PARTICLE;
    public static boolean EFFECTS_COMPATIBILITY_MODE;
    public static int GOAL_COLOR_1_R;
    public static int GOAL_COLOR_1_G;
    public static int GOAL_COLOR_1_B;
    public static int GOAL_COLOR_2_R;
    public static int GOAL_COLOR_2_G;
    public static int GOAL_COLOR_2_B;
    public static int FIELD_COLOR_R;
    public static int FIELD_COLOR_G;
    public static int FIELD_COLOR_B;
    public static int BALL_PUNCH_COLOR_R;
    public static int BALL_PUNCH_COLOR_G;
    public static int BALL_PUNCH_COLOR_B;

    private static Logger logger() {
        return Soccer.getInstance().getLogger();
    }
    
    private static String getStringOrDefault(final YamlConfiguration cfg, final String path, final String def) {
        return cfg.getString(path, def);
    }
    
    private static int getIntOrDefault(final YamlConfiguration cfg, final String path, final int def) {
        return cfg.getInt(path, def);
    }
    
    private static double getDoubleOrDefault(final YamlConfiguration cfg, final String path, final double def) {
        return cfg.getDouble(path, def);
    }
    
    private static boolean getBoolOrDefault(final YamlConfiguration cfg, final String path, final boolean def) {
        return cfg.getBoolean(path, def);
    }
    
    public static void init() {
        final YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration(new File(Soccer.getInstance().getDataFolder(), "config.yml"));
        Config.BALL_NAME = ChatColor.translateAlternateColorCodes('&', getStringOrDefault(yamlConfiguration, "BALL_ITEM.NAME", "&aSoccer Ball"));
        
        Config.BALL_LORE.clear();
        final List<String> loreList = yamlConfiguration.getStringList("BALL_ITEM.LORE");
        
        for (final String line : loreList) {
            Config.BALL_LORE.add(ChatColor.translateAlternateColorCodes('&', line));
        }
        
        Config.BALL_RECIPE_ENABLED = getBoolOrDefault(yamlConfiguration, "BALL_RECIPE.ENABLED", true);
        Config.BALL_RECIPE_SHAPE = yamlConfiguration.getStringList("BALL_RECIPE.SHAPE");
        
        Config.BALL_RECIPE_INGREDIENTS.clear();
        if (yamlConfiguration.isConfigurationSection("BALL_RECIPE.INGREDIENTS")) {
            for (String key : yamlConfiguration.getConfigurationSection("BALL_RECIPE.INGREDIENTS").getKeys(false)) {
                final Material mat = Material.getMaterial(yamlConfiguration.getString("BALL_RECIPE.INGREDIENTS." + key));
                if (mat != null && key.length() == 1) {
                    Config.BALL_RECIPE_INGREDIENTS.put(key.charAt(0), mat);
                }
            }
        }
        
        Config.IPT = getIntOrDefault(yamlConfiguration, "IPT", Config.IPT);
        Config.ENABLE_KICK_BY_WALK = getBoolOrDefault(yamlConfiguration, "ENABLE_KICK_BY_WALK", Config.ENABLE_KICK_BY_WALK);
        Config.ENABLE_KICK_BY_SHIFT = getBoolOrDefault(yamlConfiguration, "ENABLE_KICK_BY_SHIFT", Config.ENABLE_KICK_BY_SHIFT);
        Config.ENABLE_HAND_INTERACTION = getBoolOrDefault(yamlConfiguration, "ENABLE_HAND_INTERACTION", Config.ENABLE_HAND_INTERACTION);
        Config.MAX_SPEED = getDoubleOrDefault(yamlConfiguration, "MAX_SPEED", Config.MAX_SPEED) / 20.0 / Config.IPT;
        Config.MAX_ROT_SPEED = getDoubleOrDefault(yamlConfiguration, "MAX_ROT_SPEED", Config.MAX_ROT_SPEED) / 20.0 / Config.IPT;
        Config.ROT_SPEED_PROPORTION = getDoubleOrDefault(yamlConfiguration, "ROT_SPEED_PROPORTION", Config.ROT_SPEED_PROPORTION);
        Config.ROT_BREAKING_SPEED = getDoubleOrDefault(yamlConfiguration, "ROT_BREAKING_SPEED", Config.ROT_BREAKING_SPEED) / 20.0 / Config.IPT;
        Config.GRAVITY = getDoubleOrDefault(yamlConfiguration, "GRAVITY", Config.GRAVITY) / 20.0 / Config.IPT;
        Config.MAX_THROW_POWER = getDoubleOrDefault(yamlConfiguration, "MAX_THROW_POWER", Config.MAX_THROW_POWER) / 20.0 / Config.IPT;
        Config.MIN_THROW_POWER = getDoubleOrDefault(yamlConfiguration, "MIN_THROW_POWER", Config.MIN_THROW_POWER) / 20.0 / Config.IPT;
        Config.THROW_CHECKING_SPEED = getDoubleOrDefault(yamlConfiguration, "THROW_CHECKING_SPEED", Config.THROW_CHECKING_SPEED / 3.141592653589793) * 3.141592653589793;
        Config.DEFAULT_BOUNCE_ENERGY_LOSS = getDoubleOrDefault(yamlConfiguration, "DEFAULT_BOUNCE_ENERGY_LOSS", Config.DEFAULT_BOUNCE_ENERGY_LOSS);
        Config.DEFAULT_SKULLSKIN = getStringOrDefault(yamlConfiguration, "DEFAULT_SKULLSKIN", Config.DEFAULT_SKULLSKIN);
        Config.DESPAWN_TIME = getIntOrDefault(yamlConfiguration, "DESPAWN_TIME", Config.DESPAWN_TIME);
        Config.BOUNCE_SOUND = getStringOrDefault(yamlConfiguration, "BOUNCE_SOUND", Config.BOUNCE_SOUND);
        Config.GOAL_PARTICLE = getStringOrDefault(yamlConfiguration, "effects.goal.particle", "DUST");
        Config.GOAL_SOUND = getStringOrDefault(yamlConfiguration, "effects.goal.sound", "ENTITY_FIREWORK_ROCKET_BLAST");
        Config.FIELD_PARTICLE = getStringOrDefault(yamlConfiguration, "effects.field.particle", "CLOUD");
        Config.BALL_PUNCH_PARTICLE = getStringOrDefault(yamlConfiguration, "effects.ball.punch_particle", "SWEEP_ATTACK");
        Config.EFFECTS_FALLBACK_PARTICLE = getStringOrDefault(yamlConfiguration, "effects.fallback_particle", "CLOUD");
        Config.EFFECTS_COMPATIBILITY_MODE = getBoolOrDefault(yamlConfiguration, "effects.compatibility_mode", false);
        Config.GOAL_COLOR_1_R = getIntOrDefault(yamlConfiguration, "effects.goal.color1.r", 255);
        Config.GOAL_COLOR_1_G = getIntOrDefault(yamlConfiguration, "effects.goal.color1.g", 50);
        Config.GOAL_COLOR_1_B = getIntOrDefault(yamlConfiguration, "effects.goal.color1.b", 50);
        Config.GOAL_COLOR_2_R = getIntOrDefault(yamlConfiguration, "effects.goal.color2.r", 0);
        Config.GOAL_COLOR_2_G = getIntOrDefault(yamlConfiguration, "effects.goal.color2.g", 150);
        Config.GOAL_COLOR_2_B = getIntOrDefault(yamlConfiguration, "effects.goal.color2.b", 255);
        Config.FIELD_COLOR_R = getIntOrDefault(yamlConfiguration, "effects.field.color.r", 255);
        Config.FIELD_COLOR_G = getIntOrDefault(yamlConfiguration, "effects.field.color.g", 0);
        Config.FIELD_COLOR_B = getIntOrDefault(yamlConfiguration, "effects.field.color.b", 0);
        Config.BALL_PUNCH_COLOR_R = getIntOrDefault(yamlConfiguration, "effects.ball.color.r", 255);
        Config.BALL_PUNCH_COLOR_G = getIntOrDefault(yamlConfiguration, "effects.ball.color.g", 255);
        Config.BALL_PUNCH_COLOR_B = getIntOrDefault(yamlConfiguration, "effects.ball.color.b", 255);
        Config.TRANSPARENT_MATERIALS.clear();
        
        for (final Object block : yamlConfiguration.getList("TRANSPARENT_BLOCKS")) {
            final Material m = Material.getMaterial((String)block);
            if (m != null) {
                Config.TRANSPARENT_MATERIALS.add(m);
            }
        }

        Config.BOUNCE_ENERGY_LOSSES.clear();
        final Object blockSectionObj = yamlConfiguration.get("BLOCKS_ENERGY_LOSSES");

        if (blockSectionObj instanceof final MemorySection elBlockSection) {
            for (final String block2 : elBlockSection.getKeys(false)) {
                final Material mat2 = Material.getMaterial(block2);
                if (mat2 != null) {
                    Config.BOUNCE_ENERGY_LOSSES.put(mat2, elBlockSection.getDouble(block2));
                }
            }
        }

        if (!Soccer.getSkullsContainer().containsId(Config.DEFAULT_SKULLSKIN)) {
            logger().warning("Configured DEFAULT_SKULLSKIN '" + Config.DEFAULT_SKULLSKIN + "' not found. Falling back to any available skin.");
            final Set<String> ids = Soccer.getSkullsContainer().getALlSkinId();
            
            if (!ids.isEmpty()) {
                Config.DEFAULT_SKULLSKIN = ids.iterator().next();
                logger().info("Switched DEFAULT_SKULLSKIN to '" + Config.DEFAULT_SKULLSKIN);
            }
            else {
                logger().warning("No skins available in skins.yml \u2014 using built-in fallback 'ball'.");
                Config.DEFAULT_SKULLSKIN = "ball";
            }
        }
    }
    
    static {
        Config.DEFAULT_SKULLSKIN = "ball";
        Config.RADIAN = 57.29577951308232;
        Config.DESPAWN_TIME = 10000;
        Config.IPT = 20;
        Config.GRAVITY = -1.0E-4;
        Config.BALL_NAME = "Ball";
        Config.BALL_LORE = new ArrayList<String>();
        Config.BALL_RECIPE_SHAPE = new ArrayList<String>();
        Config.BALL_RECIPE_INGREDIENTS = new HashMap<Character, Material>();
        Config.BALL_RECIPE_ENABLED = true;
        Config.DEFAULT_BOUNCE_ENERGY_LOSS = 2.0;
        Config.ENABLE_HAND_INTERACTION = true;
        Config.MAX_SPEED = 0.1;
        Config.MAX_ROT_SPEED = 0.3;
        Config.ROT_SPEED_PROPORTION = 10.0;
        Config.ROT_BREAKING_SPEED = 1.1;
        Config.ENABLE_KICK_BY_WALK = true;
        Config.ENABLE_KICK_BY_SHIFT = true;
        Config.THROW_CHECKING_SPEED = 0.18849555921538758;
        Config.MAX_THROW_POWER = 0.05;
        Config.MIN_THROW_POWER = 0.005;
        TRANSPARENT_MATERIALS = new ArrayList<Material>();
        BOUNCE_ENERGY_LOSSES = new HashMap<Material, Double>();
        Config.BOUNCE_SOUND = "BLOCK_BAMBOO_BREAK";
        Config.GOAL_PARTICLE = "DUST";
        Config.GOAL_SOUND = "ENTITY_FIREWORK_ROCKET_BLAST";
        Config.FIELD_PARTICLE = "CLOUD";
        Config.BALL_PUNCH_PARTICLE = "SWEEP_ATTACK";
        Config.EFFECTS_FALLBACK_PARTICLE = "CLOUD";
        Config.EFFECTS_COMPATIBILITY_MODE = false;
        Config.GOAL_COLOR_1_R = 255;
        Config.GOAL_COLOR_1_G = 50;
        Config.GOAL_COLOR_1_B = 50;
        Config.GOAL_COLOR_2_R = 0;
        Config.GOAL_COLOR_2_G = 150;
        Config.GOAL_COLOR_2_B = 255;
        Config.FIELD_COLOR_R = 255;
        Config.FIELD_COLOR_G = 0;
        Config.FIELD_COLOR_B = 0;
        Config.BALL_PUNCH_COLOR_R = 255;
        Config.BALL_PUNCH_COLOR_G = 255;
        Config.BALL_PUNCH_COLOR_B = 255;
    }
}
