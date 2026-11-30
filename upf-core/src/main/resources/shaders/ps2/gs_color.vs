#version 460 core

layout(location = 0) in ivec2 position;
layout(location = 1) in int rgba;

out vec3 vertColor;

void main() {
    float ndcX = float(position.x) / 5120.0 - 1.0;
    float ndcY = 1.0 - float(position.y) / 3584.0;
    gl_Position = vec4(ndcX, ndcY, 0.0, 1.0);

    int red = rgba & 255;
    int green = (rgba >> 8) & 255;
    int blue = (rgba >> 16) & 255;
    vertColor = vec3(red, green, blue) / 255.0;
}