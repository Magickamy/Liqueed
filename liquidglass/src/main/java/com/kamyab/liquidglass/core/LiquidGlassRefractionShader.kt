package com.kamyab.liquidglass.core

/**
 * First-pass AGSL refraction field.
 *
 * The shader samples the host-owned backdrop at a displaced coordinate. Displacement is
 * constrained to a rounded-rectangle edge band so the center remains comparatively stable.
 * Surface geometry is supplied in backdrop-local pixel coordinates by LiquidGlassSurface.
 */
internal object LiquidGlassRefractionShader {
    val Source = """
        uniform shader background;
        uniform float2 uSurfaceOrigin;
        uniform float2 uSurfaceSize;
        uniform float uCornerRadius;
        uniform float uRefractionPx;
        uniform float uEdgeBandPx;

        float roundedRectDistance(float2 point, float2 halfSize, float radius) {
            float2 q = abs(point) - (halfSize - float2(radius));
            return length(max(q, 0.0)) +
                min(max(q.x, q.y), 0.0) - radius;
        }

        float2 roundedRectNormal(float2 point, float2 halfSize, float radius) {
            float2 q = abs(point) - (halfSize - float2(radius));
            float2 outside = max(q, 0.0);
            float outsideLength = length(outside);

            if (outsideLength > 0.001) {
                return sign(point) * (outside / outsideLength);
            }

            if (q.x > q.y) {
                return float2(sign(point.x), 0.0);
            }
            return float2(0.0, sign(point.y));
        }

        half4 main(float2 fragCoord) {
            float2 localPoint = fragCoord - (uSurfaceOrigin + uSurfaceSize * 0.5);
            float2 halfSize = uSurfaceSize * 0.5;
            float distanceToEdge = roundedRectDistance(
                localPoint,
                halfSize,
                uCornerRadius
            );

            float insideDistance = max(-distanceToEdge, 0.0);
            float edgeWeight = 1.0 - smoothstep(
                0.0,
                max(uEdgeBandPx, 1.0),
                insideDistance
            );

            float2 normal = roundedRectNormal(
                localPoint,
                halfSize,
                uCornerRadius
            );
            float displacement = uRefractionPx * edgeWeight;
            float2 samplePoint = fragCoord + normal * displacement;

            return background.eval(samplePoint);
        }
    """.trimIndent()
}
