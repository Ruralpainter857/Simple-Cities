#version 150

in vec2 uv;
in float cornerRadius;
in vec4 vertexColor;

uniform int PatternType;
uniform vec4 ColorModulator;

out vec4 fragColor;

#ifndef PATTERN_TYPE
#define PATTERN_TYPE 1
#endif

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float diamondPattern(vec2 pos) {
// --------------------------------
// 1. Grands losanges
// --------------------------------

float cell = 32.0;
vec2 q = mod(pos, cell) - cell * 0.5;

// Distance signée au losange
float d = (abs(q.x) + abs(q.y) - 14.0) * 0.70710678;

float aa = fwidth(d);

// Remplissage
float fill = 1.0 - smoothstep(0.0, aa, d);

// Contour
float thickness = 0.3;

float outline = 1.0 - smoothstep(
thickness - aa,
thickness + aa,
abs(d)
);

// --------------------------------
// 2. Grille de pointillés à 45°
// --------------------------------

const float angle = 0.78539816; // racine de 2 ce truc

mat2 rotation = mat2(
cos(angle), -sin(angle),
sin(angle),  cos(angle)
);

vec2 rotatedPos = rotation * pos;

// Espacement des points
float dotSpacing = 4.0;

vec2 dotGrid = mod(rotatedPos, dotSpacing) - dotSpacing * 0.5;

// Distance au point le plus proche
float dotDist = length(dotGrid);

// Rayon des points
float dotRadius = 0.3;

float dotAA = fwidth(dotDist);

float dots = 1.0 - smoothstep(
dotRadius - dotAA,
dotRadius + dotAA,
dotDist
);

// --------------------------------
// 3. Composition
// --------------------------------

float diamond = max(fill * 0.22, outline);

return max(diamond, dots);
}

float topographicPattern(vec2 pos) {
    float h = sin(pos.x * 0.042 + cos(pos.y * 0.031) * 1.6)
            + 0.55 * cos(pos.y * 0.051 - sin(pos.x * 0.027) * 1.3)
            + 0.25 * sin((pos.x + pos.y) * 0.024);
    float levels = h * 2.8;
    float dist = abs(fract(levels - 0.5) - 0.5) / max(fwidth(levels), 0.0001);
    return clamp(1.15 - dist, 0.0, 1.0);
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
    float boxAlpha = clamp(0.5 - sdRoundedBox(p, b, r), 0.0, 1.0);

    float pat = PatternType == 1
        ? diamondPattern(localPos / 3.0)
        : topographicPattern(localPos / 3.0);

    float alpha = boxAlpha * pat;
    if (alpha <= 0.001) {
        discard;
    }

    fragColor = vertexColor * ColorModulator * vec4(1.0, 1.0, 1.0, alpha);
}
