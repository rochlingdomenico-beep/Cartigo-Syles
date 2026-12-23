#version 330

uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

layout(std140) uniform CartigoConfig {
    float Saturation;
    float Contrast;
    float Brightness;
};

void main() {
    vec3 c = texture(InSampler, texCoord).rgb * Brightness;
    c = (c - 0.5) * Contrast + 0.5;
    float gray = dot(c, vec3(0.2126, 0.7152, 0.0722));
    c = mix(vec3(gray), c, Saturation);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
