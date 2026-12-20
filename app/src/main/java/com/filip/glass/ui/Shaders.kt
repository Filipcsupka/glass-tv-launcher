package com.filip.glass.ui

const val ATMOSPHERE_SHADER = """
uniform float2 resolution;
uniform float time;
uniform float weather;
uniform float daylight;
uniform float golden;
uniform float accentMix;
layout(color) uniform half4 toneA;
layout(color) uniform half4 toneB;
layout(color) uniform half4 toneC;
layout(color) uniform half4 accent;

float hash(float2 p) {
    p = fract(p * float2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.03;
        a *= 0.5;
    }
    return v;
}

float glow(float2 p, float2 c, float r) {
    float d = distance(p, c) / r;
    return exp(-d * d);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float aspect = resolution.x / resolution.y;
    float2 p = float2(uv.x * aspect, uv.y);
    float t = time;

    float isCloudy = step(0.5, weather) * step(weather, 1.5);
    float isRain = step(1.5, weather) * step(weather, 2.5) + step(4.5, weather);
    float isSnow = step(2.5, weather) * step(weather, 3.5);
    float isFog = step(3.5, weather) * step(weather, 4.5);
    float isStorm = step(4.5, weather);

    half3 col = half3(0.0);
    float alpha = 0.0;

    half3 lead = mix(toneA.rgb, accent.rgb, accentMix);
    float g1 = glow(p, float2(0.22 * aspect + 0.09 * sin(t * 0.070), 0.18 + 0.07 * cos(t * 0.050)), 0.50);
    float g2 = glow(p, float2(0.82 * aspect + 0.08 * cos(t * 0.060), 0.28 + 0.09 * sin(t * 0.045)), 0.42);
    float g3 = glow(p, float2(0.55 * aspect + 0.12 * sin(t * 0.040 + 1.0), 0.98 + 0.05 * cos(t * 0.080)), 0.55);
    float lightLevel = 0.55 + 0.45 * daylight;
    col += lead * g1 * 0.50 * lightLevel + toneB.rgb * g2 * 0.32 * lightLevel + toneC.rgb * g3 * 0.30;
    alpha += g1 * 0.50 * lightLevel + g2 * 0.32 * lightLevel + g3 * 0.30;

    float clouds = fbm(p * 2.2 + float2(t * 0.018, t * 0.004));
    float cloudAmount = 0.10 + 0.55 * isCloudy + 0.50 * isRain + 0.30 * isSnow + 0.20 * isFog;
    float cloudMask = smoothstep(0.42, 0.86, clouds) * cloudAmount * (1.0 - uv.y * 0.55);
    half3 cloudColor = mix(half3(0.30, 0.33, 0.42), half3(0.82, 0.85, 0.92), daylight);
    col = col * (1.0 - cloudMask) + cloudColor * cloudMask * 0.55;
    alpha = alpha * (1.0 - cloudMask) + cloudMask * 0.55;

    if (isFog > 0.5) {
        float fog = fbm(p * 1.4 + float2(t * 0.025, -t * 0.006));
        float fogMask = isFog * smoothstep(0.30, 0.80, fog) * (0.30 + uv.y * 0.45);
        half3 fogColor = mix(half3(0.45, 0.48, 0.55), half3(0.86, 0.88, 0.92), daylight);
        col = col * (1.0 - fogMask) + fogColor * fogMask * 0.6;
        alpha = alpha * (1.0 - fogMask) + fogMask * 0.6;
    }

    if (isRain > 0.5) {
        float2 rainUv = float2(uv.x + uv.y * 0.10, uv.y);
        float column = floor(rainUv.x * 170.0);
        float speed = 1.4 + hash(float2(column, 1.0)) * 1.3;
        float phase = fract(uv.y * 1.4 - t * speed * 0.55 + hash(float2(column, 2.0)));
        float streak = smoothstep(0.0, 0.015, phase) * (1.0 - smoothstep(0.015, 0.085, phase));
        float lane = 1.0 - smoothstep(0.0, 0.16, abs(fract(rainUv.x * 170.0) - 0.5));
        float rain = streak * lane * step(0.45, hash(float2(column, 3.0))) * isRain * 0.42;
        col += half3(0.78, 0.84, 0.96) * rain;
        alpha += rain;
    }

    if (isSnow > 0.5) {
        float snow = 0.0;
        for (int i = 0; i < 2; i++) {
            float layer = float(i);
            float scale = 12.0 + layer * 9.0;
            float2 sp = float2(p.x * scale + sin(t * 0.6 + uv.y * 7.0 + layer) * 0.35, uv.y * scale - t * (0.55 + layer * 0.35));
            float2 cell = floor(sp);
            float h = hash(cell + layer * 17.0);
            float2 offset = float2(h - 0.5, fract(h * 7.31) - 0.5) * 0.6;
            float d = length(fract(sp) - 0.5 - offset);
            snow += smoothstep(0.09 - layer * 0.025, 0.0, d) * step(0.55, h);
        }
        snow *= isSnow * 0.75;
        col += half3(0.95, 0.96, 1.0) * snow;
        alpha += snow;
    }

    float flash = isStorm * step(0.975, hash(float2(floor(t * 1.7), 9.0))) * (1.0 - fract(t * 1.7)) * 0.30;
    col += half3(0.85, 0.88, 1.0) * flash;
    alpha += flash;

    float warm = golden * smoothstep(0.35, 1.0, uv.y) * 0.22;
    col += half3(1.0, 0.58, 0.28) * warm;
    alpha += warm;

    float night = (1.0 - daylight) * 0.22;
    col = col * (1.0 - night) + half3(0.01, 0.02, 0.07) * night;
    alpha = alpha * (1.0 - night) + night;

    float grain = (hash(fragCoord + fract(t) * 91.7) - 0.5) * 0.05;
    col += half3(grain);
    alpha = clamp(alpha + abs(grain), 0.0, 1.0);
    col = clamp(col, half3(0.0), half3(alpha));
    return half4(col, alpha);
}
"""

const val REFRACTION_SHADER = """
uniform shader content;
uniform float2 size;
uniform float radius;
uniform float depth;

half4 main(float2 p) {
    float2 c = size * 0.5;
    float2 q = abs(p - c) - (c - float2(radius));
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float edge = clamp(1.0 + d / depth, 0.0, 1.0);
    if (edge <= 0.0) {
        return content.eval(p);
    }
    float2 s = sign(p - c);
    float2 n = float2(0.0, 1.0);
    if (q.x > 0.0 && q.y > 0.0) {
        n = normalize(q);
    } else if (q.x > q.y) {
        n = float2(1.0, 0.0);
    }
    n *= s;
    float bend = edge * edge;
    float2 offset = -n * bend * depth * 0.6;
    half4 base = content.eval(p + offset);
    half r = content.eval(p + offset * 1.3).r;
    half b = content.eval(p + offset * 0.7).b;
    half shine = half(pow(edge, 3.0) * 0.18 * max(0.0, -n.y + 0.3));
    return half4(min(r + shine, base.a), min(base.g + shine, base.a), min(b + shine, base.a), base.a);
}
"""
