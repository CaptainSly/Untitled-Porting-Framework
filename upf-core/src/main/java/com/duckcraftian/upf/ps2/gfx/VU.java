package com.duckcraftian.upf.ps2.gfx;

import com.duckcraftian.upf.ps2.PS2;
import org.tinylog.Logger;

import static com.duckcraftian.upf.ps2.PS2.*;

public class VU {

    public enum VUType {
        VU0, VU1;
    }

    private VUType type;

    private int microSlots;
    private int dataMask;
    private int iReg;
    private int branchTarget;
    private int branchIn;
    private int top;
    private int q;

    private int[] microData;
    private int[] vuData;
    private int[] vf;
    private int[] vi;
    private int[] acc;

    private boolean[] warnedUpper = new boolean[192];
    private boolean[] warnedLower = new boolean[320];

    public VU(VUType type) {
        this.type = type;

        switch (type) {
            case VU0 -> {
                microData = new int[1024];
                vuData = new int[1024];
            }
            case VU1 -> {
                microData = new int[4096];
                vuData = new int[4096];
            }
        }

        acc = new int[4];
        vi = new int[16];
        vf = new int[128];
        vf[3] = 0x3F800000;

        microSlots = microData.length / 2;
        dataMask = vuData.length / 4 - 1;
    }

    public int run(int startSlot) {
        int pc = startSlot;
        int endIn = -1;
        int executed = 0;
        branchIn = 0;

        while (pc < microSlots) {
            int slot = pc;
            int lower = microData[2 * slot];
            int upper = microData[2 * slot + 1];
            pc += 1;
            executed += 1;

            if ((upper & 0x40000000) != 0) endIn = 2;

            boolean loadsI = (upper & 0x80000000) != 0;
            boolean hasLower = !loadsI && lower != VU_LOWER_NOP;
            int down = -1;
            if (hasLower) down = lowerOp(lower);
            boolean storeFirst = down == OP_SQ || down == OP_SQI;
            if (storeFirst) executeLower(down, lower, slot);

            int up = upperOp(upper);
            if (up != VU_UPPER_NOP) {
                if (!executeUpper(up, upper)) {
                    if (!warnedUpper[up]) {
                        warnedUpper[up] = true;
                        Logger.error("Unimplemented " + type.name() + " Upper Op: 0x" + Integer.toHexString(up).toUpperCase() + " - Slot: " + slot + ", Word: " + Integer.toHexString(upper).toUpperCase());
                    }
                }
            }

            if (loadsI) iReg = lower;
            else if (hasLower && !storeFirst) {
                if (!executeLower(down, lower, slot)) {
                    if (!warnedLower[down]) {
                        warnedLower[down] = true;
                        Logger.error("Unimplemented " + type.name() + " Lower Op: 0x" + Integer.toHexString(down).toUpperCase() + " - Slot: " + slot + ", word: " + Integer.toHexString(lower).toUpperCase());
                    }
                }
            }

            if (branchIn > 0) {
                branchIn -= 1;
                if (branchIn == 0) pc = branchTarget;
            }

            if (endIn > 0) {
                endIn -= 1;
                if (endIn == 0) break;
            }

        }

        return executed;
    }

    public float fromPS2(int bits) {
        int exponent = (bits >> 23) & 0xFF;
        if (exponent == 0) return Float.intBitsToFloat(bits & 0x80000000);
        if (exponent == 255) return Float.intBitsToFloat((bits & 0x80000000) | 0x7F7FFFFF);
        return Float.intBitsToFloat(bits);
    }

    public int toPS2(double exact) {
        float result = (float) exact;
        if (Math.abs(result) > Math.abs(exact)) result = (float) Math.nextAfter(result, 0.0);
        int bits = Float.floatToIntBits(result);
        if (((bits >> 23) & 0xFF) == 0) bits &= 0x80000000;
        return bits;
    }

    public void writeVF(int reg, int lane, int bits) {
        if (reg != 0) vf[4 * reg + lane] = bits;
    }

    public int orderKey(int bits) {
        int key = bits;
        if (bits < 0) key = bits ^ 0x7FFFFFFF;
        return key;
    }

    public void setVI(int reg, int value) {
        if (reg != 0) vi[reg] = value & 0xFFFF;
    }

