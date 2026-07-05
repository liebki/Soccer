package de.liebki.soccer.tools.math;

import org.bukkit.Location;

public class Vector
{
    public double x;
    public double y;
    public double z;
    
    public Vector(final double x, final double y, final double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }
    
    public Vector(final Location loc) {
        this.x = loc.getX();
        this.y = loc.getY();
        this.z = loc.getZ();
    }
    
    public void add(final double val) {
        this.x += val;
        this.y += val;
        this.z += val;
    }
    
    public void mul(final double val) {
        this.x *= val;
        this.y *= val;
        this.z *= val;
    }
    
    public void div(final double val) {
        this.x /= val;
        this.y /= val;
        this.z /= val;
    }
    
    public void add(final Vector vec) {
        this.x += vec.x;
        this.y += vec.y;
        this.z += vec.z;
    }
    
    public void sub(final Vector vec) {
        this.x -= vec.x;
        this.y -= vec.y;
        this.z -= vec.z;
    }
    
    public void abs() {
        this.x = Math.abs(this.x);
        this.y = Math.abs(this.y);
        this.z = Math.abs(this.z);
    }
    
    public void ceil() {
        this.x = Math.ceil(this.x);
        this.y = Math.ceil(this.y);
        this.z = Math.ceil(this.z);
    }
    
    public void floor() {
        this.x = Math.floor(this.x);
        this.y = Math.floor(this.y);
        this.z = Math.floor(this.z);
    }
    
    public void normalize(final double val) {
        this.mul(val / this.length());
    }
    
    public double length() {
        return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
    }
    
    public void bounce(final int axis) {
        if (axis <= 0 || axis > 3) {
            throw new IllegalArgumentException("axis can only be in the range 1 to 3");
        }
        if (axis == 1) {
            this.x = 0.0 - this.x;
        }
        if (axis == 2) {
            this.y = 0.0 - this.y;
        }
        if (axis == 3) {
            this.z = 0.0 - this.z;
        }
    }
    
    public Vector cloneV() {
        return new Vector(this.x, this.y, this.z);
    }
}
