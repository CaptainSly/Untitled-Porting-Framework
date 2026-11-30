package com.duckcraftian.upf.gba;

import com.duckcraftian.upf.gba.gfx.PPU;

public class GBA {

    public static final long ROM_ADDRESS_MASK = 0x01FFFFFFL;

    public static final int SCREEN_WIDTH = 240;
    public static final int SCREEN_HEIGHT = 160;
    public static final int PALETTE_COLORS = 512;
    public static final int SCANLINES = 228;

    public static final int VRAM_SIZE = 0x18000;
    public static final int IO_SIZE = 0x60;

    public static final int IO_HALFWORDS = IO_SIZE / 2;

    public static final int OAM_ENTRIES = 128;

    public static final int OBJ_PAL_BASE = 256;
    public static final int OBJ_VRAM = 0x10000;
    public static final int[] OBJ_WIDTHS = {8, 16, 32, 64, 16, 32, 32, 64, 8, 8, 16, 32};
    public static final int[] OBJ_HEIGHTS = {8, 16, 32, 64, 8, 8, 16, 32, 16, 32, 32, 64};

    // Registers
    public static final int REG_DISPCNT = 0x00;
    public static final int REG_DISPSTAT = 0x04;
    public static final int REG_VCOUNT = 0x06;
    public static final int REG_BG0CNT = 0x08;
    public static final int REG_BG0HOFS = 0x10;
    public static final int REG_WIN0H = 0x40;
    public static final int REG_WIN1H = 0x42;
    public static final int REG_WIN0V = 0x44;
    public static final int REG_WIN1V = 0x46;
    public static final int REG_WININ = 0x48;
    public static final int REG_WINOUT = 0x4A;
    public static final int REG_BLDCNT = 0x50;
    public static final int REG_BLDALPHA = 0x52;
    public static final int REG_BLDY = 0x54;

    public static final int DISPSTAT_HBLANK_IRQ = 0x0010;
    public static final int DISPSTAT_VCOUNT_IRQ = 0x0020;

    public static final int DISPCNT_OBJ_1D = 0x0040;
    public static final int DISPCNT_BG0_ON = 0x0100;
    public static final int DISPCNT_OBJ_ON = 0x1000;
    public static final int DISPCNT_WIN0_ON = 0x2000;
    public static final int DISPCNT_WIN1_ON = 0x4000;


    public static final PPU PPU = new PPU();

}