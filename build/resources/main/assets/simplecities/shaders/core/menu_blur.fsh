#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec2 uv;
in vec4 vertexColor;

out vec4 fragColor;

// Radius in source texels, injected by the pipeline.
#ifndef MENU_BLUR_RADIUS
#define MENU_BLUR_RADIUS 8.0
#endif

// A real separable gaussian is impossible here — the GUI pass has no
// intermediate target to write the first pass into — so this is a single pass
// over a properly weighted disc. Unlike an offset stack of copies, every tap
// carries a gaussian weight, which is what makes the result read as an
// out-of-focus photograph instead of as five overlapping pictures.
//
// Nine steps per ring, five rings, weights from exp(-d^2 / 2s^2): 46 taps for
// a still menu background is nothing, and it buys a genuinely smooth falloff.
const int RINGS = 5;
const int PER_RING = 9;
const float TAU = 6.28318530718;

void main() {
    vec2 texel = 1.0 / vec2(textureSize(Sampler0, 0));
    float sigma = MENU_BLUR_RADIUS * 0.5;

    vec4 sum = texture(Sampler0, uv);
    float weight = 1.0;

    for (int ring = 1; ring <= RINGS; ring++) {
        float distance = MENU_BLUR_RADIUS * float(ring) / float(RINGS);
        float ringWeight = exp(-(distance * distance) / (2.0 * sigma * sigma));
        // Each ring is turned against the last so the taps never line up into
        // spokes across the image.
        float turn = TAU * 0.11 * float(ring);

        for (int i = 0; i < PER_RING; i++) {
            float angle = turn + TAU * float(i) / float(PER_RING);
            vec2 offset = vec2(cos(angle), sin(angle)) * distance * texel;
            sum += texture(Sampler0, uv + offset) * ringWeight;
            weight += ringWeight;
        }
    }

    fragColor = (sum / weight) * vertexColor * ColorModulator;
}
