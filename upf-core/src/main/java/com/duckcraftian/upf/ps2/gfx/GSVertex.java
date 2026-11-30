package com.duckcraftian.upf.ps2.gfx;

public class GSVertex {

    private int x, y, fog;
    private long z;
    private long rgbaq;
    private long st, uv;

    public GSVertex(int x, int y, long z, long rgbaq, long st, long uv, int fog) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.rgbaq = rgbaq;
        this.st = st;
        this.uv = uv;
        this.fog = fog;
    }

    public void setX(int x) {
        this.x = x;
    }

    public void setY(int y) {
        this.y = y;
    }

    public void setFog(int fog) {
        this.fog = fog;
    }

    public void setZ(long z) {
        this.z = z;
    }

    public void setRgbaq(long rgbaq) {
        this.rgbaq = rgbaq;
    }

    public void setSt(long st) {
        this.st = st;
    }

    public void setUv(long uv) {
        this.uv = uv;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getFog() {
        return fog;
    }

    public long getZ() {
        return z;
    }

    public long getRgbaq() {
        return rgbaq;
    }

    public long getSt() {
        return st;
    }

    public long getUv() {
        return uv;
    }
}