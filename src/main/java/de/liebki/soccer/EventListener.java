package de.liebki.soccer;

import de.liebki.soccer.ball.Ball;
import de.liebki.soccer.game.GoalSelectionSession;
import de.liebki.soccer.skin.SkullSkin;
import de.liebki.soccer.tools.math.Ray;
import de.liebki.soccer.tools.math.Vector;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class EventListener implements Listener
{
    private final Map<Player, Long> timer;
    private static final double WALK_KICK_RADIUS = 1.2;
    private static final double SHIFT_KICK_RADIUS = 1.6;
    
    public EventListener() {
        this.timer = new HashMap<Player, Long>();
    }
    
    @EventHandler
    public void onBallRightClick(final PlayerInteractAtEntityEvent event) {
        if (!(event.getRightClicked() instanceof ArmorStand)) {
            return;
        }
        
        final Ball ball = this.getBall((LivingEntity)event.getRightClicked());
        if (ball == null) {
            return;
        }

        final Player player = event.getPlayer();
        if (!player.isSneaking()) {
            return;
        }
        
        if (player.getInventory().getItemInMainHand().getType() != Material.AIR) {
            return;
        }

        event.setCancelled(true);
        player.getInventory().setItemInMainHand(ball.getBallItem());

        ball.remove(false);
    }
    
    @EventHandler
    public void onPlayerMove(final PlayerMoveEvent event) {
        if (!Config.ENABLE_KICK_BY_WALK) {
            return;
        }

        final Player player = event.getPlayer();
        final Location from = event.getFrom();
        
        final Location to = event.getTo();
        if (to == null) {
            return;
        }
        
        if (from.getX() == to.getX() && from.getZ() == to.getZ()) {
            return;
        }
        
        if (player.isFlying()) {
            return;
        }
        
        final Ball[] nearbyBalls = Soccer.getBallsContainer().getNearbyBalls(player.getLocation(), 1.2);
        for (final Ball ball : nearbyBalls) {
            final Location pLoc = player.getLocation();
            final Location bLoc = ball.getLocation();
        
            if (Math.abs(pLoc.getX() - bLoc.getX()) <= 0.8 && Math.abs(pLoc.getZ() - bLoc.getZ()) <= 0.8 && Math.abs(pLoc.getY() - bLoc.getY()) <= 1.0) {
                final org.bukkit.util.Vector dir = pLoc.getDirection().normalize();
                final Vector power = new Vector(dir.getX() * 0.04, player.isSprinting() ? 0.0025 : 0.0017, dir.getZ() * 0.04);
        
                ball.setLastToucher(player);
                ball.punch(power);
        
                break;
            }
        }
    }
    
    @EventHandler
    public void onShiftKick(final PlayerToggleSneakEvent event) {
        if (!Config.ENABLE_KICK_BY_SHIFT) {
            return;
        }

        if (!event.isSneaking()) {
            return;
        }

        final Player player = event.getPlayer();
        final Ball[] nearbyBalls = Soccer.getBallsContainer().getNearbyBalls(player.getLocation(), 1.6);
        
        for (final Ball ball : nearbyBalls) {
            if (ball.getLocation().distance(player.getLocation()) <= 1.5) {
                final org.bukkit.util.Vector dir = player.getLocation().getDirection().normalize();
                final Vector power = new Vector(dir.getX() * 0.04, 0.02, dir.getZ() * 0.04);
        
                if (player.isSprinting()) {
                    power.mul(1.3);
                }
        
                ball.setLastToucher(player);
                ball.punch(power);
        
                break;
            }
        }
    }
    
    @EventHandler
    public void onDamage(final EntityDamageEvent event) {
        if (!Config.ENABLE_HAND_INTERACTION) {
            return;
        }

        if (!(event.getEntity() instanceof ArmorStand)) {
            return;
        }
        
        final Ball ball = this.getBall((LivingEntity)event.getEntity());
        if (ball == null) {
            return;
        }
        
        event.setCancelled(true);
        if (!(event instanceof EntityDamageByEntityEvent)) {
            return;
        }
        
        if (!(((EntityDamageByEntityEvent)event).getDamager() instanceof Player)) {
            return;
        }
        
        final Player player = (Player)((EntityDamageByEntityEvent)event).getDamager();
        final Location loc = player.getLocation();
        
        ball.setLastToucher(player);
        ball.punch(new Ray(loc, false).getPoint(this.getPunchPower(player)));
    }
    
    @EventHandler
    public void onRightClick(final PlayerInteractEvent event) {
        final Player player = event.getPlayer();

        if ((event.getAction() == Action.LEFT_CLICK_BLOCK || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && player.getInventory().getItemInMainHand().getType() == Material.IRON_AXE
                && Soccer.getGameManager().hasGoalSelection(player)
                && event.getClickedBlock() != null) {
            final GoalSelectionSession session = Soccer.getGameManager().getSelection(player);
            final Location clicked = event.getClickedBlock().getLocation();
            
            final boolean isLeftClick = event.getAction() == Action.LEFT_CLICK_BLOCK;
            if (session.getFirst() != null && session.getSecond() != null) {
                Soccer.getGameManager().cancelSelection(player);
            }
            
            Soccer.getGameManager().handleSelectionClick(player, clicked, isLeftClick);
            event.setCancelled(true);
            
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (SkullSkin.getSkin(player.getInventory().getItemInMainHand()) != null) {
                final Long nowTime = System.currentTimeMillis();
                final Long oldTime = this.timer.get(player);

                if (oldTime != null && nowTime - oldTime < 5L) {
                    return;
                }
                
                this.timer.put(player, nowTime);
                final Location loc = event.getClickedBlock().getLocation();
                
                loc.setX(loc.getX() + 0.5);
                loc.setZ(loc.getZ() + 0.5);
                
                ThrowController.throwBall(player, loc, 0.0);
                event.setCancelled(true);
            }
        }
        else if (event.getAction() == Action.LEFT_CLICK_BLOCK || event.getAction() == Action.LEFT_CLICK_AIR) {
            if (!Config.ENABLE_HAND_INTERACTION) {
                return;
            }

            final ThrowController controller = Soccer.getTcContainer().getController(player);
            if (controller != null) {
                controller.throwBall();
                return;
            }
            
            final boolean isCanceled = ThrowController.throwBall(player, this.getPunchPower(player));
            event.setCancelled(isCanceled);
        }
    }
    
    @EventHandler
    public void onSneak(final PlayerToggleSneakEvent event) {
        if (!Config.ENABLE_HAND_INTERACTION) {
            return;
        }

        if (!event.isSneaking()) {
            return;
        }
        
        final Player player = event.getPlayer();
        if (Soccer.getTcContainer().getController(player) != null) {
            return;
        }
        
        final ItemStack item = player.getInventory().getItemInMainHand();
        final SkullSkin skin = SkullSkin.getSkin(item);
        
        if (skin == null) {
            return;
        }
        
        final ThrowController controller = new ThrowController(skin, player);
    }
    
    @EventHandler
    public void onLeave(final PlayerQuitEvent event) {
        final Player player = event.getPlayer();
        this.timer.remove(player);
        Soccer.getTcContainer().removeController(player);
    }

    @EventHandler
    public void onInventoryClick(final InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        final boolean wearingTeamHat = Soccer.getGameManager().isTeamHat(player.getInventory().getHelmet());
        if (!wearingTeamHat) {
            return;
        }
        
        final boolean helmetSlotClicked = event.getSlotType() == SlotType.ARMOR || event.getSlot() == 39 || event.getRawSlot() == 39;
        final boolean teamHatTouched = Soccer.getGameManager().isTeamHat(event.getCurrentItem())
                || Soccer.getGameManager().isTeamHat(event.getCursor());
        
        if (helmetSlotClicked || teamHatTouched) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(final InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        
        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        if (!Soccer.getGameManager().isTeamHat(player.getInventory().getHelmet())) {
            return;
        }
        
        if (event.getInventorySlots().contains(39) || event.getRawSlots().contains(39)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrop(final PlayerDropItemEvent event) {
        final Player player = event.getPlayer();
        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        if (!Soccer.getGameManager().isTeamHat(player.getInventory().getHelmet())) {
            return;
        }
        
        if (Soccer.getGameManager().isTeamHat(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onJoin(final PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        Bukkit.getScheduler().runTask(Soccer.getInstance(), () -> Soccer.getGameManager().refreshTeamHat(player));
    }

    @EventHandler
    public void onDeath(final PlayerDeathEvent event) {
        final Player player = event.getEntity();
        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        event.getDrops().removeIf(Soccer.getGameManager()::isTeamHat);
    }

    @EventHandler
    public void onRespawn(final PlayerRespawnEvent event) {
        final Player player = event.getPlayer();
        if (!Soccer.getGameManager().isPlayerInAnyGame(player.getUniqueId())) {
            return;
        }
        
        Bukkit.getScheduler().runTask(Soccer.getInstance(), () -> Soccer.getGameManager().refreshTeamHat(player));
    }
    
    private Ball getBall(final LivingEntity pig) {
        final Ball[] balls2;
        final Ball[] balls = balls2 = Soccer.getBallsContainer().getBalls(pig.getLocation().getChunk());

        for (final Ball ball : balls2) {
            if (ball.isPigOwning(pig)) {
                return ball;
            }
        }

        return null;
    }
    
    private double getPunchPower(final Player player) {
        final Location loc = player.getLocation();
        double power = (Config.MAX_THROW_POWER - Config.MIN_THROW_POWER) / 2.0 + Config.MIN_THROW_POWER;

        final double fragment = (Config.MAX_THROW_POWER - Config.MIN_THROW_POWER) / 4.0 + Config.MIN_THROW_POWER;
        if (loc.getWorld().getBlockAt((int)loc.getX(), (int)(loc.getBlockY() - 0.5), (int)loc.getZ()).getType() == Material.AIR) {
            power += fragment;
        }

        if (player.isSprinting()) {
            power += fragment;
        }
        
        return power;
    }
}
