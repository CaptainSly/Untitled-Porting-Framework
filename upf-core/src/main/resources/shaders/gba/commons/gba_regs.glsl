uniform usampler2D lineRegs;

int reg(int offset, int line) {
    return int(texelFetch(lineRegs, ivec2(offset >> 1, line), 0).r);
}