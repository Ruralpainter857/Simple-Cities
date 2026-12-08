#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 uv;
in float cornerRadius;
in vec4 vertexColor;

out vec4 fragColor;

#ifndef BLUR_RADIUS
#define BLUR_RADIUS 6.0
#endif

#ifndef ABERRATION
#define ABERRATION 0.0
#endif
#ifndef ABERRATION_ON
#define ABERRATION_ON 0
#endif

#ifndef BLUR_RINGS
#define BLUR_RINGS 1
#endif

const int RING_TAPS = 8;
const vec2 RING[RING_TAPS] = vec2[](
    vec2( 1.0,  0.0), vec2( 0.7071,  0.7071), vec2( 0.0,  1.0), vec2(-0.7071,  0.7071),
    vec2(-1.0,  0.0), vec2(-0.7071, -0.7071), vec2( 0.0, -1.0), vec2( 0.7071, -0.7071)
);

vec3 blurAt(vec2 sampleUv, vec2 texel) {
    vec3 sum = texture(Sampler0, sampleUv).rgb;
    float weight = 1.0;

    for (int ring = 1; ring <= BLUR_RINGS; ring++) {
        float spread = BLUR_RADIUS * float(ring) / float(BLUR_RINGS);
        float ringWeight = 1.0 - 0.5 * float(ring) / float(BLUR_RINGS + 1);
        float turn = 0.3927 * float(ring);
        float cs = cos(turn);
        float sn = sin(turn);

        for (int i = 0; i < RING_TAPS; i++) {
            vec2 dir = vec2(RING[i].x * cs - RING[i].y * sn,
                            RING[i].x * sn + RING[i].y * cs);
            sum += texture(Sampler0, clamp(sampleUv + dir * texel * spread, 0.0, 1.0)).rgb * ringWeight;
            weight += ringWeight;
        }
    }
    return sum / weight;
}

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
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

    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 texel = 1.0 / size;
    vec2 screenUv = gl_FragCoord.xy * texel;

#if ABERRATION_ON
    vec2 fromCentre = gl_FragCoord.xy - size * 0.5;
    vec2 dir = fromCentre / max(length(fromCentre), 1.0);
    vec2 shift = dir * texel * BLUR_RADIUS * ABERRATION;

    vec3 mid = blurAt(screenUv, texel);
    float red = blurAt(clamp(screenUv + shift, 0.0, 1.0), texel).r;
    float blue = blurAt(clamp(screenUv - shift, 0.0, 1.0), texel).b;
    vec3 colour = vec3(red, mid.g, blue);
#else
    vec3 colour = blurAt(screenUv, texel);
#endif

    fragColor = vec4(colour, 1.0) * vertexColor * ColorModulator * vec4(1.0, 1.0, 1.0, alpha);
}
