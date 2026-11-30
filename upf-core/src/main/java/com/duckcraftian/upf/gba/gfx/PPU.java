package com.duckcraftian.upf.gba.gfx;

import static com.duckcraftian.upf.gba.GBA.*;

public class PPU {

    private final byte[] vram;

    private final short[] oam;
    private final short[] io;
    private final short[] palette;
    private final short[] lineRegs;
    private final short[] linePalette;

    public Runnable hblankHook, vcountHook;

    public PPU() {
        vram = new byte[VRAM_SIZE];

        io = new short[IO_SIZE / 2];
        oam = new short[OAM_ENTRIES * 4];
        palette = new short[PALETTE_COLORS];
        lineRegs = new short[SCREEN_HEIGHT * IO_HALFWORDS];
        linePalette = new short[SCREEN_HEIGHT * PALETTE_COLORS];
    }

    public void runFrame() {
        for (int line = SCREEN_HEIGHT; line < SCANLINES; line++) {
            startLine(line);
            runHBlank();
        }

        for (int line = 0; line < SCREEN_HEIGHT; line++) {
            startLine(line);
            System.arraycopy(io, 0, lineRegs, line * IO_HALFWORDS, io.length);
            System.arraycopy(palette, 0, linePalette, line * PALETTE_COLORS, palette.length);
            runHBlank();
        }
    }

    private void startLine(int line) {
        write(REG_VCOUNT, line);

        int dispstat = read(REG_DISPSTAT);
        boolean enabled = (dispstat & DISPSTAT_VCOUNT_IRQ) != 0;

        if (vcountHook != null && enabled && (dispstat >> 8) == line) vcountHook.run();
    }

    private void runHBlank() {
        if (hblankHook != null && (read(REG_DISPSTAT) & DISPSTAT_HBLANK_IRQ) != 0)
            hblankHook.run();
    }

    public void setHblankHook(Runnable hook) {
        hblankHook = hook;
    }

    public void setVcountHook(Runnable hook) {
        vcountHook = hook;
    }

    public void writeOam(int index, int value) {
        oam[index] = (short) value;
    }

    public int readOam(int index) {
        return oam[index] & 0xFFFF;
    }

    public void writeVram(int offset, byte[] bytes) {
        System.arraycopy(bytes, 0, vram, offset, bytes.length);
    }

    public void writePalette(int index, int color) {
        palette[index] = (short) color;
    }

    public void write(int reg, int value) {
        io[reg >> 1] = (short) value;
    }

    public short getPalette(int index) {
        return palette[index];
    }

    public int read(int reg) {
        return io[reg >> 1] & 0xFFFF;
    }

    public short[] getPaletteTable() {
        return palette;
    }

    public short[] getIO() {
        return io;
    }

    public byte[] getVRAM() {
        return vram;
    }

    public short[] getLineRegs() {
        return lineRegs;
    }

    public short[] getLinePalette() {
        return linePalette;
    }
}