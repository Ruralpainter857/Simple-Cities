#version 150

in vec2 uv;
in float cornerRadius;

uniform vec4 ColorModulator;

out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

vec3 hsv2rgb(float h, float s, float v) {
    vec3 k = vec3(1.0, 2.0 / 3.0, 1.0 / 3.0);
    vec3 p = abs(fract(vec3(h) + k) * 6.0 - 3.0);
    return v * mix(vec3(1.0), clamp(p - 1.0, 0.0, 1.0), s);
}

void main() {
    vec2 fw = fwidth(uv);
    vec2 pixelSize = vec2(
        fw.x > 0.0 ? 1.0 / fw.x : 100.0,
        fw.y > 0.0 ? 1.0 / fw.y : 100.0
    );
    vec2 localPos = uv * pixelSize;

    float maxR = min(pixelSize.x, pixelSize.y) * 0.5;
    float r = cornerRadius < 0.0 ? maxR : min(cornerRadius, maxR);

    vec2 p = localPos - pixelSize * 0.5;
    vec2 b = pixelSize * 0.5;
    float dist = sdRoundedBox(p, b, r);
    float alpha = clamp(0.5 - dist, 0.0, 1.0);

    if (alpha <= 0.001) {
        discard;
    }

    float hue = clamp(uv.x, 0.0, 1.0);
    float sat = clamp(1.0 - uv.y, 0.0, 1.0);
    vec3 rgb = hsv2rgb(hue, sat, 1.0);

    fragColor = vec4(rgb, alpha) * ColorModulator;
}
