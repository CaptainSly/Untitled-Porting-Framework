package com.duckcraftian.upf.ps2.gfx;

import org.tinylog.Logger;

import static com.duckcraftian.upf.ps2.PS2.*;

public class GIF {

    private final GS gs;

    private long q;
    private int[] words;

    public GIF(GS gs) {
        this.gs = gs;
    }

    public long readHalf(int[] words, int quad, int half) {
        int at = 4 * quad + 2 * half;
        long low = Integer.toUnsignedLong(words[at]);
        long high = Integer.toUnsignedLong(words[at + 1]);
        return low | (high << 32);
    }

    public int processPacket(int[] words, int firstQuad, int quadMask) {
        int used = 0;
        boolean eop = false;

        while (!eop) {
            if (used > quadMask) {
                Logger.error("GIF Packet with no EOP - start: 0x" + Integer.toHexString(firstQuad).toUpperCase());
                return used;
            }

            int quad = (firstQuad + used) & quadMask;
            long tag = readHalf(words, quad, 0);
            long descriptors = readHalf(words, quad, 1);
            used += 1;

            int loopCount = (int) (tag & 0x7FFF);
            eop = ((tag >> 15) & 1) != 0;
            boolean usePrim = ((tag >> 46) & 1) != 0;

            long prim = (tag >> 47) & 0x7FF;
            int format = (int) ((tag >> 58) & 3);
            int regCount = (int) ((tag >> 60) & 0xF);
            if (regCount == 0) regCount = 16;
            q = 0x3F800000;

            if (loopCount != 0) {
                if (usePrim) gs.write(GS_PRIM, prim);

                if (format >= 2) {
                    for (int i = 0; i < loopCount; i++) {
                        quad = (firstQuad + used) & quadMask;
                        gs.write(GS_HWREG, readHalf(words, quad, 0));
                        gs.write(GS_HWREG, readHalf(words, quad, 1));
                        used += 1;

                    }
                } else if (format == 1) {
                    int total = loopCount * regCount;

                    for (int i = 0; i < total; i++) {
                        int descriptor = (int) ((descriptors >> (4 * (i % regCount))) & 0xF);
                        if (descriptor != GIF_NOP) {
                            quad = (firstQuad + used + i / 2) & quadMask;
                            gs.write(descriptor, readHalf(words, quad, i % 2));
                        }
                    }

                    used += (total + 1) / 2;
                } else {
                    for (int loop = 0; loop < loopCount; loop++) {
                        for (int r = 0; r < regCount; r++) {
                            int descriptor = (int) ((descriptors >> (4 * r)) & 0xF);
                            quad = (firstQuad + used) & quadMask;
                            long low = readHalf(words, quad, 0);
                            long high = readHalf(words, quad, 1);
                            writePacked(descriptor, low, high);
                            used += 1;
                        }
                    }
                }
            }
        }

        Logger.debug("GIF | Packet - start: 0x" + Integer.toHexString(firstQuad) + ", Quads: " + used);
        return used;
    }

    private void writePacked(int descriptor, long low, long high) {
        long x = low & 0xFFFF;
        long y = (low >> 32) & 0xFFFF;
        boolean noDraw = ((high >> 47) & 1) != 0;

        switch (descriptor) {
            case GS_PRIM -> gs.write(GS_PRIM, low & 0x7FF);
            case GS_RGBAQ -> {
                long red = low & 0xFF;
                long green = (low >> 32) & 0xFF;
                long blue = high & 0xFF;
                long alpha = (high >> 32) & 0xFF;
                gs.write(GS_RGBAQ, red | (green << 8) | (blue << 16) | (alpha << 24) | (q << 32));
            }
            case GS_ST -> {
                q = high & 0xFFFFFFFFL;
                gs.write(GS_ST, low);
            }
            case GS_UV -> {
                long u = low & 0x3FFF;
                long v = (low >> 32) & 0x3FFF;
                gs.write(GS_UV, u | (v << 16));
            }
            case GS_XYZF2 -> {
                long z = (high >> 4) & 0xFFFFFFL;
                long fog = (high >> 36) & 0xFF;
                int destination = GS_XYZF2;
                if (noDraw) destination = GS_XYZF3;
                gs.write(destination, x | (y << 16) | (z << 32) | (fog << 56));
            }
            case GS_XYZ2 -> {
                long z = high & 0xFFFFFFFFL;
                int destination = GS_XYZ2;
                if (noDraw) destination = GS_XYZ3;
                gs.write(destination, x | (y << 16) | (z << 32));
            }
            case GS_FOG -> {
                long fog = (high >> 36) & 0xFF;
                gs.write(GS_FOG, fog << 56);
            }
            case GIF_AD -> gs.write((int) (high & 0xFF), low);
            default -> {
                if (descriptor != GIF_NOP)
                    gs.write(descriptor, low);
            }
        }
    }

}