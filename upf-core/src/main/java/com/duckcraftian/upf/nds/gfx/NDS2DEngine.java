package com.duckcraftian.upf.nds.gfx;

public class NDS2DEngine {

    private int dispcnt;

    private byte[] bgVram;
    private short[] palette;
    private int[] bgcnt;
    private int[] bgScroll;

    public NDS2DEngine() {
        bgVram = new byte[0x20000];
        palette = new short[256];
        bgcnt = new int[4];
        bgScroll = new int[4];
    }

    public void writeVram(int offset, byte[] bytes) {
        System.arraycopy(bytes, 0, bgVram, offset, bytes.length);
    }

    public void writeVram16(int offset, short[] values) {
        for (int i = 0; i < values.length; i++) {
            int value = values[i] & 0xFFFF;
            bgVram[offset + i * 2] = (byte) (value & 0xFF);
            bgVram[offset + i * 2 + 1] = (byte) (value >> 8);
        }
    }

    public void writePalette(int index, short color) {
        palette[index] = color;
    }

    public void writeDispcnt(int value) {
        dispcnt = value;
    }

    public void writeBgcnt(int n, int value) {
        bgcnt[n] = value;
    }

    public void writeBgScroll(int n, int value) {
        bgScroll[n] = value;
    }

    public int getDispcnt() {
        return dispcnt;
    }

    public byte[] getBgVram() {
        return bgVram;
    }

    public short[] getPalette() {
        return palette;
    }

    public int[] getBgcnt() {
        return bgcnt;
    }

    public int[] getBgScroll() {
        return bgScroll;
    }
}