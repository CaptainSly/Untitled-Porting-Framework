package com.duckcraftian.upf.ps2.gfx;

import org.tinylog.Logger;

import java.util.ArrayList;
import java.util.List;

import static com.duckcraftian.upf.ps2.PS2.*;

public class GS {

    private final long[] regs;
    private final GSVertex[] queue;
    private final boolean[] warnedPrimType = new boolean[8];

    private final List<GSVertex> triangles;

    private boolean warnedHwreg;
    private int queued;

    public GS() {
        regs = new long[256];
        queue = new GSVertex[3];
        triangles = new ArrayList<>();
    }

    public void write(int reg, long data) {
        regs[reg] = data;

        if (reg == GS_PRIM) {
            queued = 0;
        } else if (reg == GS_XYZF2 || reg == GS_XYZF3) {
            int x = (int) (data & 0xFFFF);
            int y = (int) ((data >> 16) & 0xFFFF);
            long z = (data >> 32) & 0xFFFFFF;
            regs[GS_FOG] = data & 0xFF00000000000000L;
            kick(x, y, z, reg == GS_XYZF2);
        } else if (reg == GS_XYZ2 || reg == GS_XYZ3) {
            int x = (int) (data & 0xFFFF);
            int y = (int) (data >> 16) & 0xFFFF;
            long z = (data >> 32) & 0xFFFFFFFFL;
            kick(x, y, z, reg == GS_XYZ2);
        } else if (reg == GS_HWREG) {
            if (!warnedHwreg) {
                warnedHwreg = true;
                Logger.error("GS | HWREG Texture Data Dropped");
            }
        }

    }

    private void kick(int x, int y, long z, boolean draw) {
        long prim = regs[GS_PRIM];
        int primType = (int) (prim & 7);
        int context = (int) ((prim >> 9) & 1);
        long offsets = regs[GS_XYOFFSET_1 + context];
        int offsetX = (int) (offsets & 0xFFFF);
        int offsetY = (int) (offsets >> 32) & 0xFFFF;
        int fog = (int) (regs[GS_FOG] >> 56) & 0xFF;

        GSVertex vertex = new GSVertex(x - offsetX, y - offsetY, z, regs[GS_RGBAQ], regs[GS_ST], regs[GS_UV], fog);

        if (primType != PRIM_TRIANGLE && primType != PRIM_STRIP && primType != PRIM_FAN) {
            if (!warnedPrimType[primType]) {
                warnedPrimType[primType] = true;
                Logger.error("Unimplemented GS Primitive Type: " + primType);
            }

            queued = 0;
            return;
        }

        queue[queued] = vertex;
        queued += 1;

        if (queued == 3) {
            if (draw) emit(queue[0], queue[1], queue[2]);

            if (primType == PRIM_TRIANGLE) queued = 0;
            else if (primType == PRIM_STRIP) {
                queue[0] = queue[1];
                queue[1] = queue[2];
                queued = 2;
            } else {
                queue[1] = queue[2];
                queued = 2;
            }
        }
    }

    private void emit(GSVertex a, GSVertex b, GSVertex c) {
        triangles.add(a);
        triangles.add(b);
        triangles.add(c);
        Logger.debug("GS | Triangle: [" + describe(a) + "], [" + describe(b) + "], [" + describe(c) + "]");
    }

    private String describe(GSVertex vertex) {
        int id = (int) (vertex.getRgbaq() & 0xFF);
        return id + " " + vertex.getX() + ", " + vertex.getY() + ", " + vertex.getZ() + ", " + vertex.getFog();
    }

    public long[] getRegs() {
        return regs;
    }

    public GSVertex[] getQueue() {
        return queue;
    }

    public List<GSVertex> getTriangles() {
        return triangles;
    }

    public int getQueued() {
        return queued;
    }
}