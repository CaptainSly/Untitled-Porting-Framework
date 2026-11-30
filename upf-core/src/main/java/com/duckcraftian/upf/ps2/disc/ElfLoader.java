package com.duckcraftian.upf.ps2.disc;

import java.util.Arrays;

import static com.duckcraftian.upf.system.DataTypeHelper.s32LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;

public class ElfLoader {

    public static void load(byte[] ram, byte[] elf) {
        int headerTable = s32LE(elf, 28);
        int headerCount = u16LE(elf, 44);
        for (int i = 0; i < headerCount; i++) {
            int at = headerTable + 32 * i;
            int kind = s32LE(elf, at);
            if (kind == 1) {
                int fileOffset = s32LE(elf, at + 4);
                int address = s32LE(elf, at + 8);
                int size = s32LE(elf, at + 16);
                System.arraycopy(elf, fileOffset, ram, address, size);
            }
        }
    }

}