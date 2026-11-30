package com.duckcraftian.upf.gba;

import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class GBABios {

    public static byte[] lz77(byte[] source, int start) {
        if (u8(source, start) != 0x10) {
            throw new IllegalArgumentException("Not an LZ77 Stream at offset: " + start + ", first byte is: 0x" + Long.toHexString(u8(source, start)).toUpperCase());
        }

        int size = u8(source, start + 1) | (u8(source, start + 2) << 8) | (u8(source, start + 3) << 16);
        byte[] out = new byte[size];

        int inPos = start + 4;
        int outPos = 0;

        while (outPos < size) {
            int flags = u8(source, inPos);
            inPos += 1;

            for (int bit = 0; bit < 8; bit++) {
                if (outPos >= size) break;
                if ((flags & (0x80 >> bit)) != 0) {
                    int b0 = u8(source, inPos);
                    int b1 = u8(source, inPos + 1);
                    inPos += 2;

                    int length = (b0 >> 4) + 3;
                    int distance = (((b0 & 0xF) << 8) | b1) + 1;
                    for (int i = 0; i < length; i++) {
                        out[outPos] = out[outPos - distance];
                        outPos += 1;
                    }
                } else {
                    out[outPos] = source[inPos];
                    inPos += 1;
                    outPos += 1;
                }
            }
        }

        return out;
    }

}