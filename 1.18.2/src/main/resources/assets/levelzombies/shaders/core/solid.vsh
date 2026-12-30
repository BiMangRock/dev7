#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 color;
out vec2 spot;
out vec2 edge;
out float height;
out vec3 eye;
flat out int look;

void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * place;
    eye = place.xyz;
    color = Color;
    spot = UV0;
    edge = vec2(UV1) / 1024.0;
    height = float(UV2.y) / 1024.0;
    look = UV2.x;
}
