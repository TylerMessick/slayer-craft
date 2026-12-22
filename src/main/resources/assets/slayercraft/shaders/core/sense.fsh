#version 150

uniform sampler2D Sampler0;
uniform float Amount;

in vec2 uv;

out vec4 fragColor;

// All color leaves the world and most of the light goes with it; what little is left at night is lifted, so shapes can still be read.
void main() {
    vec3 c = texture(Sampler0, uv).rgb;
    float l = dot(c, vec3(0.30, 0.59, 0.11));
    float g = pow(l, 0.82);
    g = mix(g, smoothstep(0.04, 0.96, g), 0.55) * 0.46 + 0.012;
    vec2 v = uv - 0.5;
    g *= 1.0 - smoothstep(0.18, 0.62, dot(v, v) * 1.6) * 0.75;
    fragColor = vec4(mix(c, vec3(g), Amount), 1.0);
}
