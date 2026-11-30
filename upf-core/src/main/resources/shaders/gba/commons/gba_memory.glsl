uniform usampler2D palette;
uniform usampler2D vram;

uint vramByte(int address) {
    return texelFetch(vram, ivec2(address & 255, address >> 8), 0).r;
}

ivec3 paletteColor(int index, int line) {
    int word = int(texelFetch(palette, ivec2(index, line), 0).r);
    return ivec3(word & 31, (word >> 5) & 31, (word >> 10) & 31);
}