    public void setVF(int reg, float x, float y, float z, float w) {
        if (reg != 0) {
            int at = 4 * reg;
            vf[at] = Float.floatToIntBits(x);
            vf[at + 1] = Float.floatToIntBits(y);
            vf[at + 2] = Float.floatToIntBits(z);
            vf[at + 3] = Float.floatToIntBits(w);
        }
    }

    public float getVF(int reg, int lane) {
        return fromPS2(vf[4 * reg + lane]);
    }

    private void loadQuad(int reg, int quad, int dest) {
        if (reg != 0) {
            for (int lane = 0; lane < 4; lane++) {
                if ((dest & (8 >> lane)) != 0) vf[4 * reg + lane] = vuData[4 * quad + lane];
            }
        }
    }

    private void storeQuad(int reg, int quad, int dest) {
        for (int lane = 0; lane < 4; lane++) {
            if ((dest & (8 >> lane)) != 0) vuData[4 * quad + lane] = vf[4 * reg + lane];
        }
    }

    private boolean executeUpper(int op, int word) {
        int dest = (word >> 21) & 0xF;
        int ft = (word >> 16) & 0x1F;
        int fs = (word >> 11) & 0x1F;
        int fd = (word >> 6) & 0x1F;
        int bc = word & 3;

        if (op == OP_CLIP) return true;

        if (op == OP_FTOI0 || op == OP_FTOI4) {
            float scale = 1.0f;
            if (op == OP_FTOI4) scale = 16.0f;

            for (int lane = 0; lane < 4; lane++) {
                if ((dest & (8 >> lane)) != 0) {
                    float value = fromPS2(vf[4 * fs + lane]);
                    double scaled = value * (double) scale;
                    int whole = (int) scaled;
                    writeVF(ft, lane, whole);
                }
            }

            return true;
        }

        boolean isVector = op == OP_SUB || op == OP_MUL || op == OP_MULA || op == OP_MADD;
        boolean isBroadcast = op == OP_MULAx || op == OP_MULAz || op == OP_MADDAy || op == OP_MADDAz || op == OP_MADDz || op == OP_MADDw || op == OP_MAXx;
        boolean usesQ = op == OP_MULq || op == OP_MADDq;
        boolean usesI = op == OP_MINIi;

        if (!isVector && !isBroadcast && !usesQ && !usesI) return false;

        int shared = 0;

        if (isBroadcast) shared = vf[4 * ft + bc];
        else if (usesQ) shared = q;
        else if (usesI) shared = iReg;

        for (int lane = 0; lane < 4; lane++) {
            if ((dest & (8 >> lane)) != 0) {
                int aBits = vf[4 * fs + lane];
                int bBits = shared;
                if (isVector) bBits = vf[4 * ft + lane];

                if (op == OP_MAXx || op == OP_MINIi) {
                    int aKey = orderKey(aBits);
                    int bKey = orderKey(bBits);
                    boolean pickA = aKey > bKey;
                    if (op == OP_MINIi) pickA = aKey < bKey;

                    int chosen = bBits;
                    if (pickA) chosen = aBits;
                    writeVF(fd, lane, chosen);
                } else {
                    float a = fromPS2(aBits);
                    float b = fromPS2(bBits);

                    if (op == OP_SUB) {
                        double difference = a - (double) b;
                        writeVF(fd, lane, toPS2(difference));
                    } else {
                        double product = a * (double) b;
                        if (op == OP_MUL || op == OP_MULq) writeVF(fd, lane, toPS2(product));
                        else if (op == OP_MULA || op == OP_MULAx || op == OP_MULAz) acc[lane] = toPS2(product);
                        else {
                            float rounded = fromPS2(toPS2(product));
                            double sum = fromPS2(acc[lane]) + (double) rounded;
                            if (op == OP_MADDAy || op == OP_MADDAz) acc[lane] = toPS2(sum);
                            else writeVF(fd, lane, toPS2(sum));
                        }
                    }
                }
            }
        }

        return true;
    }

