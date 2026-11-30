#version 460 core

// #include "shaders/gba/commons/gba_memory.glsl"

uniform ivec2 spritePos;
uniform ivec2 spriteSize;
uniform int firstTile;
uniform int paletteBank;
uniform bool hflip;
uniform bool vflip;
uniform bool map1d;
uniform int flags;

out vec4 color;

void main() {
    ivec2 screen = ivec2(int(gl_FragCoord.x), 159 - int(gl_FragCoord.y));
    ivec2 p = screen - spritePos;
    if (hflip) p.x = spriteSize.x - 1 - p.x;
    if (vflip) p.y = spriteSize.y - 1 - p.y;

    int rowStep = map1d ? (spriteSize.x >> 3) : 32;
    int tile = (firstTile + (p.y >> 3) * rowStep + (p.x >> 3)) & 1023;

    uint pair = vramByte(0x10000 + tile * 32 + (p.y & 7) * 4 + ((p.x & 7) >> 1));

    uint index = (p.x & 1) == 0 ? (pair & 0xFu) : (pair >> 4);
    if (index == 0u) discard;

    ivec3 c5 = paletteColor(256 + paletteBank * 16 + int(index), screen.y);
    color = vec4(vec3(c5), float(flags)) / 255.0;
}