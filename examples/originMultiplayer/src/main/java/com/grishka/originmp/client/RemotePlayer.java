package com.grishka.originmp.client;

/** Another player, smoothed towards the last position the server sent. Position is eye height. */
public class RemotePlayer {
    public final int id;
    public final String name;
    public float x, y, z, yRot, xRot;
    private float tx, ty, tz, tyRot, txRot;

    public RemotePlayer(int id, String name, float x, float y, float z, float yRot, float xRot) {
        this.id = id;
        this.name = name;
        this.x = this.tx = x;
        this.y = this.ty = y;
        this.z = this.tz = z;
        this.yRot = this.tyRot = yRot;
        this.xRot = this.txRot = xRot;
    }

    void moveTo(float x, float y, float z, float yRot, float xRot) {
        this.tx = x;
        this.ty = y;
        this.tz = z;
        this.tyRot = yRot;
        this.txRot = xRot;
    }

    /** 60 times a second: move a third of the way to the target, which smooths 20 updates a second. */
    void tick() {
        float k = 0.35F;
        this.x += (this.tx - this.x) * k;
        this.y += (this.ty - this.y) * k;
        this.z += (this.tz - this.z) * k;
        float dYaw = this.tyRot - this.yRot;
        dYaw -= 360.0F * Math.round(dYaw / 360.0F); // turn the short way round
        this.yRot += dYaw * k;
        this.xRot += (this.txRot - this.xRot) * k;
    }
}
