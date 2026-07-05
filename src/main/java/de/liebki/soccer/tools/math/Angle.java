package de.liebki.soccer.tools.math;

import org.bukkit.Location;

public class Angle
{
    public double yaw;
    public double pitch;
    
    public Angle(final Location loc) {
        this.yaw = this.convertAngle(loc.getYaw());
        this.pitch = this.convertAngle(loc.getPitch());
    }
    
    public Angle() {
        this.yaw = 0.0;
        this.pitch = 0.0;
    }
    
    public void add(final Angle ang) {
        this.pitch += ang.pitch;
        this.yaw += ang.yaw;
    }
    
    public void normalize(final double val) {
        this.mul(val / this.length());
    }
    
    public double length() {
        return Math.sqrt(this.yaw * this.yaw + this.pitch * this.pitch);
    }
    
    private double convertAngle(final double val) {
        return -val * 0.017453;
    }
    
    public void vectorToAngle(final Vector vec) {
        this.pitch = -(Math.atan2(Math.abs(vec.x) + Math.abs(vec.z), vec.y) / 0.017453 - 90.0);
        this.yaw = -Math.atan2(vec.x, vec.z) / 0.017453;
    }
    
    private void mul(final double val) {
        this.pitch *= val;
        this.yaw *= val;
    }
}
