#version 460 core

layout(location = 0) in ivec2 position;
layout(location = 1) in int rgba;
layout(location = 2) in int depth;

out vec3 vertColor;

void main() {
    float ndcX = float(position.x) / 5120.0 - 1.0;
    float ndcY = 1.0 - float(position.y) / 1792.0;
    float ndcZ = float(depth) / 16777215.0 * 2.0 - 1.0;
    gl_Position = vec4(ndcX, ndcY, ndcZ, 1.0);

    int red = rgba & 255;
    int green = (rgba >> 8) & 255;
    int blue = (rgba >> 16) & 255;
    int triangle = gl_VertexID / 3;
    vertColor = fract(vec3(triangle) * vec3(0.137, 0.269, 0.421));
}