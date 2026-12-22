#version 150

uniform sampler2D Sampler0;
uniform float Amount;
uniform float Time;
uniform float Aspect;

in vec2 uv;

out vec4 fragColor;

float hash(float n) { return fract(sin(n * 127.1) * 43758.5453); }

// The middle is left alone. Toward the edges the picture is pulled outward, waves a little, and smears along the line it is rushing past on.
void main() {
    vec2 v = uv - 0.5;
    vec2 w = vec2(v.x * mix(1.0, Aspect, 0.55), v.y);
    float r = length(w);
    float k = smoothstep(0.13, 0.72, r) * Amount;
    if (k < 0.004) {
        fragColor = vec4(texture(Sampler0, uv).rgb, 1.0);
        return;
    }
    float ang = atan(w.y, w.x);
    float wave = sin(r * 19.0 - Time * 15.0) * 0.012 + sin(ang * 5.0 + Time * 6.0) * 0.008;
    float pull = 1.0 - k * (0.20 + wave);
    float smear = 0.115 * k;
    float jitter = hash(dot(gl_FragCoord.xy, vec2(0.067, 0.131))) / 7.0;
    vec3 sum = vec3(0.0);
    float weight = 0.0;
    for (int i = 0; i < 7; i++) {
        float t = float(i) / 7.0 + jitter;
        float g = 1.0 - t * 0.7;
        sum += texture(Sampler0, 0.5 + v * (pull - smear * t)).rgb * g;
        weight += g;
    }
    vec3 c = sum / weight;
    // red and blue come apart by a hair
    float split = 0.010 * k;
    c.r = mix(c.r, texture(Sampler0, 0.5 + v * (pull - split)).r, 0.18);
    c.b = mix(c.b, texture(Sampler0, 0.5 + v * min(1.0, pull + split)).b, 0.18);
    // air, in thin lines, each with its own pace
    float cell = ang * 26.0;
    float id = floor(cell);
    float line = 1.0 - smoothstep(0.0, 0.16 + 0.22 * hash(id + 3.0), abs(fract(cell) - 0.5));
    float run = fract(hash(id) + Time * (1.6 + 1.8 * hash(id + 9.0)) - r * 0.9);
    float air = line * step(0.55, hash(id + floor(Time * 2.3 + hash(id)) * 17.0)) * smoothstep(0.62, 0.95, run) * smoothstep(0.30, 0.62, r);
    c = mix(c, vec3(1.0), air * 0.34 * Amount);
    c *= 1.0 - 0.22 * k * smoothstep(0.35, 0.85, r);
    fragColor = vec4(c, 1.0);
}
