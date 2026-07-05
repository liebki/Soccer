package de.liebki.soccer.tools.math;

import java.util.ArrayDeque;
import java.util.Deque;

public class ObjectPool
{
    private static final Deque<Vector> vectorPool;
    private static final Deque<Angle> anglePool;
    
    public static Vector acquireVector(final double x, final double y, final double z) {
        Vector vector = ObjectPool.vectorPool.poll();
        if (vector == null) {
            vector = new Vector(x, y, z);
        }
        else {
            vector.x = x;
            vector.y = y;
            vector.z = z;
        }
        return vector;
    }
    
    public static void releaseVector(final Vector vector) {
        ObjectPool.vectorPool.offer(vector);
    }
    
    public static Angle acquireAngle() {
        Angle angle = ObjectPool.anglePool.poll();
        if (angle == null) {
            angle = new Angle();
        }
        else {
            angle.yaw = 0.0;
            angle.pitch = 0.0;
        }
        return angle;
    }
    
    public static void releaseAngle(final Angle angle) {
        ObjectPool.anglePool.offer(angle);
    }
    
    static {
        vectorPool = new ArrayDeque<Vector>();
        anglePool = new ArrayDeque<Angle>();
    }
}
