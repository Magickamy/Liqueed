package com.kamyab.liquidglass.core

/**
 * Rounded-capsule liquid-volume shader.
 *
 * The surface is treated as a shallow convex dome rather than a flat pane. Backdrop samples
 * are compressed toward the optical center and bent inward near the contact edge. Fresnel-like
 * edge response, a subtle contact line and broad studio reflections suggest a water-like
 * transparent volume. Foreground Compose content is rendered after this material pass.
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
            float2 center = uSurfaceOrigin + uSurfaceSize * 0.5;
            float2 localPoint = fragCoord - center;
            float2 halfSize = uSurfaceSize * 0.5;
            float radius = min(uCornerRadius, min(halfSize.x, halfSize.y));
            float distanceToEdge = roundedRectDistance(localPoint, halfSize, radius);
            float insideDepth = max(-distanceToEdge, 0.0);
            float depthRatio = clamp(insideDepth / max(radius, 1.0), 0.0, 1.0);

            // Convex cap profile: zero height at the contact edge, full volume at the crown.
            float domeHeight = sqrt(max(1.0 - pow(1.0 - depthRatio, 2.0), 0.0));
            float domeSlope = (1.0 - depthRatio) / max(domeHeight, 0.16);
            float2 edgeNormal = roundedRectNormal(localPoint, halfSize, radius);
            float edgeBand = max(uEdgeBandPx, 1.0);
            float contactFalloff = exp(-insideDepth / max(edgeBand * 0.50, 1.0));
            float midVolume = sin(clamp(depthRatio, 0.0, 1.0) * 3.14159265);

            // A shallow lens compression magnifies recognizable detail behind the capsule.
            float lensCompression = 1.0 - 0.075 * domeHeight * uOpticalThickness;
            float2 samplePoint = center + localPoint * lensCompression;

            // Surface-normal displacement grows toward the contact edge.
            float edgeSlope = clamp(domeSlope / 3.8, 0.0, 1.0);
            float inwardBend = uRefractionPx * contactFalloff *
                (0.22 + 0.78 * edgeSlope) * uOpticalThickness;
            samplePoint -= edgeNormal * inwardBend;

            // Dispersion is deliberately sub-pixel and confined to the curved contact edge.
            float cornerCurvature = 1.0 - smoothstep(
                0.12,
                0.96,
                abs(abs(localPoint.x) - abs(localPoint.y)) / max(radius, 1.0)
            );
            float fringe = uChromaticPx * contactFalloff * cornerCurvature;
            half4 baseSample = background.eval(samplePoint);
            half4 redSample = background.eval(samplePoint + edgeNormal * fringe);
            half4 blueSample = background.eval(samplePoint - edgeNormal * fringe);
            float3 color = float3(redSample.r, baseSample.g, blueSample.b);

            // Fresnel-like response: strongest when the convex surface turns away at its rim.
            float normalZ = inversesqrt(1.0 + pow(domeSlope * 0.36, 2.0));
            float fresnel = pow(clamp(1.0 - normalZ, 0.0, 1.0), 2.2);
            float contactLine = exp(-pow(
                insideDepth / max(edgeBand * 0.055, 1.0),
                2.0
            ));

            // Soft environmental colors echo cool blue end reflections and a warm central body.
            float normalizedX = localPoint.x / max(halfSize.x, 1.0);
            float pinkReflection = exp(-pow(normalizedX / 0.48, 2.0));
            float blueEnds = smoothstep(0.20, 0.92, abs(normalizedX));
            float3 environmentTint = mix(
                float3(0.20, 0.56, 0.88),
                float3(0.78, 0.35, 0.63),
                pinkReflection
            );
            environmentTint = mix(
                environmentTint,
                float3(0.15, 0.40, 0.78),
                blueEnds * 0.64
            );

            float bodyReflection = (0.045 + 0.085 * midVolume) *
                uIridescence * uOpticalThickness;
            color = mix(color, color * 0.78 + environmentTint * 0.22, bodyReflection);

            // Broad studio reflection on the upper crown; never a uniform neon outline.
            float2 normalizedPoint = localPoint / max(halfSize, float2(1.0));
            float upperStreak = exp(-pow((normalizedPoint.y + 0.78) / 0.075, 2.0)) *
                (1.0 - smoothstep(0.30, 0.92, abs(normalizedPoint.x)));
            float softReflection = exp(-pow(
                (normalizedPoint.x + 0.38) / 0.22,
                2.0
            ) - pow((normalizedPoint.y + 0.48) / 0.24, 2.0));
            float2 lightDir = normalize(uLightDirection);
            float directional = pow(
                max(dot(edgeNormal, -lightDir), 0.0),
                7.0
            ) * contactFalloff;

            float3 pearl = float3(0.78, 0.91, 1.0);
            float3 coolReflection = float3(0.31, 0.66, 0.98);
            color += pearl * upperStreak * (0.14 + 0.16 * uOpticalThickness);
            color += pearl * softReflection * 0.055 * uOpticalThickness;
            color += coolReflection * directional * 0.08 * uOpticalThickness;
            color += float3(0.055, 0.12, 0.20) *
                contactLine * (0.10 + 0.16 * uOpticalThickness);
            color += float3(0.55, 0.78, 0.98) *
                fresnel * contactFalloff * 0.11 * uOpticalThickness;

            return half4(clamp(color, 0.0, 1.0), baseSample.a);
        }
    """.trimIndent()
}
