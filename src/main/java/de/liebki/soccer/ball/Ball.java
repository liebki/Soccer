package de.liebki.soccer.ball;

import de.liebki.soccer.Config;
import de.liebki.soccer.Soccer;
import de.liebki.soccer.skin.SkullSkin;
import de.liebki.soccer.tools.EffectUtils;
import de.liebki.soccer.tools.math.Angle;
import de.liebki.soccer.tools.math.ObjectPool;
import de.liebki.soccer.tools.math.Vector;
import org.bukkit.*;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.EulerAngle;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Ball
{
    private boolean isLife;
    private int timer;
    private boolean isTimerStarted;
    private final Vector velocity;
    private EulerAngle rotation;
    private final Angle rotationSpeed;
    private final Location position;
    private final Angle angle;
    private final Map<String, Material> blockCache;
    private int lastCacheX;
    private int lastCacheY;
    private int lastCacheZ;
    private final Location standPos;
    private ArmorStand stand;
    private SkullSkin skin;
    private final LivingEntity target;
    private Chunk chunk;
    private final Long ballToken;
    private UUID lastToucher;
    private int lastGoalIndex;
    private String lastGoalGame;

    public Ball(final Location position, final Vector velocity, final SkullSkin skin) {
        this(position, velocity, skin, null, null);
    }

    public Ball(final Location position, final Vector velocity, final SkullSkin skin, final Long ballToken, final UUID lastToucher) {
        this.isLife = true;
        this.timer = 0;
        this.blockCache = new HashMap<String, Material>();
        this.lastCacheX = Integer.MIN_VALUE;
        this.lastCacheY = Integer.MIN_VALUE;
        this.lastCacheZ = Integer.MIN_VALUE;
        this.velocity = velocity;
        this.position = position.clone();
        this.skin = skin;
        this.standPos = this.position.clone();
        this.angle = new Angle(this.position);
        this.rotationSpeed = new Angle();
        this.rotFloorAccelerate();
        this.rotation = new EulerAngle(0.0, 0.0, 0.0);
        this.stand = this.spawnStand();
        this.chunk = this.position.getChunk();
        this.target = this.spawnTarget();
        this.ballToken = ballToken;
        this.lastToucher = lastToucher;
        this.lastGoalIndex = 0;
        this.lastGoalGame = null;
        Soccer.getBallsContainer().addBall(this);
    }
    
    public boolean isLife() {
        return this.isLife;
    }
    
    public void update() {
        if (!this.isLife) {
            return;
        }
        for (int i = 0; i < Config.IPT; ++i) {
            this.processGravity();
            this.angle.vectorToAngle(this.velocity);
            this.stabilize();
            this.applyVelocity();
        }
        this.rotation = this.rotation.add(this.rotationSpeed.pitch, this.rotationSpeed.yaw, 0.0);
        this.processTail();
        this.despawnProcess();
        this.chunkCheck();
        Soccer.getGameManager().handleBallUpdate(this);
    }
    
    public Location getLocation() {
        return this.position.clone();
    }
    
    public SkullSkin getSkin() {
        return this.skin;
    }
    
    public Chunk getChunk() {
        return this.chunk;
    }

    public Long getBallToken() {
        return this.ballToken;
    }

    public UUID getLastToucher() {
        return this.lastToucher;
    }

    public void setLastToucher(final Player player) {
        if (player != null) {
            this.lastToucher = player.getUniqueId();
        }
    }

    public int getLastGoalIndex() {
        return this.lastGoalIndex;
    }

    public void setLastGoalIndex(final int index) {
        this.lastGoalIndex = index;
    }

    public String getLastGoalGame() {
        return this.lastGoalGame;
    }

    public void setLastGoalGame(final String game) {
        this.lastGoalGame = game;
    }

    public ItemStack getBallItem() {
        final ItemStack item = this.skin.getItem();
        if (this.ballToken == null) {
            return item;
        }

        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        final PersistentDataContainer container = meta.getPersistentDataContainer();
        container.set(Soccer.getBallRandomKey(), PersistentDataType.LONG, this.ballToken);

        item.setItemMeta(meta);
        return item;
    }

    public void remove(final boolean isDrop) {
        this.isLife = false;
        Soccer.getBallsContainer().removeBall(this);

        try {
            if (this.stand != null && this.stand.isValid()) {
                this.stand.remove();
            }
        }
        catch (final Throwable t) {}
        try {
            if (this.target != null && this.target.isValid()) {
                this.target.remove();
            }
        }

        catch (final Throwable t2) {}
        if (isDrop) {
            try {
                this.position.getWorld().dropItem(this.position, this.getBallItem());
            }
            catch (final Throwable t3) {}
        }
    }
    
    public void punch(final Vector power) {
        this.velocity.mul(0.0);
        this.velocity.add(power);

        this.rotWallAccelerate();
                this.playSound();

        EffectUtils.spawnParticle(this.position.getWorld(), this.position, Config.BALL_PUNCH_PARTICLE, Config.EFFECTS_FALLBACK_PARTICLE,
                1, 0.1, 0.1, 0.1, 0.0,
                org.bukkit.Color.fromRGB(Config.BALL_PUNCH_COLOR_R, Config.BALL_PUNCH_COLOR_G, Config.BALL_PUNCH_COLOR_B));

    }
    
    public boolean isPigOwning(final LivingEntity foundTarget) {
        return foundTarget.equals((Object)this.target);
    }
    
    private void stabilize() {
        if (this.velocity.length() > Config.MAX_SPEED) {
            this.velocity.normalize(Config.MAX_SPEED);
        }

        if (this.rotationSpeed.length() > Config.MAX_ROT_SPEED) {
            this.rotationSpeed.normalize(Config.MAX_ROT_SPEED);
        }
    }
    
    private void applyVelocity() {
        final Vector newPos = ObjectPool.acquireVector(this.position.getX() + this.velocity.x, this.position.getY() + this.velocity.y, this.position.getZ() + this.velocity.z);
        try {
            final int xfbd = (int)Math.floor(newPos.x);
            final int yfbd = (int)Math.floor(newPos.y);

            final int zfbd = (int)Math.floor(newPos.z);
            final Location blockLoc = new Location(this.position.getWorld(), (double)xfbd, (double)yfbd, (double)zfbd);

            this.updateBlockCacheIfNeeded(xfbd, yfbd, zfbd);
            final Material block = this.blockCache.getOrDefault(this.keyOf(xfbd, yfbd, zfbd), this.position.getWorld().getBlockAt(xfbd, yfbd, zfbd).getType());
            if (!Config.TRANSPARENT_MATERIALS.contains(block)) {
                this.bounce(newPos, block);
            } else {
                this.position.setX(newPos.x);
                this.position.setY(newPos.y);
                this.position.setZ(newPos.z);
                this.updateStandPosition();
            }
        }
        finally {
            ObjectPool.releaseVector(newPos);
        }
    }
    
    private void updateBlockCacheIfNeeded(final int x, final int y, final int z) {
        if (x != this.lastCacheX || y != this.lastCacheY || z != this.lastCacheZ) {
            this.blockCache.clear();
            final World world = this.position.getWorld();

            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        final int nx = x + dx;
                        final int ny = y + dy;
                        final int nz = z + dz;
                        final String key = this.keyOf(nx, ny, nz);
                        this.blockCache.put(key, world.getBlockAt(nx, ny, nz).getType());
                    }
                }
            }

            this.lastCacheX = x;
            this.lastCacheY = y;
            this.lastCacheZ = z;
        }
    }
    
    private String keyOf(final int x, final int y, final int z) {
        return x + ":" + y + ":" + z;
    }
    
    private void updateStandPosition() {
        this.standPos.set(this.position.getX(), this.position.getY() - 0.49 + (Math.sin((this.rotation.getX() * Config.RADIAN - 90.0) * 0.017453292519943295) * 0.2 + 0.2), this.position.getZ());
    }
    
    private void processGravity() {
        final Vector velocity = this.velocity;
        velocity.y += Config.GRAVITY;
    }
    
    private void processTail() {
        try {
            if (this.stand != null && this.stand.isValid()) {
                this.stand.teleport(this.standPos);
                this.stand.setHeadPose(this.rotation);
            }
            if (this.target != null && this.target.isValid()) {
                this.target.teleport(new Location(this.position.getWorld(), this.position.getX(), this.position.getY() - 1.0, this.position.getZ()));
            }
        }
        catch (final Exception ignored) {
            // ignore temporary entity teleport issues
        }
    }
    
    private void despawnProcess() {
        final double speed = this.velocity.length();
        if (speed <= Config.MAX_SPEED * 0.01) {
            if (!this.isTimerStarted) {
                this.isTimerStarted = true;
            }
            else {
                ++this.timer;
                if (this.timer >= Config.DESPAWN_TIME) {
                    this.remove(true);
                }
            }
        }
        else {
            this.isTimerStarted = false;
            this.timer = 0;
        }
    }
    
    private void bounce(final Vector collidePos, final Material block) {
        Double energyLoss = Config.BOUNCE_ENERGY_LOSSES.get(block);
        if (energyLoss == null) {
            energyLoss = Config.DEFAULT_BOUNCE_ENERGY_LOSS;
        }

        this.velocity.div(energyLoss);
        boolean isRot = true;

        if (this.velocity.length() <= Config.MAX_SPEED * 0.1) {
            this.decreaseRotSpeed();
            isRot = false;
        }
        else {
            this.playSound();
        }

        final Vector normal = collidePos.cloneV();
        final Vector pos = new Vector(this.position);

        normal.floor();
        normal.x += 0.5;

        normal.y += 0.5;
        normal.z += 0.5;

        normal.sub(pos);
        normal.abs();

        int axis = 0;
        if (normal.x > normal.z) {
            if (normal.y > normal.x) {
                if (isRot) {
                    this.rotFloorAccelerate();
                }
                axis = 2;
            }
            else {
                if (isRot) {
                    this.rotWallAccelerate();
                }
                axis = 1;
            }
        } else if (normal.y > normal.z) {
            if (isRot) {
                this.rotFloorAccelerate();
            }
            axis = 2;
        } else {
            if (isRot) {
                this.rotWallAccelerate();
            }
            axis = 3;
        }

        try {
            this.velocity.bounce(axis);
        }
        catch (final Exception ignored) {
            Soccer.getInstance().getLogger().warning("Invalid bounce axis: " + axis);
        }
    }
    
    private void decreaseRotSpeed() {
        final Angle rotationSpeed = this.rotationSpeed;
        rotationSpeed.yaw /= Config.ROT_BREAKING_SPEED;

        final Angle rotationSpeed2 = this.rotationSpeed;
        rotationSpeed2.pitch /= Config.ROT_BREAKING_SPEED;
    }
    
    private void rotWallAccelerate() {
        final Angle rotationSpeed = this.rotationSpeed;
        rotationSpeed.pitch += this.velocity.y * Config.ROT_SPEED_PROPORTION;

        final Angle rotationSpeed2 = this.rotationSpeed;
        rotationSpeed2.yaw += this.velocity.z * Config.ROT_SPEED_PROPORTION;
    }
    
    private void rotFloorAccelerate() {
        final Angle rotationSpeed = this.rotationSpeed;
        rotationSpeed.pitch += Math.sqrt(this.velocity.x * this.velocity.x + this.velocity.z * this.velocity.z) * Config.ROT_SPEED_PROPORTION;
    }
    
    private void playSound() {
        try {
            final String soundKey = Config.BOUNCE_SOUND.toLowerCase(java.util.Locale.ROOT).replace('_', '.');
            final NamespacedKey key = NamespacedKey.minecraft(soundKey);

            final Sound s = Registry.SOUNDS.get(key);
            if (s == null) {
                throw new IllegalArgumentException("Unknown sound key: " + Config.BOUNCE_SOUND);
            }
            this.position.getWorld().playSound(this.position, s, 1.0f, 1.0f);
        }
        catch (final IllegalArgumentException ignored) {
            this.position.getWorld().playSound(this.position, Sound.BLOCK_BAMBOO_BREAK, 1.0f, 1.0f);
        }
    }
    
    private void chunkCheck() {
        final Chunk nowChunk = this.position.getChunk();
        if (!nowChunk.equals(this.chunk)) {
            final Chunk old = this.chunk;
            this.chunk = nowChunk;
            
            Soccer.getBallsContainer().moveBall(this, old);
        }
    }
    
    private ArmorStand spawnStand() {
        final ArmorStand st = (ArmorStand)this.position.getWorld().spawnEntity(this.position, EntityType.ARMOR_STAND);
        st.getEquipment().setHelmet(this.skin.getItem());
        st.setGravity(false);
        st.setBasePlate(false);
        st.setVisible(false);
        st.setInvulnerable(true);
        st.setCanPickupItems(false);
        st.setCollidable(false);
        st.setSmall(true);
        return st;
    }
    
    private LivingEntity spawnTarget() {
        final ArmorStand st = (ArmorStand)this.position.getWorld().spawnEntity(this.position, EntityType.ARMOR_STAND);
        st.getEquipment().setHelmet(new ItemStack(Material.AIR));
        st.setGravity(false);
        st.setBasePlate(false);
        st.setVisible(false);
        st.setCanPickupItems(false);
        st.setCollidable(false);
        return st;
    }
}
