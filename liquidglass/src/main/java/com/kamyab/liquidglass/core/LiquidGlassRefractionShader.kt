package com.kamyab.liquidglass.core

/**
 * Shared perimeter lens field for all Liqueed surfaces.
 *
 * A rounded-rectangle signed-distance/normal field deforms backdrop samples around every
 * boundary segment. A broad convex mapping extends the optical body into the center. A small
 * shader-space blur kernel is applied to the sampled backdrop so blur remains visible on
 * Android 13+ independently of platform RenderEffect chaining.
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
        uniform float uBlurRadiusPx;
        uniform float uBlurStrength;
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

        half4 sampleSoftBackdrop(float2 point) {
            float blurRadius = max(uBlurRadiusPx, 0.0);
            half4 centerSample = background.eval(point);
            if (blurRadius < 0.35 || uBlurStrength < 0.005) {
                return centerSample;
            }

            float2 dx = float2(blurRadius, 0.0);
            float2 dy = float2(0.0, blurRadius);
            half4 result = centerSample * 0.40;
            result += background.eval(point + dx) * 0.15;
            result += background.eval(point - dx) * 0.15;
            result += background.eval(point + dy) * 0.15;
            result += background.eval(point - dy) * 0.15;
            return mix(centerSample, result, clamp(uBlurStrength * 1.35, 0.0, 1.0));
        }

        half4 main(float2 fragCoord) {
            float2 center = uSurfaceOrigin + uSurfaceSize * 0.5;
            float2 localPoint = fragCoord - center;
            float2 halfSize = uSurfaceSize * 0.5;
            float radius = min(uCornerRadius, min(halfSize.x, halfSize.y));

            float signedDistance = roundedRectDistance(localPoint, halfSize, radius);
            float insideDepth = max(-signedDistance, 0.0);
            float2 normal = roundedRectNormal(localPoint, halfSize, radius);
            float2 tangent = float2(-normal.y, normal.x);

            float edgeBand = max(uEdgeBandPx, 1.0);
            float depthRatio = insideDepth / edgeBand;

            // Strong lens response just inside the contact boundary, fading toward the center.
            float perimeterProfile =
                smoothstep(0.015, 0.22, depthRatio) *
                exp(-pow((depthRatio - 0.40) / 0.52, 2.0));
            float centerVolume = smoothstep(0.34, 1.15, depthRatio);

            // Convex-lens sampling along the full perimeter: top, bottom and both end caps.
            // Moving the sample point toward the local volume center produces visible
            // magnification and curvature instead of a uniform color shift.
            float normalDisplacement =
                uRefractionPx * perimeterProfile *
                uPerimeterLensStrength * uOpticalThickness;
            float2 sampleLocal = localPoint - normal * normalDisplacement;

            // A mild global dome magnification makes the capsule read as one continuous volume.
            float crownScale = 1.0 -
                0.045 * centerVolume * uOpticalThickness;
            sampleLocal *= crownScale;

            // Curved-corner radial mapping adds local lens curvature where both corner axes bend.
            float2 cornerCoord = abs(localPoint) - (halfSize - float2(radius));
            float cornerMask =
                step(0.0, cornerCoord.x) *
                step(0.0, cornerCoord.y) *
                smoothstep(radius * 0.12, max(radius * 0.72, 1.0),
                    min(cornerCoord.x, cornerCoord.y));
            float2 cornerCenter = sign(localPoint) * (halfSize - float2(radius));
            float2 cornerVector = localPoint - cornerCenter;
            float cornerScale = 1.0 -
                0.16 * cornerMask * perimeterProfile *
                uPerimeterLensStrength * uOpticalThickness;
            float2 cornerSample = cornerCenter + cornerVector * cornerScale;
            sampleLocal = mix(sampleLocal, cornerSample, cornerMask * 0.72);

            // Controlled tangential shear bends the image around the curved perimeter.
            float tangentShear = uRefractionPx * 0.10 *
                cornerMask * perimeterProfile * uOpticalThickness;
            sampleLocal += tangent * tangentShear;

            float2 samplePoint = center + sampleLocal;
            half4 baseSample = sampleSoftBackdrop(samplePoint);

            // Chromatic separation is intentionally subtle and limited to the curved boundary.
            float curvatureWeight = mix(0.35, 1.0, cornerMask);
            float fringe = uChromaticPx *
                exp(-insideDepth / max(edgeBand * 0.30, 1.0)) *
                curvatureWeight;
            half4 redSample = background.eval(samplePoint + normal * fringe);
            half4 blueSample = background.eval(samplePoint - normal * fringe);
            float3 color = float3(
                mix(baseSample.r, redSample.r, 0.45),
                baseSample.g,
                mix(baseSample.b, blueSample.b, 0.45)
            );

            // Convex rim response and a very restrained contact line.
            float contactFalloff = exp(-insideDepth / max(edgeBand * 0.26, 1.0));
            float edgeSlope = perimeterProfile * 2.6;
            float normalZ = inversesqrt(1.0 + pow(edgeSlope * 0.34, 2.0));
            float fresnel = pow(clamp(1.0 - normalZ, 0.0, 1.0), 2.0);
            float contactLine = exp(-pow(
                insideDepth / max(edgeBand * 0.035, 1.0),
                2.0
            ));

            // Cool end reflections and restrained pink environmental response in the body.
            float normalizedX = localPoint.x / max(halfSize.x, 1.0);
            float pinkReflection = exp(-pow(normalizedX / 0.50, 2.0));
            float blueEnds = smoothstep(0.20, 0.94, abs(normalizedX));
            float3 environmentTint = mix(
                float3(0.20, 0.56, 0.88),
                float3(0.78, 0.35, 0.63),
                pinkReflection
            );
            environmentTint = mix(
                environmentTint,
                float3(0.15, 0.40, 0.78),
                blueEnds * 0.58
            );

            float bodyReflection =
                (0.035 + 0.075 * centerVolume) *
                uIridescence * uOpticalThickness;
            color = mix(color, color * 0.84 + environmentTint * 0.16, bodyReflection);

            // Soft, localized reflections; no continuous neon outline.
            float2 normalizedPoint = localPoint / max(halfSize, float2(1.0));
            float upperStreak = exp(-pow((normalizedPoint.y + 0.80) / 0.075, 2.0)) *
                (1.0 - smoothstep(0.32, 0.94, abs(normalizedPoint.x)));
            float softReflection = exp(-pow(
                (normalizedPoint.x + 0.38) / 0.24,
                2.0
            ) - pow((normalizedPoint.y + 0.48) / 0.25, 2.0));
            float2 lightDir = normalize(uLightDirection);
            float directional = pow(
                max(dot(normal, -lightDir), 0.0),
                7.0
            ) * contactFalloff;

            float3 pearl = float3(0.78, 0.91, 1.0);
            float3 coolReflection = float3(0.31, 0.66, 0.98);
            color += pearl * upperStreak * (0.13 + 0.14 * uOpticalThickness);
            color += pearl * softReflection * 0.05 * uOpticalThickness;
            color += coolReflection * directional * 0.07 * uOpticalThickness;
            color += float3(0.055, 0.12, 0.20) *
                contactLine * (0.08 + 0.12 * uOpticalThickness);
            color += float3(0.55, 0.78, 0.98) *
                fresnel * contactFalloff * 0.10 * uOpticalThickness;

            return half4(clamp(color, 0.0, 1.0), baseSample.a);
        }
    """.trimIndent()
}
