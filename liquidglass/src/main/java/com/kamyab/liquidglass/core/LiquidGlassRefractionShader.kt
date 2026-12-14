package com.kamyab.liquidglass.core

/**
 * Edge-volume AGSL shader for the Liqueed glass material.
 *
 * The field uses a rounded-rectangle signed distance approximation. It bends backdrop
 * samples toward the optical center, introduces selective RGB separation on curved ends,
 * and adds restrained spectral/rim response. Foreground Compose content is drawn afterwards
 * and is therefore not blurred or displaced.
 */
internal object LiquidGlassRefractionShader {
    val Source = """
        uniform shader background;
        uniform float2 uSurfaceOrigin;
        uniform float2 uSurfaceSize;
        uniform float uCornerRadius;
        uniform float uRefractionPx;
        uniform float uEdgeBandPx;
        uniform float uChromaticPx;
        uniform float uIridescence;
        uniform float uOpticalThickness;
        uniform float2 uLightDirection;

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
            float radius = min(uCornerRadius, min(halfSize.x, halfSize.y));
            float2 cornerCoord = abs(localPoint) - (halfSize - float2(radius));
            float distanceToEdge = roundedRectDistance(localPoint, halfSize, radius);
            float insideDepth = max(-distanceToEdge, 0.0);

            float edgeBand = max(uEdgeBandPx, 1.0);
            float edgeMask = 1.0 - smoothstep(0.0, edgeBand, insideDepth);
            float lensCurve = sin(clamp(insideDepth / edgeBand, 0.0, 1.0) * 3.14159265);
            float2 normal = roundedRectNormal(localPoint, halfSize, radius);

            // Curved ends receive stronger bending and selective chromatic separation.
            float cornerDelta = abs(cornerCoord.x - cornerCoord.y) / max(radius, 1.0);
            float curvedEdge = 1.0 - smoothstep(0.18, 0.92, cornerDelta);
            float opticalShift = uRefractionPx * (0.20 * edgeMask + 0.80 * lensCurve);
            float2 samplePoint = fragCoord - normal * opticalShift;

            float fringe = uChromaticPx * edgeMask * curvedEdge;
            half4 centerSample = background.eval(samplePoint);
            half4 redSample = background.eval(samplePoint + normal * fringe);
            half4 blueSample = background.eval(samplePoint - normal * fringe);
            float3 color = float3(redSample.r, centerSample.g, blueSample.b);

            // A soft volume band suggests a thick, convex body rather than a flat pane.
            float thicknessBand = exp(-pow(
                (insideDepth - edgeBand * 0.22) / max(edgeBand * 0.24, 1.0),
                2.0
            ));
            float rimBand = exp(-pow(
                (insideDepth - edgeBand * 0.065) / max(edgeBand * 0.052, 1.0),
                2.0
            ));

            float phase = (localPoint.x / max(uSurfaceSize.x, 1.0)) * 6.2831853
                + normal.x * 1.25 - normal.y * 1.55;
            float waveA = 0.5 + 0.5 * sin(phase * 1.35);
            float waveB = 0.5 + 0.5 * cos(phase * 0.82 + 0.9);

            float3 spectral = mix(
                float3(0.18, 0.78, 1.0),
                float3(0.48, 0.30, 1.0),
                waveA
            );
            spectral = mix(spectral, float3(1.0, 0.34, 0.66), waveB * 0.72);
            float warmBand = smoothstep(0.78, 0.98, waveA * 0.62 + waveB * 0.38);
            spectral = mix(spectral, float3(1.0, 0.62, 0.34), warmBand * 0.30);

            float verticalVolume = pow(
                clamp(1.0 - abs(localPoint.y) / max(halfSize.y, 1.0), 0.0, 1.0),
                2.0
            );
            float iridescentMask = clamp(
                edgeMask * 0.30 + thicknessBand * 0.58 + verticalVolume * 0.16,
                0.0,
                1.0
            );
            color += spectral * uIridescence * iridescentMask * 0.24;

            float2 lightDir = normalize(uLightDirection);
            float facing = abs(dot(normal, lightDir));
            float directionalReflection = pow(1.0 - facing, 7.0) * edgeMask;
            float topReflection = pow(
                max(dot(normal, float2(0.0, -1.0)), 0.0),
                5.0
            ) * rimBand;
            float lowerReflection = pow(
                max(dot(normal, float2(0.0, 1.0)), 0.0),
                5.0
            ) * rimBand;

            float darkThickness = thicknessBand * uOpticalThickness * 0.12;
            color *= (1.0 - darkThickness);
            color += float3(0.48, 0.76, 1.0) *
                (rimBand * 0.12 + directionalReflection * 0.10) *
                uOpticalThickness;
            color += float3(0.82, 0.91, 1.0) *
                (topReflection * 0.32 + lowerReflection * 0.13) *
                uOpticalThickness;

            return half4(clamp(color, 0.0, 1.0), centerSample.a);
        }
    """.trimIndent()
}
