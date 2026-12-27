#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec4 color;
out vec2 spot;
out vec3 eye;

void main() {
    vec4 place = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * place;
    eye = place.xyz;
    color = Color;
    spot = UV0;
}
