package de.liebki.soccer.tools.math;

import org.bukkit.Location;

public class Ray
{
    private final Angle angle;
    private Location offset;
    
    public Ray(final Location loc, final boolean useOffset) {
        this.angle = new Angle(loc);
        if (useOffset) {
            this.offset = loc;
        }
    }
    
    public Vector getPoint(final double distance) {
        final double cc = distance - Math.abs(this.angle.pitch) * (distance / 1.5707963267948966);
        final Vector point = new Vector(cc * Math.sin(this.angle.yaw), distance * Math.sin(this.angle.pitch), cc * Math.cos(this.angle.yaw));
        if (this.offset != null) {
            final Vector vector = point;
            vector.x += this.offset.getX();
            final Vector vector2 = point;
            vector2.y += this.offset.getY();
            final Vector vector3 = point;
            vector3.z += this.offset.getZ();
        }
        return point;
    }
}
