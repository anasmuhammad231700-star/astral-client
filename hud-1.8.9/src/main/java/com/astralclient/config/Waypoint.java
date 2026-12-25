package com.astralclient.config;

public class Waypoint {
    public String name = "Waypoint";
    public int x;
    public int y;
    public int z;
    public String world = "";
    public String dimension = "minecraft:overworld";
    public int color = -14494738;
    public boolean visible = true;
    public transient int cachedDist = -1;
    public transient String cachedLabel;
    public transient String cachedName;

    public String label(int dist, boolean withDistance) {
        if (!withDistance) {
            return this.name;
        } else {
            if (dist != this.cachedDist || this.cachedLabel == null || !this.name.equals(this.cachedName)) {
                this.cachedDist = dist;
                this.cachedName = this.name;
                this.cachedLabel = this.name + " (" + dist + "m)";
            }

            return this.cachedLabel;
        }
    }
}
