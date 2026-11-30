package com.duckcraftian.upf.ps2;

import org.tinylog.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import static com.duckcraftian.upf.ps2.PS2.*;
import static com.duckcraftian.upf.system.DataTypeHelper.s32LE;

public class DMAChain {

    public void appendBytes(ByteArrayOutputStream out, byte[] memory, int from, int count) throws IOException {
        out.write(Arrays.copyOfRange(memory, from, from + count));
    }

    public byte[] gather(byte[] memory, int startAddress) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int[] stack = new int[2];
        int depth = 0;
        int at = startAddress & ADDRESS_MASK;
        int tagCount = 0;
        boolean done = false;

        while (!done) {
            if (at + 16 > memory.length) {
                Logger.error("DMA Tag Outside memory: 0x" + Integer.toHexString(at).toUpperCase());
                break;
            }

            if (tagCount >= MAX_TAGS) {
                Logger.error("DMA Chain too long - start: 0x" + Integer.toHexString(startAddress).toUpperCase());
                break;
            }

            int word0 = s32LE(memory, at);
            int word1 = s32LE(memory, at + 4);
            int quadWord = word0 & 0xFFFF;
            int id = (word0 >> 28) & 7;
            int address = word1 & ADDRESS_MASK;
            int dataBytes = quadWord * 16;
            tagCount += 1;

            boolean isReference = id == DMA_REFE || id == DMA_REF || id == DMA_REFS;
            boolean usesAddress = isReference || id == DMA_NEXT || id == DMA_CALL;

            if (usesAddress && (word1 & 0x80000000) != 0) {
                Logger.error("Unimplemented DMA Scratchpad Address - tag: 0x" + Integer.toHexString(at).toUpperCase());
                break;
            }

            int dataAt = at + 16;
            if (isReference) dataAt = address;

            if (dataAt + dataBytes > memory.length) {
                Logger.error("DMA data outside memory - tag: 0x" + Integer.toHexString(at).toUpperCase());
                break;
            }

            appendBytes(out, memory, at + 8, 8);
            appendBytes(out, memory, dataAt, dataBytes);

            int afterData = at + 16 + dataBytes;

            boolean breakout = false;

            switch (id) {
                case DMA_REFE, DMA_END -> done = true;
                case DMA_REF, DMA_REFS -> at += 16;
                case DMA_CNT -> at = afterData;
                case DMA_NEXT -> at = address;
                case DMA_CALL -> {
                    if (depth == 2) {
                        Logger.error("DMA Call stack full - tag: 0x" + Integer.toHexString(at).toUpperCase());
                        breakout = true;
                        break;
                    }
                    stack[depth] = afterData;
                    depth += 1;
                    at = address;
                }
                default -> {
                    if (depth == 0) done = true;
                    else {
                        depth -= 1;
                        at = stack[depth];
                    }
                }
            }

            if (breakout) break;
        }

        Logger.debug("DMA Chain 0x" + Integer.toHexString(startAddress) + " - tags: " + tagCount + ", bytes: " + out.size());
        return out.toByteArray();
    }

}