#version 330 core

// Final upsample of the half-resolution blur fused with the mask composite.
//   u_Texture : the live scene (unit 15)
//   u_Mask    : coverage in the alpha channel, 0 = keep scene, 1 = fully blurred
//   u_Blurred : half-resolution Dual Kawase result (fresh or cached snapshot)
// Pixels outside the mask return the scene untouched, like the gaussian pass.

in vec2 v_TexCoord;

uniform sampler2D u_Texture;
uniform sampler2D u_Mask;
uniform sampler2D u_Blurred;
uniform vec2 u_BlurTexel;
uniform float u_Offset;
uniform float u_Amount;

out vec4 color;

vec4 kawaseUpsample(vec2 uv) {
    vec2 h = u_BlurTexel * (0.5 * u_Offset);

    vec4 sum = texture(u_Blurred, uv + vec2(-h.x * 2.0, 0.0));
    sum += texture(u_Blurred, uv + vec2(-h.x,  h.y)) * 2.0;
    sum += texture(u_Blurred, uv + vec2(0.0,  h.y * 2.0));
    sum += texture(u_Blurred, uv + vec2( h.x,  h.y)) * 2.0;
    sum += texture(u_Blurred, uv + vec2( h.x * 2.0, 0.0));
    sum += texture(u_Blurred, uv + vec2( h.x, -h.y)) * 2.0;
    sum += texture(u_Blurred, uv + vec2(0.0, -h.y * 2.0));
    sum += texture(u_Blurred, uv + vec2(-h.x, -h.y)) * 2.0;

    return sum * (1.0 / 12.0);
}

void main() {
    vec4 scene = texture(u_Texture, v_TexCoord);
    float weight = clamp(texture(u_Mask, v_TexCoord).a * u_Amount, 0.0, 1.0);
    if (weight <= 0.0) {
        color = scene;
        return;
    }
    color = mix(scene, kawaseUpsample(v_TexCoord), weight);
}
