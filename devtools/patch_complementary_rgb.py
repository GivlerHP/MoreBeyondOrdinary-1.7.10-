"""Build a local MBO RGB variant of Complementary Unbound r5.9.3 or r5.10."""
import argparse
from pathlib import Path
from zipfile import ZipFile

LIGHTING = "shaders/lib/lighting/mainLighting.glsl"
RGB_INCLUDE = "shaders/lib/lighting/mboRgb.glsl"
INCLUDE = '#include "/lib/lighting/mboRgb.glsl"'
COMBINE = "blockLighting *= XLIGHT_I;"
RGB = """
uniform sampler3D mboLightVolume;
uniform vec3 mboLightOrigin;
uniform float mboLightSize;
uniform float mboLightGain;
uniform float mboLightStrength;
uniform float mboColorFalloff;
uniform int mboLightCount;
uniform vec4 mboLightPosition[8];
uniform vec3 mboLightColor[8];

bool mboWithinField(vec3 position) {
    return all(greaterThanEqual(position, vec3(0.0)))
        && all(lessThan(position, vec3(mboLightSize)));
}

vec3 mboApplyBlockLight(vec3 existing, vec3 playerPos, vec3 normal) {
    if (mboLightSize < 1.0) return existing;
    vec3 position = playerPos + normal * 0.55 - mboLightOrigin;
    if (!mboWithinField(position)) return existing;

    vec3 rgb = texture3D(mboLightVolume, position / mboLightSize).rgb;
    for (int i = 0; i < mboLightCount; ++i) {
        vec4 light = mboLightPosition[i];
        vec3 source = light.xyz - mboLightOrigin;
        vec3 offset = source - position;
        float distanceToLight = length(offset);
        if (distanceToLight >= light.w || !mboWithinField(source)) continue;
        // Sample the opacity channel along the ray to avoid lighting through walls.
        float transmission = 1.0;
        int steps = int(ceil(distanceToLight * 2.0));
        for (int step = 1; step < steps; ++step) {
            vec3 cell = floor(position + offset * (float(step) / float(steps)));
            if (all(equal(cell, floor(position))) || all(equal(cell, floor(source)))) continue;
            transmission = min(transmission,
                1.0 - texture3D(mboLightVolume, (cell + 0.5) / mboLightSize).a);
        }
        rgb = max(rgb, mboLightColor[i] * (1.0 - distanceToLight / light.w) * transmission);
    }

    float peak = max(rgb.r, max(rgb.g, rgb.b));
    if (peak < 0.002) return existing;
    vec3 hue = mix(vec3(1.0), rgb / peak, clamp(mboLightStrength, 0.0, 1.0));
    float intensity = pow(peak, max(mboColorFalloff, 0.01)) * mboLightGain;
    float edge = min(min(position.x, position.y), position.z);
    vec3 remaining = vec3(mboLightSize) - position;
    edge = min(edge, min(min(remaining.x, remaining.y), remaining.z));
    return mix(existing, hue * intensity, smoothstep(0.0, 2.0, edge));
}
"""


def patch(source: Path, output: Path) -> None:
    if source.resolve() == output.resolve():
        raise ValueError("Choose a separate output ZIP")
    with ZipFile(source) as original:
        lighting = original.read(LIGHTING).decode("utf-8")
        if lighting.count(COMBINE) != 1 or RGB_INCLUDE in original.namelist():
            raise ValueError("Expected an unmodified Complementary lighting source with the XLIGHT_I anchor")
        lighting = lighting.replace(
            COMBINE,
            "blockLighting = mboApplyBlockLight(blockLighting, playerPos, worldGeoNormal);\n    " + COMBINE,
        )
        with ZipFile(output, "x") as result:
            for item in original.infolist():
                data = (INCLUDE + "\n" + lighting).encode("utf-8") if item.filename == LIGHTING else original.read(item)
                result.writestr(item, data)
            result.writestr(RGB_INCLUDE, RGB)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    patch(args.source, args.output)
