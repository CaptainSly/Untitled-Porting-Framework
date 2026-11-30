package com.duckcraftian.upf.gba.gfx;

public class BGR555 {

    public static int toRGB(int color) {
        int r = color & 0x1F;
        int g = (color >> 5) & 0x1F;
        int b = (color >> 10) & 0x1F;

        r = (r * 255) / 31;
        g = (g * 255) / 31;
        b = (b * 255) / 31;

        return (r << 16) | (g << 8) | b;
    }

}