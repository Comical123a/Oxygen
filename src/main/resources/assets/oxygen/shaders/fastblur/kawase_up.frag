#version 330 core

// Dual Kawase upsample (Bjorge, SIGGRAPH 2015).
// Writes to a target twice the size of u_Texture. Eight taps: four on the axes
// at one source texel, four on the diagonals at half a source texel (double
// weighted). Weights sum to 12.

in vec2 v_TexCoord;

uniform sampler2D u_Texture;
uniform vec2 u_InputTexel;
uniform float u_Offset;

out vec4 color;

void main() {
    vec2 h = u_InputTexel * (0.5 * u_Offset);

    vec4 sum = texture(u_Texture, v_TexCoord + vec2(-h.x * 2.0, 0.0));
    sum += texture(u_Texture, v_TexCoord + vec2(-h.x,  h.y)) * 2.0;
    sum += texture(u_Texture, v_TexCoord + vec2(0.0,  h.y * 2.0));
    sum += texture(u_Texture, v_TexCoord + vec2( h.x,  h.y)) * 2.0;
    sum += texture(u_Texture, v_TexCoord + vec2( h.x * 2.0, 0.0));
    sum += texture(u_Texture, v_TexCoord + vec2( h.x, -h.y)) * 2.0;
    sum += texture(u_Texture, v_TexCoord + vec2(0.0, -h.y * 2.0));
    sum += texture(u_Texture, v_TexCoord + vec2(-h.x, -h.y)) * 2.0;

    color = sum * (1.0 / 12.0);
}
