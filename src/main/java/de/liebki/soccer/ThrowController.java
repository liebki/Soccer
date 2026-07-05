package de.liebki.soccer;

import de.liebki.soccer.ball.Ball;
import de.liebki.soccer.skin.SkullSkin;
import de.liebki.soccer.tools.math.Ray;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;


public class ThrowController
{
    private final SkullSkin skin;
    private final Player player;
    private boolean live;
    private int counter;
    private double power;
    private final double halfRange;
    private final double range;
    
    public ThrowController(final SkullSkin skin, final Player player) {
        this.live = true;
        this.counter = 0;
        this.power = 1.0E-4;
        this.halfRange = (Config.MAX_THROW_POWER - Config.MIN_THROW_POWER) / 2.0;
        this.range = Config.MAX_THROW_POWER - Config.MIN_THROW_POWER;
        this.skin = skin;
        this.player = player;
        Soccer.getTcContainer().addController(this, player);
    }
    
    public static boolean throwBall(final Player player, final double power) {
        return throwBall(player, player.getLocation(), power);
    }
    
    public static boolean throwBall(final Player player, final Location loc, final double power) {
        final ItemStack item = player.getInventory().getItemInMainHand();
        final SkullSkin skin = SkullSkin.getSkin(item);
        
        if (skin == null) {
            return false;
        }
        
        final ItemMeta meta = item.getItemMeta();
        Long ballToken = null;
        
        if (meta != null) {
            final PersistentDataContainer container = meta.getPersistentDataContainer();
            ballToken = container.get(Soccer.getBallRandomKey(), PersistentDataType.LONG);
        }
        
        loc.setY(loc.getY() + 1.0);
        final Ray pray = new Ray(loc, false);
        
        new Ball(loc, pray.getPoint(power), skin, ballToken, player.getUniqueId());
        item.setAmount(item.getAmount() - 1);
        
        return true;
    }
    
    public void update() {
        if (!this.live || !this.player.isSneaking() || SkullSkin.getSkin(this.player.getInventory().getItemInMainHand()) != this.skin) {
            this.live = false;
            Soccer.getTcContainer().removeController(this.player);
            return;
        }

        ++this.counter;
        if (this.counter % 2 == 0) {
            this.power = Math.asin(Math.sin(this.counter * Config.THROW_CHECKING_SPEED - 1.5707963267948966)) * this.halfRange + this.halfRange;
            final double displayPower = this.power + Config.MIN_THROW_POWER;
            this.player.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(this.getBar(displayPower)));
        }
        else {
            this.power = Math.asin(Math.sin(this.counter * Config.THROW_CHECKING_SPEED - 1.5707963267948966)) * this.halfRange + this.halfRange;
        }
        this.power += Config.MIN_THROW_POWER;
    }
    
    public boolean isLife() {
        return this.live;
    }
    
    public void throwBall() {
        throwBall(this.player, this.power);
        Soccer.getTcContainer().removeController(this.player);
    }
    
    public void kill() {
        this.live = false;
    }
    
    private String getBar(final double power) {
        final int segments = Messages.cfg.getInt("progress-bar.segments", 8);
        final String filledSymbol = org.bukkit.ChatColor.translateAlternateColorCodes('&', Messages.cfg.getString("progress-bar.filled", "\u25a0"));
        
        final String emptySymbol = org.bukkit.ChatColor.translateAlternateColorCodes('&', Messages.cfg.getString("progress-bar.empty", "\u25a1"));
        int filled = (int)Math.round((power - Config.MIN_THROW_POWER) / (Config.MAX_THROW_POWER - Config.MIN_THROW_POWER) * segments);
        
        if (filled < 0) {
            filled = 0;
        }
        
        if (filled > segments) {
            filled = segments;
        }
        
        final StringBuilder bar = new StringBuilder();
        for (int i = 0; i < segments; ++i) {
            if (i < filled) {
                bar.append(filledSymbol);
            }
            else {
                bar.append(emptySymbol);
            }
        }
        
        final double rel = (power - Config.MIN_THROW_POWER) / (Config.MAX_THROW_POWER - Config.MIN_THROW_POWER);
        String color;
        if (rel >= 0.9) {
            color = org.bukkit.ChatColor.translateAlternateColorCodes('&', Messages.cfg.getString("progress-bar.colors.high", "&c"));
        }
        else if (rel >= 0.5) {
            color = org.bukkit.ChatColor.translateAlternateColorCodes('&', Messages.cfg.getString("progress-bar.colors.mid", "&6"));
        }
        else {
            color = org.bukkit.ChatColor.translateAlternateColorCodes('&', Messages.cfg.getString("progress-bar.colors.low", "&a"));
        }
        
        final String format = Messages.cfg.getString("progress-bar.format", "%color%%bar%");
        return format.replace("%color%", color).replace("%bar%", bar.toString());
    }
}
