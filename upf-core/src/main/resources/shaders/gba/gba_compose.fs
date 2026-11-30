#version 460 core

// #include "shaders/gba/commons/gba_memory.glsl"
// #include "shaders/gba/commons/gba_regs.glsl"
// #include "shaders/gba/commons/gba_bg.glsl"
// #include "shaders/gba/commons/gba_window.glsl"
// #include "shaders/gba/commons/gba_blend.glsl"

uniform sampler2D objLayer;

out vec4 color;

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    ivec2 screen = ivec2(at.x, 159 - at.y);

    ivec4 texels[5];
    for (int n = 0; n < 4; n++) texels[n] = bgPixel(n, screen);
    texels[4] = ivec4(round(texelFetch(objLayer, at, 0) * 255.0));

    int mask = windowMask(screen);

    int ids[2] = int[2](-1, -1);
    ivec3 cols[2] = ivec3[2](ivec3(0), ivec3(0));
    bool topSemi = false;
    int found = 0;

    for (int priority = 0; priority < 4; priority++) {
        for (int k = 0; k < 5; k++) {
            int id = (k == 0) ? 4 : k - 1;
            int f = texels[id].a;

            if (found < 2 && (f & 8) != 0 && (f & 3) == priority && (mask & (1 << id)) != 0) {
                ids[found] = id;
                cols[found] = texels[id].rgb;
                if (found == 0) topSemi = (f & 4) != 0;
                found++;
            }
        }
    }

    if (found < 2) {
        ids[found] = 5;
        cols[found] = paletteColor(0, screen.y);
    }

    ivec3 result = applyBlend(cols[0], cols[1], ids[0], ids[1], topSemi, mask, screen.y);
    ivec3 c8 = (result << 3) | (result >> 2);
    color = vec4(vec3(c8) / 255.0, 1.0);
}