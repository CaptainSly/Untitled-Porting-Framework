#version 460 core

in vec2 fragUV;

uniform sampler2D screen;

out vec4 color;

void main() {
    vec3 rgb = texture(screen, fragUV).rgb;
    color = vec4(rgb, 1.0);
}