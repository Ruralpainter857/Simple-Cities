
#version 150

in vec2 uv;
in float cornerRadius;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform int IsOutline;
uniform float BorderWidth;

out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0)
    + length(max(q, 0.0)) - r;
}

void main() {
    vec2 fw = fwidth(uv);

    vec2 pixelSize = vec2(
    fw.x > 0.0 ? 1.0 / fw.x : 100.0,
    fw.y > 0.0 ? 1.0 / fw.y : 100.0
    );

    vec2 localPos = uv * pixelSize;

    float maxR = min(pixelSize.x, pixelSize.y) * 0.5;
    float r = cornerRadius < 0.0
    ? maxR
    : min(cornerRadius, maxR);

    vec2 p = localPos - pixelSize * 0.5;
    vec2 b = pixelSize * 0.5;

    float dist = sdRoundedBox(p, b, r);
    float alpha;

    if (IsOutline != 0) {
        float halfWidth = BorderWidth * 0.5;
        float lineDist = abs(dist + halfWidth) - halfWidth;
        alpha = clamp(0.5 - lineDist, 0.0, 1.0);
    } else {
        alpha = clamp(0.5 - dist, 0.0, 1.0);
    }

    if (alpha <= 0.001) {
        discard;
    }

    fragColor = vertexColor * ColorModulator
    * vec4(1.0, 1.0, 1.0, alpha);
}
