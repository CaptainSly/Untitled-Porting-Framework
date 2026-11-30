#version 460 core

uniform ivec2 spritePos;
uniform ivec2 spriteSize;

void main() {
    vec2 corner = vec2(gl_VertexID & 1, gl_VertexID >> 1);
    vec2 pixel = vec2(spritePos) + corner * vec2(spriteSize);
    gl_Position = vec4(pixel.x / 120.0 - 1.0, 1.0 - pixel.y / 80.0, 0.0, 1.0);
}