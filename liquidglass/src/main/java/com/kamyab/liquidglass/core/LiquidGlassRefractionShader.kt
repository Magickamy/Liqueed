package com.kamyab.liquidglass.core

/**
 * Liqueed's shared rounded-surface optical field.
 *
 * The shader evaluates the actual corner radii of the Compose outline, derives a local
 * perimeter normal, and maps each output pixel back to a displaced backdrop coordinate.
 * A separate multi-tap Gaussian-like kernel blurs the displaced sample. Lighting is applied
 * after sampling; foreground Compose content is drawn afterwards and remains sharp.
 */
internal object LiquidGlassRefractionShader {
    val Source = """
        uniform shader background;
        uniform float2 uSampleMin;
        uniform float2 uSampleMax;

        uniform float2 uSurfaceOrigin;
        uniform float2 uSurfaceSize;
        uniform float4 uCornerRadii;
        uniform float uRefractionPx;
        uniform float uEdgeBandPx;
        uniform float uChromaticPx;
        uniform float uIridescence;
        uniform float uOpticalThickness;
        uniform float uPerimeterLensStrength;
        uniform float uBlurRadiusPx;
        uniform float uDebugMode;
        uniform float2 uLightDirection;

        // RuntimeShader coordinates are local to the padded effect layer. uSampleMin/Max are
        // the real backdrop's pixel centres in that space, not the glass surface bounds: rays
        // may legitimately sample outside the glass silhouette.
        float2 clampBackdropCoord(float2 point) {
            return clamp(point, uSampleMin, max(uSampleMax, uSampleMin));
        }

        // Sample the RenderEffect child directly inside main(). This keeps every eval()
        // in the parent RenderNode's coordinate space, including displaced and blur taps.

        float radiusForPoint(float2 p) {
            if (p.x < 0.0) {
                return p.y < 0.0 ? uCornerRadii.x : uCornerRadii.w;
            }
            return p.y < 0.0 ? uCornerRadii.y : uCornerRadii.z;
        }

        float roundedRectDistance(float2 p, float2 halfSize) {
            float radius = radiusForPoint(p);
            float2 q = abs(p) - (halfSize - float2(radius));
            float2 outside = max(q, 0.0);
            return length(outside) + min(max(q.x, q.y), 0.0) - radius;
        }

        float2 roundedRectNormal(float2 p, float2 halfSize) {
            float radius = radiusForPoint(p);
            float2 q = abs(p) - (halfSize - float2(radius));
            float2 outside = max(q, 0.0);
            float outsideLength = length(outside);

            if (outsideLength > 0.001) {
                return sign(p) * (outside / outsideLength);
            }

            return q.x > q.y
                ? float2(sign(p.x), 0.0)
                : float2(0.0, sign(p.y));
        }

        // Diagnostic output is opaque; magenta marks a sample that returned no pixels.
        half4 diagnostic(half4 source) {
            return half4(source.rgb + (1.0 - source.a) * half3(1.0, 0.0, 1.0), 1.0);
        }

        half4 main(float2 fragCoord) {
            // Keep the production-shader probe ahead of all optical calculations.
            if (uDebugMode > 4.5 && uDebugMode < 5.5) {
                return half4(1.0, 0.0, 1.0, 1.0);
            }

            float2 halfSize = uSurfaceSize * 0.5;
            float2 surfaceCenter = uSurfaceOrigin + halfSize;
            float2 localPoint = fragCoord - surfaceCenter;

            float signedDistance = roundedRectDistance(localPoint, halfSize);
            float insideDepth = max(-signedDistance, 0.0);
            float2 boundaryNormal = roundedRectNormal(localPoint, halfSize);

            float edgeBand = max(uEdgeBandPx, 1.0);
            // The bevel is the part of the edge band where the glass visibly curves.
            float bevel = max(edgeBand * 0.45, 1.0);
            float depth = clamp(insideDepth / bevel, 0.0, 1.0);

            // 1 on the silhouette, falling to 0 at the inner end of the bevel. Squared so the
            // bend is concentrated at the rim and the centre stays clear.
            float lensProfile = (1.0 - depth) * (1.0 - depth);

            // Convex-bevel refraction: the rim shows content from OUTSIDE the silhouette,
            // pulled in along the surface normal. The offset shrinks towards the centre, so
            // the image is compressed at the rim and the mapping never folds back on itself.
            float displacement = uRefractionPx *
                uPerimeterLensStrength *
                uOpticalThickness *
                lensProfile * 0.85;
            float2 sampleLocal = localPoint + boundaryNormal * displacement;

            // Add a small, continuous center magnification so the surface reads as one volume.
            float centerWeight = smoothstep(0.34, 1.0, depth);
            float centerScale = 1.0 - 0.018 * centerWeight * uOpticalThickness;
            sampleLocal *= centerScale;

            // Each rounded corner is a radial lens region in addition to the general perimeter.
            float radius = radiusForPoint(localPoint);
            float2 cornerBase = halfSize - float2(radius);
            float2 cornerQ = abs(localPoint) - cornerBase;
            float cornerDepth = min(max(cornerQ.x, 0.0), max(cornerQ.y, 0.0));
            float cornerMask = radius > 0.5
                ? smoothstep(0.0, max(radius * 0.18, 1.0), cornerDepth)
                : 0.0;

            float2 cornerCenter = sign(localPoint) * cornerBase;
            float2 cornerVector = localPoint - cornerCenter;
            float cornerScale = 1.0 +
                0.30 * cornerMask * lensProfile *
                uPerimeterLensStrength * uOpticalThickness;
            sampleLocal = cornerCenter + (sampleLocal - cornerCenter) * cornerScale;

            float2 samplePoint = clampBackdropCoord(surfaceCenter + sampleLocal);

            // Diagnostic modes isolate the backdrop bridge from the optical math:
            // 1 = raw source with rotated colour channels (so it cannot be mistaken for an
            // empty surface), 2 = blur only, 3 = known constant shift, 4 = lens mapping only.
            if (uDebugMode > 0.5 && uDebugMode < 1.5) {
                half4 rawSample = background.eval(fragCoord);
                return diagnostic(rawSample).gbra;
            }
            if (uDebugMode > 1.5 && uDebugMode < 2.5) {
                float debugRadius = max(uBlurRadiusPx, 0.0);
                half4 debugCenter = background.eval(fragCoord);
                if (debugRadius < 0.45) {
                    return diagnostic(debugCenter);
                }
                float2 debugX = float2(debugRadius, 0.0);
                float2 debugY = float2(0.0, debugRadius);
                float debugDiagonal = debugRadius * 0.70710678;
                float2 debugA = float2(debugDiagonal, debugDiagonal);
                float2 debugB = float2(debugDiagonal, -debugDiagonal);
                half4 debugBlur = debugCenter * 0.28;
                debugBlur += background.eval(fragCoord + debugX) * 0.10;
                debugBlur += background.eval(fragCoord - debugX) * 0.10;
                debugBlur += background.eval(fragCoord + debugY) * 0.10;
                debugBlur += background.eval(fragCoord - debugY) * 0.10;
                debugBlur += background.eval(fragCoord + debugA) * 0.08;
                debugBlur += background.eval(fragCoord - debugA) * 0.08;
                debugBlur += background.eval(fragCoord + debugB) * 0.08;
                debugBlur += background.eval(fragCoord - debugB) * 0.08;
                return diagnostic(debugBlur);
            }
            if (uDebugMode > 2.5 && uDebugMode < 3.5) {
                return diagnostic(background.eval(
                    fragCoord + float2(max(uRefractionPx, 48.0), 0.0)
                ));
            }
            if (uDebugMode > 3.5 && uDebugMode < 4.5) {
                return diagnostic(background.eval(samplePoint));
            }

            // Normalized 9-tap Gaussian-like kernel. Keep child eval() in main() so it
            // uses the same RenderNode-local coordinates as fragCoord.
            float blurRadius = max(uBlurRadiusPx, 0.0);
            half4 baseSample = background.eval(samplePoint);
            if (blurRadius >= 0.45) {
                float2 axisX = float2(blurRadius, 0.0);
                float2 axisY = float2(0.0, blurRadius);
                float diagonalRadius = blurRadius * 0.70710678;
                float2 diagonalA = float2(diagonalRadius, diagonalRadius);
                float2 diagonalB = float2(diagonalRadius, -diagonalRadius);
                half4 blurred = baseSample * 0.28;
                blurred += background.eval(clampBackdropCoord(samplePoint + axisX)) * 0.10;
                blurred += background.eval(clampBackdropCoord(samplePoint - axisX)) * 0.10;
                blurred += background.eval(clampBackdropCoord(samplePoint + axisY)) * 0.10;
                blurred += background.eval(clampBackdropCoord(samplePoint - axisY)) * 0.10;
                blurred += background.eval(clampBackdropCoord(samplePoint + diagonalA)) * 0.08;
                blurred += background.eval(clampBackdropCoord(samplePoint - diagonalA)) * 0.08;
                blurred += background.eval(clampBackdropCoord(samplePoint + diagonalB)) * 0.08;
                blurred += background.eval(clampBackdropCoord(samplePoint - diagonalB)) * 0.08;
                baseSample = blurred;
            }

            // Low-amplitude dispersion is applied only to the highly curved boundary zone.
            float curvedRegion = mix(0.32, 1.0, cornerMask);
            float fringe = uChromaticPx * curvedRegion * lensProfile;
            half4 redSample = background.eval(clampBackdropCoord(samplePoint + boundaryNormal * fringe));
            half4 blueSample = background.eval(clampBackdropCoord(samplePoint - boundaryNormal * fringe));
            float3 color = float3(
                mix(baseSample.r, redSample.r, 0.6),
                baseSample.g,
                mix(baseSample.b, blueSample.b, 0.6)
            );

            // Approximate a 3D convex normal from the perimeter height gradient.
            float slope = lensProfile * 2.0;
            float3 surfaceNormal = normalize(float3(
                -boundaryNormal.x * slope,
                -boundaryNormal.y * slope,
                1.0
            ));
            float3 lightDirection = normalize(float3(
                uLightDirection.x,
                uLightDirection.y,
                0.72
            ));
            float3 viewDirection = float3(0.0, 0.0, 1.0);
            float3 halfVector = normalize(lightDirection + viewDirection);
            float fresnel = pow(
                clamp(1.0 - surfaceNormal.z, 0.0, 1.0),
                2.4
            );
            float specular = pow(
                max(dot(surfaceNormal, halfVector), 0.0),
                48.0
            );

            // Very subtle environment response: reflection, not a colored opaque overlay.
            float normalizedX = localPoint.x / max(halfSize.x, 1.0);
            float pinkReflection = exp(-pow(normalizedX / 0.52, 2.0));
            float blueEnds = smoothstep(0.18, 0.95, abs(normalizedX));
            float3 environmentTint = mix(
                float3(0.24, 0.55, 0.82),
                float3(0.72, 0.43, 0.66),
                pinkReflection
            );
            environmentTint = mix(
                environmentTint,
                float3(0.18, 0.39, 0.70),
                blueEnds * 0.45
            );

            color = mix(
                color,
                color * 0.92 + environmentTint * 0.08,
                uIridescence * uOpticalThickness * 0.22
            );

            float contact = exp(-pow(
                insideDepth / max(edgeBand * 0.035, 1.0),
                2.0
            ));
            float3 coolHighlight = float3(0.66, 0.86, 1.0);
            color += coolHighlight *
                (fresnel * 0.24 + specular * 0.30) *
                uOpticalThickness;
            color += float3(0.025, 0.055, 0.09) *
                contact * 0.12 * uOpticalThickness;

            return half4(clamp(color, 0.0, 1.0), baseSample.a);
        }
    """.trimIndent()
}
