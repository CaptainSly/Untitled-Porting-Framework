package com.duckcraftian.upf.ps2.gfx;

import com.duckcraftian.upf.ps2.PS2;
import org.tinylog.Logger;

import java.util.Arrays;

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
    private int cycle;
    private int top;
    private int q, qNext, qReadyAt;
    private int p, pNext, pReadyAt;
    private int macFlag;
    private int macNew;
    private int clipFlag;
    private int clipLatest;
    private int resumeSlot;

    private int[] readyAt;
    private int[] microData;
    private int[] vuData;
    private int[] vf;
    private int[] vi;
    private int[] acc;
    private int[] macPipe;
    private int[] clipPipe;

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
        macPipe = new int[4];
        clipPipe = new int[4];

        vi = new int[16];
        vf = new int[128];
        readyAt = new int[128];
        vf[3] = 0x3F800000;

        microSlots = microData.length / 2;
        dataMask = vuData.length / 4 - 1;
    }

    public void tick() {
        cycle += 1;
        int slot = cycle & 3;

        if (macPipe[slot] != -1) {
            macFlag = macPipe[slot];
            macPipe[slot] = -1;
        }

        if (clipPipe[slot] != -1) {
            clipFlag = clipPipe[slot];
            clipPipe[slot] = -1;
        }

        if (cycle == qReadyAt) q = qNext;
        if (cycle == pReadyAt) p = pNext;

    }

    public int run(int startSlot) {
        int pc = startSlot;
        int endIn = -1;
        int executed = 0;
        branchIn = 0;
        cycle = 0;
        qReadyAt = 0;
        pReadyAt = 0;

        Arrays.fill(readyAt, 0);
        Arrays.fill(macPipe, -1);
        Arrays.fill(clipPipe, -1);

        while (pc < microSlots) {

            if (executed > 200000) {
                Logger.error("VU Program never ended with: " + startSlot);
                break;
            }

            int slot = pc;
            int lower = microData[2 * slot];
            int upper = microData[2 * slot + 1];
            pc += 1;
            executed += 1;

            if ((upper & 0x40000000) != 0) endIn = 2;

            boolean loadsI = (upper & 0x80000000) != 0;
            boolean hasLower = !loadsI && lower != VU_LOWER_NOP;

            int up = upperOp(upper);
            int down = -1;
            if (hasLower) down = lowerOp(lower);

            waitUpper(up, upper);

            if (hasLower) waitLower(down, lower);

            int target = 4 * upperTarget(up, upper);
            int[] before = Arrays.copyOfRange(vf, target, target + 4);

            if (up != VU_UPPER_NOP) {
                if (!executeUpper(up, upper)) {
                    if (!warnedUpper[up]) {
                        warnedUpper[up] = true;
                        Logger.error("Unimplemented " + type.name() + " Upper Op: 0x" + Integer.toHexString(up).toUpperCase() + " - Slot: " + slot + ", Word: " + Integer.toHexString(upper).toUpperCase());
                    }
                }
            }

            int[] after = Arrays.copyOfRange(vf, target, target + 4);
            System.arraycopy(before, 0, vf, target, before.length);

            if (loadsI) iReg = lower;
            else if (hasLower) {
                if (!executeLower(down, lower, slot)) {
                    if (!warnedLower[down]) {
                        warnedLower[down] = true;
                        Logger.error("Unimplemented " + type.name() + " Lower Op: 0x" + Integer.toHexString(down).toUpperCase() + " - Slot: " + slot + ", Word: " + Integer.toHexString(lower).toUpperCase());
                    }
                }
            }

            System.arraycopy(after, 0, vf, target, after.length);

            mark(upperTarget(up, upper), (upper >> 21) & 0xF);
            if (hasLower) markLower(down, lower);
            tick();

            if (branchIn > 0) {
                branchIn -= 1;
                if (branchIn == 0) pc = branchTarget;
            }

            if (endIn > 0) {
                endIn -= 1;
                if (endIn == 0) break;
            }
        }

        resumeSlot = pc;

        waitQ();
        waitP();

        for (int i = 0; i < 4; i++) tick();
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

        if (op == OP_CLIP) {
            float w = Math.abs(fromPS2(vf[4 * ft + 3]));
            int bits = 0;
            for (int lane = 0; lane < 3; lane++) {
                float v = fromPS2(vf[4 * fs + lane]);
                if (v > w) bits |= (1 << (lane * 2));
                if (v < -w) bits |= (2 << (lane * 2));
            }

            clipLatest = ((clipLatest << 6) | bits) & 0xFFFFFF;
            clipPipe[cycle & 3] = clipLatest;
            return true;
        }

        macNew = 0;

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

        if (op == OP_ITOF0 || op == OP_ABS) {
            for (int lane = 0; lane < 4; lane++) {
                if ((dest & (8 >> lane)) != 0) {
                    int bits = vf[4 * fs + lane];
                    if (op == OP_ABS) writeVF(ft, lane, bits & 0x7FFFFFFF);
                    else writeVF(ft, lane, toPS2(bits));
                }
            }

            return true;
        }

        int family = op & ~3;
        boolean isOuter = op == OP_OPMULA || op == OP_OPMSUB;
        boolean isBroadcast = family == OP_ADDbc || family == OP_SUBbc || family == OP_MADDbc || family == OP_MSUBbc || family == OP_MAXbc || family == OP_MINIbc || family == OP_MULbc || family == OP_ADDAbc || family == OP_MADDAbc || family == OP_MULAbc;
        boolean isVector = op == OP_ADD || op == OP_SUB || op == OP_MUL || op == OP_MULA || op == OP_MADD || op == OP_MADDA || op == OP_MSUB || isOuter;
        boolean usesQ = op == OP_MULq || op == OP_MADDq || op == OP_ADDq;
        boolean usesI = op == OP_MINIi || op == OP_ADDi || op == OP_ADDAi || op == OP_MADDAi;

        if (!(isBroadcast || isVector || usesQ || usesI)) return false;

        boolean isAdd = (family == OP_ADDbc || family == OP_ADDAbc) || (op == OP_ADD || op == OP_ADDq || op == OP_ADDi || op == OP_ADDAi);
        boolean isSub = family == OP_SUBbc || op == OP_SUB;
        boolean isMul = (family == OP_MULbc || family == OP_MULAbc) || (op == OP_MUL || op == OP_MULq || op == OP_MULA || op == OP_OPMULA);
        boolean isMax = family == OP_MAXbc;

        // Millimeter peter club. REPRESENT!
        boolean isMini = family == OP_MINIbc || op == OP_MINIi;

        // U Mad Bro?
        boolean isMadd = (family == OP_MADDbc || family == OP_MADDAbc) || (op == OP_MADD || op == OP_MADDq || op == OP_MADDA || op == OP_MADDAi);

        boolean toAcc = (family == OP_ADDAbc || family == OP_MADDAbc || family == OP_MULAbc) || (op == OP_MULA || op == OP_MADDA || op == OP_ADDAi || op == OP_MADDAi || op == OP_OPMULA);

        int shared = 0;
        if (isBroadcast) shared = vf[4 * ft + bc];
        else if (usesQ) shared = q;
        else if (usesI) shared = iReg;

        int[] sourceA = Arrays.copyOfRange(vf, 4 * fs, 4 * fs + 4);
        int[] sourceB = Arrays.copyOfRange(vf, 4 * ft, 4 * ft + 4);

        for (int lane = 0; lane < 4; lane++) {
            if ((dest & (8 >> lane)) != 0) {
                int aBits = sourceA[lane];
                int bBits = shared;
                if (isVector) bBits = sourceB[lane];

                if (isOuter) {
                    aBits = sourceA[(lane + 1) % 3];
                    bBits = sourceB[(lane + 2) % 3];
                }

                int result = 0;
                if (isMax || isMini) {
                    int aKey = orderKey(aBits);
                    int bKey = orderKey(bBits);
                    boolean pickA = aKey > bKey;
                    if (isMini) pickA = aKey < bKey;

                    int chosen = bBits;
                    if (pickA) chosen = aBits;
                    result = chosen;
                } else {
                    float a = fromPS2(aBits);
                    float b = fromPS2(bBits);

                    if (isAdd) {
                        result = fmac(a + (double) b, lane);
                    } else if (isSub) {
                        result = fmac(a - (double) b, lane);
                    } else {
                        double product = a * (double) b;
                        if (isMul) result = fmac(product, lane);
                        else {
                            float rounded = fromPS2(toPS2(product));
                            double total = fromPS2(acc[lane]);
                            if (isMadd/* U still mad bro? */) result = fmac(total + (double) rounded, lane);
                            else result = fmac(total - (double) rounded, lane);
                        }
                    }
                }

                if (toAcc) acc[lane] = result;
                else writeVF(fd, lane, result);
            }
        }

        if (!(isMax || isMini)) macPipe[cycle & 3] = macNew;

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
                    qNext = sign | 0x7F7FFFFF;
                } else {
                    double quotient = top / (double) bottom;
                    qNext = toPS2(quotient);
                }

                qReadyAt = cycle + 7;
            }
            case OP_ISW -> {
                int quad = (vi[is] + signed11(word)) & dataMask;
                for (int lane = 0; lane < 4; lane++) {
                    if ((dest & (8 >> lane)) != 0) vuData[4 * quad + lane] = vi[it];
                }
            }
            case OP_FMAND -> setVI(it, macFlag & vi[is]);
            case OP_FCGET -> setVI(it, clipFlag & 0xFFF);
            case OP_FCAND -> setVI(1, ((clipFlag & (word & 0xFFFFFF)) != 0) ? 1 : 0);
            case OP_FCSET -> {
                clipLatest = word & 0xFFFFFF;
                clipPipe[cycle & 3] = clipLatest;
            }
            case OP_ERSADD -> {
                float x = fromPS2(vf[4 * fs]);
                float y = fromPS2(vf[4 * fs + 1]);
                float z = fromPS2(vf[4 * fs + 2]);
                double sum = x * (double) x + y * (double) y + z * (double) z;
                if (sum != 0) sum = 1.0 / sum;
                pNext = toPS2(sum);
                pReadyAt = cycle + 18;
            }
            case OP_ERCPR -> {
                int lane = (word >> 21) & 3;
                double value = fromPS2(vf[4 * fs + lane]);
                if (value != 0) value = 1.0 / value;
                pNext = toPS2(value);
                pReadyAt = cycle + 12;
            }
            case OP_MFP -> {
                for (int lane = 0; lane < 4; lane++) if ((dest & (8 >> lane)) != 0) writeVF(ft, lane, p);
            }
            case OP_WAITP, OP_WAITQ -> {
            }
            case OP_ISUBIU -> {
                int imm = (dest << 11) | (word & 0x7FF);
                setVI(it, vi[is] - imm);
            }
            case OP_IAND -> setVI(id, vi[is] & vi[it]);
            case OP_IOR -> setVI(id, vi[is] | vi[it]);
            case OP_IBEQ -> {
                if (vi[is] == vi[it]) takeBranch(slot, word);
            }
            case OP_IBGTZ -> {
                if (signed16(vi[is]) > 0) takeBranch(slot, word);
            }
            case OP_IBLEZ -> {
                if (signed16(vi[is]) <= 0) takeBranch(slot, word);
            }
            case OP_IBGEZ -> {
                if (signed16(vi[is]) >= 0) takeBranch(slot, word);
            }
            case OP_BAL -> {
                setVI(it, slot + 2);
                takeBranch(slot, word);
            }
            case OP_JALR -> {
                int target = vi[is] & (microSlots - 1);
                setVI(it, slot + 2);
                branchTarget = target;
                branchIn = 2;
            }
            case OP_MOVE -> {
                for (int lane = 0; lane < 4; lane++) {
                    if ((dest & (8 >> lane)) != 0) writeVF(ft, lane, vf[4 * fs + lane]);
                }
            }
            case OP_MR32 -> {
                int[] source = Arrays.copyOfRange(vf, 4 * fs, 4 * fs + 4);
                for (int lane = 0; lane < 4; lane++) {
                    if ((dest & (8 >> lane)) != 0) writeVF(ft, lane, source[(lane + 1) % 4]);
                }
            }
            case OP_MTIR -> {
                int lane = (word >> 21) & 3;
                setVI(it, vf[4 * fs + lane]);
            }
            case OP_ILWR -> {
                int quad = vi[is] & dataMask;
                int lane = 0;

                if ((dest & 4) != 0) lane = 1;
                else if ((dest & 2) != 0) lane = 2;
                else if ((dest & 1) != 0) lane = 3;

                setVI(it, vuData[4 * quad + lane]);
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
                PS2.GIF0.processPacket(vuData, vi[is] & 0x3FF, dataMask);
            }
            default -> {
                return false;
            }
        }

        return true;
    }

    private int fmac(double exact, int lane) {
        int result = toPS2(exact);
        int bit = 8 >> lane;
        boolean isZero = (result & 0x7FFFFFFF) == 0;
        if (isZero) macNew |= bit;
        if (result < 0) macNew |= (bit << 4);
        if (isZero && exact != 0) macNew |= (bit << 8);
        if (Math.abs(exact) > Float.MAX_VALUE) macNew |= (bit << 12);

        return result;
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

    private int upperTarget(int op, int word) {
        if (op < 0x40) return (word >> 6) & 0x1F;
        if ((op >= 0x50 && op <= 0x57) || op == 0x5D) return (word >> 16) & 0x1F;
        return 0;
    }

    public int getResumeSlot() {
        return resumeSlot;
    }

    private void waitFor(int reg, int mask) {
        if (reg == 0) return;
        for (int lane = 0; lane < 4; lane++) {
            if ((mask & (8 >> lane)) != 0) {
                while (cycle < readyAt[4 * reg + lane]) tick();
            }
        }
    }

    private void waitQ() {
        while (cycle < qReadyAt) tick();
    }

    private void waitP() {
        while (cycle < pReadyAt) tick();
    }

    private void mark(int reg, int mask) {
        if (reg == 0) return;
        for (int lane = 0; lane < 4; lane++) {
            if ((mask & (8 >> lane)) != 0) readyAt[4 * reg + lane] = cycle + 4;
        }
    }

    private void waitUpper(int up, int word) {
        if (up == VU_UPPER_NOP) return;
        int dest = (word >> 21) & 0xF;
        int ft = (word >> 16) & 0x1F;
        waitFor((word >> 11) & 0x1F, dest);

        boolean isBc = up < 0x1C || (up >= 0x40 && up <= 0x4F) || (up >= 0x58 && up <= 0x5B);
        boolean isVec = (up >= 0x28 && up <= 0x2F) || (up >= 0x68 && up <= 0x6E);

        if (up == OP_CLIP) waitFor(ft, 1);
        else if (isBc) waitFor(ft, 8 >> (up & 3));
        else if (isVec) waitFor(ft, dest);
    }

    private void waitLower(int down, int word) {
        int fs = (word >> 11) & 0x1F;
        int ft = (word >> 16) & 0x1F;
        if (down == 0x01 || down == 0xF5 || down == 0xF7) waitFor(fs, (word >> 21) & 0xF);
        else if (down == 0xF0 || down == 0xF1) waitFor(fs, 0xF);
        else if (down == 0xF8 || down == 0xFC) {
            waitFor(fs, 8 >> ((word >> 21) & 3));
            if (down == 0xF8) waitFor(ft, 8 >> ((word >> 23) & 3));
        }

        if (down == OP_DIV || down == OP_WAITQ) waitQ();
        if (down == OP_ERSADD || down == OP_ERCPR || down == OP_WAITP) waitP();
        if (down == OP_ERSADD) waitFor(fs, 0xE);
        if (down == OP_ERCPR) waitFor(fs, 8 >> ((word >> 21) & 3));
    }

    private void takeBranch(int slot, int word) {
        branchTarget = (slot + 1 + signed11(word)) & (microSlots - 1);
        branchIn = 2;
    }

    private void markLower(int down, int word) {
        if (down == 0x00 || down == 0xF4 || down == 0xF6 || down == 0xF0 || down == 0xF1 || down == 0xFD || down == 0x124) {
            mark((word >> 16) & 0x1F, (word >> 21) & 0xF);
        }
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