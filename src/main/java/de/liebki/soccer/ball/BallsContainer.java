package de.liebki.soccer.ball;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class BallsContainer
{
    private final Map<Chunk, CopyOnWriteArrayList<Ball>> balls;
    private final Map<Chunk, Ball[]> chunkCache;
    
    public BallsContainer() {
        this.balls = new ConcurrentHashMap<Chunk, CopyOnWriteArrayList<Ball>>();
        this.chunkCache = new ConcurrentHashMap<Chunk, Ball[]>();
    }
    
    public void addBall(final Ball ball) {
        final Chunk c = ball.getChunk();
        this.balls.computeIfAbsent(c, k -> new CopyOnWriteArrayList()).add(ball);
        this.invalidateCache(c);
    }
    
    public void moveBall(final Ball ball, final Chunk oldChunk) {
        this.removeBall(ball, oldChunk);
        this.addBall(ball);
    }
    
    public void removeBall(final Ball ball) {
        this.removeBall(ball, ball.getChunk());
    }
    
    private void removeBall(final Ball ball, final Chunk chunk) {
        if (chunk == null) {
            return;
        }
        final CopyOnWriteArrayList<Ball> list = this.balls.get(chunk);
        if (list == null) {
            return;
        }
        list.remove(ball);
        if (list.isEmpty()) {
            this.balls.remove(chunk);
        }
        this.invalidateCache(chunk);
    }
    
    public Ball[] getBalls(final Chunk chunk) {
        final Ball[] cached = this.chunkCache.get(chunk);
        if (cached != null) {
            return cached;
        }

        final List<Ball> resultList = new ArrayList<Ball>();
        final World world = chunk.getWorld();

        final int px = chunk.getX();
        final int pz = chunk.getZ();

        for (int x = px - 1; x <= px + 1; ++x) {
            for (int z = pz - 1; z <= pz + 1; ++z) {
                final CopyOnWriteArrayList<Ball> part = this.balls.get(world.getChunkAt(x, z));
                if (part != null) {
                    resultList.addAll(part);
                }
            }
        }
        final Ball[] arr = resultList.toArray(new Ball[0]);
        this.chunkCache.put(chunk, arr);

        return arr;
    }
    
    private void invalidateCache(final Chunk chunk) {
        final World world = chunk.getWorld();
        for (int x = chunk.getX() - 1; x <= chunk.getX() + 1; ++x) {
            for (int z = chunk.getZ() - 1; z <= chunk.getZ() + 1; ++z) {
                this.chunkCache.remove(world.getChunkAt(x, z));
            }
        }
    }
    
    public void dropAllBalls() {
        for (final Ball b : this.getAllBalls()) {
            try {
                b.remove(true);
            }
            catch (final Exception ignored) {
                // ignore individual cleanup failures during shutdown
            }
        }

        this.chunkCache.clear();
        this.balls.clear();
    }
    
    public Ball[] getNearbyBalls(final Location loc, final double radius) {
        final Chunk chunk = loc.getChunk();
        final Ball[] candidates = this.getBalls(chunk);

        if (candidates.length == 0) {
            return new Ball[0];
        }

        final double rsq = radius * radius;
        final List<Ball> out = new ArrayList<Ball>();

        for (final Ball b : candidates) {
            try {
                final double dx = b.getLocation().getX() - loc.getX();
                final double dy = b.getLocation().getY() - loc.getY();
                final double dz = b.getLocation().getZ() - loc.getZ();
                if (dx * dx + dy * dy + dz * dz <= rsq) {
                    out.add(b);
                }
            }
            catch (final Exception ignored) {
                // skip broken ball entries silently
            }
        }
        return out.toArray(new Ball[0]);
    }

    public List<Ball> getAllBalls() {
        final List<Ball> all = new ArrayList<Ball>();
        for (final CopyOnWriteArrayList<Ball> list : this.balls.values()) {
            all.addAll(list);
        }
        
        return List.copyOf(all);
    }
}