    public boolean executeLower(int op, int word, int slot) {
        int dest = (word >> 21) & 0xF;
        int it = (word >> 16) & 0xF;
        int is = (word >> 11) & 0xF;
        int id = (word >> 6) & 0xF;
        int ft = (word >> 16) & 0x1F;
        int fs = (word >> 11) & 0x1F;

        switch (op) {
            case OP_IADDIU -> {
                int imm = (dest << 11) | (word & 0x7FF);
                setVI(it, vi[is] + imm);
            }
            case OP_IADDI -> setVI(it, vi[is] + signed5((word >> 6) & 0x1F));
            case OP_IADD -> setVI(id, vi[is] + vi[it]);
            case OP_ISUB -> setVI(id, vi[is] - vi[it]);
            case OP_ILW -> {
                int quad = (vi[is] + signed11(word)) & dataMask;
                int lane = 0;

                if ((dest & 4) != 0) lane = 1;
                else if ((dest & 2) != 0) lane = 2;
                else if ((dest & 1) != 0) lane = 3;

                setVI(it, vuData[4 * quad + lane]);
            }
            case OP_LQ -> {
                int quad = (vi[is] + signed11(word)) & dataMask;
                loadQuad(ft, quad, dest);
            }
            case OP_LQI -> {
                int quad = vi[is] & dataMask;
                loadQuad(ft, quad, dest);
                setVI(is, vi[is] + 1);
            }
            case OP_SQI -> {
                int quad = vi[it] & dataMask;
                storeQuad(fs, quad, dest);
                setVI(it, vi[it] + 1);
            }
            case OP_DIV -> {
                int topLane = (word >> 21) & 3;
                int bottomLane = (word >> 23) & 3;

                int topBits = vf[4 * fs + topLane];
                int bottomBits = vf[4 * ft + bottomLane];

                float top = fromPS2(topBits);
                float bottom = fromPS2(bottomBits);

                if (bottom == 0) {
                    int sign = (topBits ^ bottomBits) & 0x80000000;
                    q = sign | 0x7F7FFFFF;
                } else {
                    double quotient = top / (double) bottom;
                    q = toPS2(quotient);
                }
            }
            case OP_ISW -> {
                int quad = (vi[is] + signed11(word)) & dataMask;
                for (int lane = 0; lane < 4; lane++) {
                    if ((dest & (8 >> lane)) != 0) vuData[4 * quad + lane] = vi[it];
                }
            }
            case OP_MFIR -> {
                int extended = signed16(vi[is]);
                for (int lane = 0; lane < 4; lane++) {
                    if ((dest & (8 >> lane)) != 0) writeVF(ft, lane, extended);
                }
            }
            case OP_SQ -> {
                int quad = (vi[it] + signed11(word)) & dataMask;
                storeQuad(fs, quad, dest);
            }
            case OP_B -> {
                branchTarget = (slot + 1 + signed11(word)) & (microSlots - 1);
                branchIn = 2;
            }
            case OP_IBNE -> {
                if (vi[is] != vi[it]) {
                    branchTarget = (slot + 1 + signed11(word)) & (microSlots - 1);
                    branchIn = 2;
                }
            }
            case OP_IBLTZ -> {
                if (signed16(vi[is]) < 0) {
                    branchTarget = (slot + 1 + signed11(word)) & (microSlots - 1);
                    branchIn = 2;
                }
            }
            case OP_JR -> {
                branchTarget = vi[is] & (microSlots - 1);
                branchIn = 2;
            }
            case OP_XTOP -> setVI(it, top);
            case OP_XGKICK -> {
                Logger.debug("XGKICK - address: 0x" + Integer.toHexString(vi[is] & 0x3FF));
                PS2.GIF0.processPacket(vuData, vi[is] & 0x3FF, dataMask);
            }
            default -> {
                return false;
            }
        }

        return true;
    }

    public int signed16(int value) {
        if ((value & 0x8000) != 0) value -= 0x10000;
        return value;
    }

    public int signed11(int word) {
        int value = word & 0x7FF;
        if ((value & 0x400) != 0) value -= 0x800;
        return value;
    }

    public int signed5(int value) {
        if ((value & 0x10) != 0) value -= 0x20;
        return value;
    }

    private int upperOp(int word) {
        int low = word & 0x3F;
        if (low < 0x3C) return low;

        return 0x40 + ((word >> 6) & 0x1F) * 4 + (word & 3);
    }

    private int lowerOp(int word) {
        int top = word >>> 25;
        if (top != 0x40) return top;

        int low = word & 0x3F;
        if (low < 0x3C) return 0x80 + low;

        return 0xC0 + ((word >> 6) & 0x1F) * 4 + (word & 3);
    }

    public void setTop(int tops) {
        top = tops;
    }

    public int getTop() {
        return top;
    }

    public int getDataMask() {
        return dataMask;
    }

    public int[] getVuData() {
        return vuData;
    }

    public int[] getMicroData() {
        return microData;
    }
}