#version 330 core

// Dual Kawase downsample (Bjorge, SIGGRAPH 2015).
// Writes to a target half the size of u_Texture. The centre tap lands on the
// junction of four source texels, so it is already a 2x2 box filter; the four
// diagonal taps sit one source texel (scaled by u_Offset) away from it.

in vec2 v_TexCoord;

uniform sampler2D u_Texture;
uniform vec2 u_InputTexel;
uniform float u_Offset;

out vec4 color;

void main() {
    vec2 o = u_InputTexel * u_Offset;

    vec4 sum = texture(u_Texture, v_TexCoord) * 4.0;
    sum += texture(u_Texture, v_TexCoord + vec2(-o.x, -o.y));
    sum += texture(u_Texture, v_TexCoord + vec2( o.x, -o.y));
    sum += texture(u_Texture, v_TexCoord + vec2(-o.x,  o.y));
    sum += texture(u_Texture, v_TexCoord + vec2( o.x,  o.y));

    color = sum * 0.125;
}
