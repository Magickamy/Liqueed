package com.kamyab.liquidglass.core

/**
 * Perimeter-wide convex liquid-lens shader for a rounded capsule.
 *
 * The nearest-point and normal field comes from the complete rounded-rectangle boundary,
 * so the lens mapping operates along the top, bottom, both end caps and all transitions.
 * A low-amplitude crown term keeps the central body optically connected to the perimeter.
 * Foreground Compose content is drawn after this material pass and stays sharp.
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
        uniform float uPerimeterLensStrength;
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
            float2 boundaryNormal = roundedRectNormal(localPoint, halfSize, radius);
            float edgeBand = max(uEdgeBandPx, 1.0);
            float normalizedDepth = insideDepth / edgeBand;

            // Lens profile repeats continuously around the complete perimeter.
            // It peaks slightly inside the contact edge and fades into the clear center.
            float perimeterLensProfile = exp(-pow(
                (normalizedDepth - 0.36) / 0.34,
                2.0
            ));
            perimeterLensProfile *= exp(-insideDepth / max(edgeBand * 1.8, 1.0));

            // Find the closest point on the capsule boundary. Scaling the local vector
            // toward that boundary magnifies and bends backdrop detail like a convex lens.
            float2 nearestBoundaryPoint =
                localPoint + boundaryNormal * insideDepth;
            float2 boundaryRelativeVector = localPoint - nearestBoundaryPoint;
            float lensScale = 1.0 -
                0.34 * uPerimeterLensStrength *
                perimeterLensProfile * uOpticalThickness;
            float2 perimeterLensPoint =
                nearestBoundaryPoint + boundaryRelativeVector * lensScale;

            // Keep a subtle global convex crown so the optical volume reads as one body.
            float domeRatio = clamp(insideDepth / max(radius, 1.0), 0.0, 1.0);
            float domeHeight = sqrt(max(
                1.0 - pow(1.0 - domeRatio, 2.0),
                0.0
            ));
            float2 crownPoint = localPoint *
                (1.0 - 0.025 * domeHeight * uOpticalThickness);

            float perimeterBlend = exp(
                -insideDepth / max(edgeBand * 1.45, 1.0)
            ) * uPerimeterLensStrength;
            float2 sampleLocal = mix(
                crownPoint,
                perimeterLensPoint,
                clamp(perimeterBlend, 0.0, 1.0)
            );

            // Additional normal displacement gives the curved boundary a clear refractive edge.
            float contactFalloff = exp(-insideDepth / max(edgeBand * 0.40, 1.0));
            float normalBend = uRefractionPx * 0.20 *
                perimeterLensProfile * uOpticalThickness;
            sampleLocal += boundaryNormal * normalBend;
            float2 samplePoint = center + sampleLocal;

            // Very restrained RGB separation, strongest where the rounded contour curves.
            float2 q = abs(localPoint) - (halfSize - float2(radius));
            float curvedCorner = 1.0 - smoothstep(
                0.06,
                max(radius * 0.92, 1.0),
                abs(q.x - q.y)
            );
            float dispersionMask = max(curvedCorner, 0.22) *
                contactFalloff * perimeterLensProfile;
            float fringe = uChromaticPx * dispersionMask;
            half4 baseSample = background.eval(samplePoint);
            half4 redSample = background.eval(samplePoint + boundaryNormal * fringe);
            half4 blueSample = background.eval(samplePoint - boundaryNormal * fringe);
            float3 color = float3(redSample.r, baseSample.g, blueSample.b);

            // Fresnel-like contact response and a very fine dark contact line.
            float edgeSlope = perimeterLensProfile * 2.2;
            float normalZ = inversesqrt(1.0 + pow(edgeSlope * 0.30, 2.0));
            float fresnel = pow(clamp(1.0 - normalZ, 0.0, 1.0), 2.1);
            float contactLine = exp(-pow(
                insideDepth / max(edgeBand * 0.045, 1.0),
                2.0
            ));

            // Cool end reflections and restrained pink reflection through the center.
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

            float bodyReflection =
                (0.045 + 0.085 * domeHeight) *
                uIridescence * uOpticalThickness;
            color = mix(
                color,
                color * 0.82 + environmentTint * 0.18,
                bodyReflection
            );

            // Localized studio reflections follow the boundary-normal field.
            float2 normalizedPoint = localPoint / max(halfSize, float2(1.0));
            float upperStreak = exp(-pow((normalizedPoint.y + 0.78) / 0.075, 2.0)) *
                (1.0 - smoothstep(0.30, 0.92, abs(normalizedPoint.x)));
            float softReflection = exp(-pow(
                (normalizedPoint.x + 0.38) / 0.22,
                2.0
            ) - pow((normalizedPoint.y + 0.48) / 0.24, 2.0));
            float2 lightDir = normalize(uLightDirection);
            float directional = pow(
                max(dot(boundaryNormal, -lightDir), 0.0),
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
