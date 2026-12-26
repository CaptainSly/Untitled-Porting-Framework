package com.duckcraftian.upf.ps2.gfx;

import org.tinylog.Logger;

import static com.duckcraftian.upf.ps2.PS2.*;
import static com.duckcraftian.upf.system.DataTypeHelper.s32LE;

public class VIF {

    private int cl = 1, wl = 1;
    private int mask;
    private int tops;
    private int base;
    private int offset;
    private boolean dbf;

    private int[] row = new int[4], column = new int[4];

    private VU vu;

    private boolean[] warned = new boolean[128];

    public VIF(VU vu) {
        this.vu = vu;
    }

    public int walkStream(byte[] buf, int firstByte, int endByte) {
        int cursor = firstByte;
        while (cursor < endByte) {
            int commandAt = cursor;
            int word = s32LE(buf, cursor);
            int opcode = (word >> 24) & 0x7F;
            int num = (word >> 16) & 0xFF;
            int imm = word & 0xFFFF;
            cursor += 4;

            int key = (opcode >= 0x60) ? UPF_OP_UNPACK : opcode;

            switch (key) {
                case OP_NOP -> { /* Pants? Shidded. */}
                case OP_STCYCL -> {
                    cl = imm & 0xFF;
                    wl = (imm >> 8) & 0xFF;
                }
                case OP_OFFSET -> {
                    offset = imm & 0x3FF;
                    dbf = false;
                    tops = base;
                }
                case OP_BASE -> base = imm & 0x3FF;
                case OP_STMASK -> {
                    mask = s32LE(buf, cursor);
                    cursor += 4;
                }
                case OP_STROW -> {
                    for (int i = 0; i < 4; i++) {
                        row[i] = s32LE(buf, cursor);
                        cursor += 4;
                    }
                }
                case OP_STMOD -> {
                    int mode = (imm & 3);
                    if (mode != 0)
                        Logger.error("Unimplemented STMOD mode: " + mode + ", offset CommandAt: " + commandAt);
                }
                case OP_STCOL -> {
                    for (int i = 0; i < 4; i++) {
                        column[i] = s32LE(buf, cursor);
                        cursor += 4;
                    }
                }
                case OP_MSCNT -> startProgram(vu.getResumeSlot());
                case OP_MPG -> cursor = mpg(buf, cursor, num, imm);
                case OP_FLUSHE, OP_FLUSH, OP_FLUSHA, OP_MARK, OP_MSKPATH3 -> {
                }
                case OP_MSCAL, OP_MSCALF -> startProgram(imm);
                case UPF_OP_UNPACK -> {
                    cursor = unpack(buf, cursor, opcode, num, imm);
                    if (cursor == -1) return commandAt;
                }
                default -> {
                    if (!warned[opcode]) {
                        warned[opcode] = true;
                        Logger.error("Unimplemented VIF Command: 0x" + Integer.toHexString(opcode).toUpperCase() + " - Offset: " + commandAt + ", Stream End: " + endByte);
                    }
                    return commandAt;
                }
            }

        }
        return cursor;
    }

    private int unpack(byte[] buf, int payloadAt, int opcode, int num, int imm) {
        int format = opcode & 0x0F;
        boolean masked = (opcode & 0x10) != 0;
        boolean unsignedData = (imm & 0x4000) != 0;

        int laneCount = 4;
        if (format == FORMAT_V3_32) laneCount = 3;
        else if (format != FORMAT_S32 && format != FORMAT_V2_32 && format != FORMAT_V2_16 && format != FORMAT_V4_32) {
            if (!warned[opcode]) {
                warned[opcode] = true;
                Logger.error("Unimplemented VIF Unpack: 0x" + Integer.toHexString(opcode).toUpperCase() + ", Offset: " + (payloadAt - 4));
            }

            return -1;
        }

        int writeCount = num;
        if (writeCount == 0) writeCount = 256;

        int writeLength = wl;
        if (writeLength == 0) writeLength = 256;

        int startSlot = imm & 0x3FF;
        if ((imm & 0x8000) != 0) startSlot += tops;

        int cursor = payloadAt;
        int[] data = new int[4];

        for (int w = 0; w < writeCount; w++) {
            int phase = w % writeLength;
            boolean hasSource = phase < cl;

            int slot = startSlot + w;
            if (writeLength <= cl) slot = startSlot + cl * (w / writeLength) + phase;
            slot &= vu.getDataMask();

            if (hasSource) {
                if (format == FORMAT_S32) {
                    int value = s32LE(buf, cursor);
                    cursor += 4;
                    for (int i = 0; i < 4; i++) data[i] = value;
                } else if (format == FORMAT_V2_32) {
                    int first = s32LE(buf, cursor);
                    int second = s32LE(buf, cursor + 4);
                    cursor += 8;
                    data[0] = first;
                    data[1] = second;
                    data[2] = first;
                    data[3] = second;
                } else if (format == FORMAT_V2_16) {
                    int pair = s32LE(buf, cursor);
                    cursor += 4;
                    int first = pair & 0xFFFF;
                    int second = (pair >> 16) & 0xFFFF;
                    if (!unsignedData) {
                        first = extend16(first);
                        second = extend16(second);
                    }

                    data[0] = first;
                    data[1] = second;
                    data[2] = first;
                    data[3] = second;
                } else {
                    for (int i = 0; i < laneCount; i++) {
                        data[i] = s32LE(buf, cursor);
                        cursor += 4;
                    }
                }
            }

            int maskRow = phase;
            if (maskRow > 3) maskRow = 3;

            for (int lane = 0; lane < 4; lane++) {
                int selector = 0;
                if (masked) selector = (mask >> (8 * maskRow + 2 * lane)) & 3;

                int at = 4 * slot + lane;

                if (selector == 1) vu.getVuData()[at] = row[lane];
                else if (selector == 2) vu.getVuData()[at] = column[maskRow];
                else if (selector == 0 && hasSource && lane < laneCount)
                    vu.getVuData()[at] = data[lane];
            }
        }

        return cursor;
    }

    private int mpg(byte[] buffer, int payloadAt, int num, int imm) {
        int slotCount = num;
        if (slotCount == 0) slotCount = 256;

        int cursor = payloadAt;
        int at = imm * 2;

        for (int i = 0; i < slotCount * 2; i++) {
            vu.getMicroData()[at + i] = s32LE(buffer, cursor);
            cursor += 4;
        }

        return cursor;
    }

    private int extend16(int value) {
        if ((value & 0x8000) != 0) value |= 0xFFFF0000;
        return value;
    }

    private void startProgram(int startSlot) {
        vu.setTop(tops);
        dbf = !dbf;
        if (dbf) tops = (base + offset) & 0x3FF;
        else tops = base;

        int executed = vu.run(startSlot);
    }

    public VU getVU() {
        return vu;
    }

}