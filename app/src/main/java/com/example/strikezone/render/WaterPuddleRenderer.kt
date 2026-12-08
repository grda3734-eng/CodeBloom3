package com.example.strikezone.render

import android.opengl.GLES30
import com.example.strikezone.engine.MapPuddleSpec

/**
 * Dedicated photorealistic ground water puddle & damp-surface shader.
 * Renders organic domain-warped puddles with:
 *  - Darkened outer damp rim around standing water
 *  - Multi-octave animated wind micro-ripples (HIGH / ULTRA)
 *  - Up to 8 interactive expanding concentric footstep/landing splash ripples
 *  - Schlick Fresnel reflection of sky dome, warm horizon, drifting clouds & sun aureole
 *  - Real-time shadow map reception (direct sunlit water sparkles with crisp golden sun path!)
 *  - Full 4-tier graphics quality scaling (0=LOW .. 3=ULTRA)
 */
class WaterPuddleProgram {
    val programId: Int
    private val uVP: Int
    private val uModel: Int
    private val uLightSpace: Int
    private val uCameraPos: Int
    private val uSunDir: Int
    private val uSunColor: Int
    private val uSkyTop: Int
    private val uSkyBottom: Int
    private val uFogColor: Int
    private val uFogDensity: Int
    private val uTime: Int
    private val uSeed: Int
    private val uWetnessOnly: Int
    private val uQualityTier: Int
    private val uShadowsEnabled: Int
    private val uShadowTexelSize: Int
    private val uShadowMap: Int
    private val uRipples: Int

    init {
        val vs = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 position;
            layout(location = 1) in vec3 normal;
            layout(location = 2) in vec2 uv;

            uniform mat4 uVP;
            uniform mat4 uModel;
            uniform mat4 uLightSpace;

            out vec2 vLocal;
            out vec3 vWorldPos;
            out vec4 vLightSpacePos;

            void main() {
                vLocal = position.xy * 2.0; // unit quad lies in XY [-0.5, 0.5] -> [-1, 1]
                vec4 wp = uModel * vec4(position, 1.0);
                vWorldPos = wp.xyz;
                vLightSpacePos = uLightSpace * wp;
                gl_Position = uVP * wp;
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision highp float;

            in vec2 vLocal;
            in vec3 vWorldPos;
            in vec4 vLightSpacePos;

            uniform vec3 uCameraPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyTop;
            uniform vec3 uSkyBottom;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uTime;
            uniform float uSeed;
            uniform int uWetnessOnly;
            uniform int uQualityTier;
            uniform int uShadowsEnabled;
            uniform float uShadowTexelSize;
            uniform sampler2D uShadowMap;
            // xyz = ripple world center, w = age in seconds (< 0 means inactive)
            uniform vec4 uRipples[8];

            out vec4 fragColor;

            float hash21(vec2 p) {
                p = fract(p * vec2(127.1, 311.7));
                p += dot(p, p + 34.53);
                return fract(p.x * p.y);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(hash21(i), hash21(i + vec2(1.0, 0.0)), u.x),
                    mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), u.x),
                    u.y
                );
            }

            float fbm3(vec2 p) {
                float s = 0.0;
                s += 0.54 * vnoise(p);
                p = mat2(0.80, -0.60, 0.60, 0.80) * p * 2.03 + vec2(7.3, 13.1);
                s += 0.30 * vnoise(p);
                p = mat2(0.80, -0.60, 0.60, 0.80) * p * 2.07 + vec2(19.4, 5.2);
                s += 0.16 * vnoise(p);
                return s;
            }

            float sampleWaterShadow() {
                if (uShadowsEnabled == 0 || uQualityTier == 0) return 1.0;
                vec3 proj = vLightSpacePos.xyz / max(0.0001, vLightSpacePos.w);
                proj = proj * 0.5 + 0.5;
                if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) return 1.0;
                float edgeDist = min(min(proj.x, 1.0 - proj.x), min(proj.y, 1.0 - proj.y));
                float edgeFade = smoothstep(0.0, 0.11, edgeDist);
                float bias = 0.0009;
                float t = uShadowTexelSize * 1.65;
                float vis = 0.0;
                vis += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-t, -t)).r) ? 0.0 : 1.0;
                vis += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( t, -t)).r) ? 0.0 : 1.0;
                vis += (proj.z - bias > texture(uShadowMap, proj.xy + vec2(-t,  t)).r) ? 0.0 : 1.0;
                vis += (proj.z - bias > texture(uShadowMap, proj.xy + vec2( t,  t)).r) ? 0.0 : 1.0;
                return mix(1.0, vis * 0.25, edgeFade);
            }

            // Evaluate analytic wind micro-ripples + interactive expanding footstep rings
            vec2 computeRippleSlope(vec2 wxz, float t, float waterMask) {
                vec2 slope = vec2(0.0);
                if (uQualityTier >= 2) {
                    // Subtle multi-directional capillary wind waves
                    float w1 = sin(wxz.x * 4.8 + wxz.y * 2.9 + t * 2.35);
                    float w2 = cos(wxz.x * -3.6 + wxz.y * 5.7 - t * 1.92);
                    slope += vec2(w1 * 0.011 + w2 * 0.008, w1 * 0.007 - w2 * 0.010);

                    // Fine organic micro-shimmer from scrolling value noise
                    vec2 pA = wxz * 2.6 + vec2(t * 0.24, -t * 0.16);
                    float n0 = vnoise(pA);
                    float nx = vnoise(pA + vec2(0.09, 0.0)) - n0;
                    float nz = vnoise(pA + vec2(0.0, 0.09)) - n0;
                    slope += vec2(nx, nz) * ((uQualityTier >= 3) ? 0.19 : 0.13);

                    if (uQualityTier >= 3) {
                        vec2 pB = wxz * 6.4 + vec2(-t * 0.36, t * 0.29);
                        float m0 = vnoise(pB);
                        float mx = vnoise(pB + vec2(0.06, 0.0)) - m0;
                        float mz = vnoise(pB + vec2(0.0, 0.06)) - m0;
                        slope += vec2(mx, mz) * 0.14;
                    }
                }

                // Interactive concentric footstep / landing ripples (MEDIUM+)
                if (uQualityTier >= 1) {
                    for (int i = 0; i < 8; i++) {
                        vec4 rp = uRipples[i];
                        if (rp.w < 0.0 || rp.w > 1.85) continue;
                        vec2 d = wxz - rp.xz;
                        float dist = length(d);
                        float radius = rp.w * 2.15 + 0.08;
                        float band = dist - radius;
                        if (abs(band) < 0.58 && dist > 0.005) {
                            float env = exp(-band * band * 24.0) * (1.0 - rp.w / 1.85);
                            float wave = cos(band * 26.0) * env * 0.19;
                            slope += (d / dist) * wave;
                        }
                    }
                }
                return slope * waterMask;
            }

            void main() {
                float r2 = dot(vLocal, vLocal);
                if (r2 > 1.0) discard;

                // Domain-warped organic irregular puddle contour
                vec2 seedOff = vec2(uSeed * 13.7, uSeed * 29.3);
                float warpX = fbm3(vLocal * 1.9 + seedOff) - 0.5;
                float warpY = fbm3(vLocal * 1.9 + seedOff + vec2(5.4, 11.8)) - 0.5;
                vec2 q = vLocal + vec2(warpX, warpY) * 0.52;
                float dist = length(q);
                // Fine jagged edge breakup like asphalt pores / stone joints
                float microEdge = (vnoise(vWorldPos.xz * 3.8 + seedOff) - 0.5) * 0.11;
                dist += microEdge;

                // Two-zone mask: outer damp dark asphalt/stone ring + inner reflective standing water
                float dampMask = 1.0 - smoothstep(0.68, 0.94, dist);
                if (dampMask < 0.01) discard;

                float waterMask = (uWetnessOnly == 1)
                    ? 0.0
                    : (1.0 - smoothstep(0.42, 0.64, dist));
                float depthMask = (uWetnessOnly == 1)
                    ? 0.0
                    : (1.0 - smoothstep(0.10, 0.52, dist));

                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uSunDir);

                // LOW tier: lightweight darkened damp patch + subtle wet sheen
                if (uQualityTier == 0) {
                    vec3 H = normalize(L + V);
                    float sheen = pow(max(0.0, H.y), 24.0) * (0.14 + 0.24 * waterMask);
                    vec3 col = vec3(0.05, 0.06, 0.08) + uSunColor * sheen * 0.35 + uSkyBottom * waterMask * 0.16;
                    float alpha = dampMask * (0.34 + waterMask * 0.28);
                    vec3 mapped = clamp((col * (2.51 * col + 0.03)) / (col * (2.43 * col + 0.59) + 0.14), 0.0, 1.0);
                    fragColor = vec4(pow(mapped, vec3(1.0 / 2.2)), alpha);
                    return;
                }

                // Perturbed water surface normal
                vec2 slope = computeRippleSlope(vWorldPos.xz, uTime, waterMask);
                vec3 N = normalize(vec3(-slope.x, 1.0, -slope.y));
                float ndotv = max(0.002, dot(N, V));
                vec3 R = reflect(-V, N);
                float rY = max(0.0, R.y);

                // Linearized sky/horizon/sun colors matching SkyProgram
                vec3 topLin = pow(max(uSkyTop, vec3(0.001)), vec3(1.85)) * 1.15;
                vec3 botLin = pow(max(uSkyBottom, vec3(0.001)), vec3(1.65)) * 1.08;
                vec3 sunLin = pow(max(uSunColor, vec3(0.001)), vec3(1.25));

                // Procedural sky + warm horizon + soft reflected clouds
                vec3 reflSky = mix(botLin, topLin, pow(rY, 0.52));
                vec2 rXZ = normalize(R.xz + vec2(1e-5));
                vec2 sXZ = normalize(L.xz + vec2(1e-5));
                float azSun = max(0.0, dot(rXZ, sXZ));
                float hBand = exp(-rY * 5.8);
                reflSky += sunLin * vec3(1.02, 0.86, 0.64) * hBand * (0.12 + 0.38 * pow(azSun, 2.2));

                if (uQualityTier >= 2 && rY > 0.02) {
                    // Soft reflected drifting cumulus streaks on the puddle surface
                    vec2 cloudUv = R.xz / (rY + 0.28) * 1.45 + vec2(uTime * 0.012, uTime * 0.005);
                    float cl = smoothstep(0.46, 0.78, fbm3(cloudUv));
                    vec3 cloudRefl = mix(botLin * 0.92, sunLin * 1.32, 0.55);
                    reflSky = mix(reflSky, cloudRefl, cl * 0.42 * smoothstep(0.02, 0.24, rY));
                }

                // Subtle dark silhouette reflection near the horizon for grounding against buildings/props
                float horizonDark = smoothstep(0.0, 0.14, rY);
                reflSky *= mix(0.62, 1.0, horizonDark);

                // Real-time shadow map visibility on the puddle surface
                float shadow = sampleWaterShadow();

                // Physically accurate Schlick Fresnel for clear water (F0 = 0.02)
                float fresnel = 0.02 + 0.98 * pow(1.0 - ndotv, 4.4);
                float waterReflMix = clamp(fresnel * 1.12 + 0.14 * depthMask, 0.12, 0.94);

                // Dark wet substrate base beneath the thin standing water
                vec3 wetBase = mix(vec3(0.032, 0.036, 0.042), vec3(0.018, 0.024, 0.032), depthMask);
                // Damp outer ring subtle broad specular sheen
                vec3 Hflat = normalize(L + V);
                float dampSpec = pow(max(0.0, dot(vec3(0.0, 1.0, 0.0), Hflat)), 28.0) * 0.30 * shadow;
                vec3 dampColor = wetBase * 0.9 + sunLin * dampSpec;

                // Dual-lobe crisp solar specular reflection (breaks up naturally over ripples!)
                float rDotL = max(0.0, dot(R, L));
                float tightPow = (uQualityTier >= 3) ? 460.0 : ((uQualityTier == 2) ? 300.0 : 180.0);
                float tightAmp = (uQualityTier >= 3) ? 6.4 : ((uQualityTier == 2) ? 4.4 : 2.8);
                float sunCoreGlint = pow(rDotL, tightPow) * tightAmp;
                float sunPathGlow = pow(rDotL, 38.0) * ((uQualityTier >= 3) ? 0.95 : 0.62);
                vec3 sunSpec = sunLin * mix(vec3(1.0, 0.90, 0.72), vec3(1.18, 1.14, 1.06), smoothstep(0.97, 0.999, rDotL))
                    * (sunCoreGlint + sunPathGlow) * shadow;

                // Shadowed puddle is slightly cooler & deeper; sunlit puddle reflects bright sky & blazing sun
                vec3 waterColor = mix(wetBase, reflSky * mix(0.68, 1.0, shadow), waterReflMix) + sunSpec;

                // Combine outer damp dark border with inner mirror water
                vec3 color = mix(dampColor, waterColor, waterMask);

                // Alpha: damp border gently darkens ground (0.42), standing water blends mirror reflection (0.58..0.90)
                float dampAlpha = dampMask * 0.42;
                float waterAlpha = mix(0.56, 0.90, clamp(fresnel * 0.85 + clamp(sunCoreGlint * 0.25, 0.0, 0.35), 0.0, 1.0));
                float alpha = mix(dampAlpha, waterAlpha, waterMask);

                // Match world distance fog
                if (uFogDensity > 0.0001) {
                    float fDist = length(uCameraPos - vWorldPos);
                    float fogFactor = clamp(1.0 - exp(-uFogDensity * uFogDensity * fDist * fDist), 0.0, 0.92);
                    color = mix(color, uFogColor, fogFactor);
                    alpha *= (1.0 - fogFactor * 0.65);
                }

                // ACES Filmic tone mapping + gamma (matches PbrProgram & SkyProgram)
                vec3 x = max(color, vec3(0.0));
                vec3 mapped = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
                vec3 outSrgb = pow(mapped, vec3(1.0 / 2.2));
                fragColor = vec4(outSrgb, clamp(alpha, 0.0, 0.95));
            }
        """.trimIndent()

        programId = GlShaderCompiler.linkProgram(vs, fs, "WaterPuddle")
        uVP = GLES30.glGetUniformLocation(programId, "uVP")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
        uLightSpace = GLES30.glGetUniformLocation(programId, "uLightSpace")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uSunDir = GLES30.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES30.glGetUniformLocation(programId, "uSunColor")
        uSkyTop = GLES30.glGetUniformLocation(programId, "uSkyTop")
        uSkyBottom = GLES30.glGetUniformLocation(programId, "uSkyBottom")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uTime = GLES30.glGetUniformLocation(programId, "uTime")
        uSeed = GLES30.glGetUniformLocation(programId, "uSeed")
        uWetnessOnly = GLES30.glGetUniformLocation(programId, "uWetnessOnly")
        uQualityTier = GLES30.glGetUniformLocation(programId, "uQualityTier")
        uShadowsEnabled = GLES30.glGetUniformLocation(programId, "uShadowsEnabled")
        uShadowTexelSize = GLES30.glGetUniformLocation(programId, "uShadowTexelSize")
        uShadowMap = GLES30.glGetUniformLocation(programId, "uShadowMap")
        uRipples = GLES30.glGetUniformLocation(programId, "uRipples")
    }

    fun drawPuddles(
        puddles: List<MapPuddleSpec>,
        quad: GlGeometry,
        dc: DrawContext,
        vp: FloatArray,
        lightSpace: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        sunDirX: Float, sunDirY: Float, sunDirZ: Float,
        sunR: Float, sunG: Float, sunB: Float,
        skyTopR: Float, skyTopG: Float, skyTopB: Float,
        skyBotR: Float, skyBotG: Float, skyBotB: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogDensity: Float,
        timeSec: Float,
        qualityTier: Int,
        shadowsEnabled: Boolean,
        shadowMapSize: Int,
        shadowTexId: Int,
        ripplesPacked32: FloatArray
    ) {
        if (puddles.isEmpty()) return

        GLES30.glUseProgram(programId)
        GLES30.glUniformMatrix4fv(uVP, 1, false, vp, 0)
        GLES30.glUniformMatrix4fv(uLightSpace, 1, false, lightSpace, 0)
        GLES30.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES30.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(uSunColor, sunR, sunG, sunB)
        GLES30.glUniform3f(uSkyTop, skyTopR, skyTopG, skyTopB)
        GLES30.glUniform3f(uSkyBottom, skyBotR, skyBotG, skyBotB)
        GLES30.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES30.glUniform1f(uFogDensity, fogDensity)
        GLES30.glUniform1f(uTime, timeSec)
        GLES30.glUniform1i(uQualityTier, qualityTier.coerceIn(0, 3))
        GLES30.glUniform1i(uShadowsEnabled, if (shadowsEnabled) 1 else 0)
        GLES30.glUniform1f(uShadowTexelSize, 1f / shadowMapSize.coerceAtLeast(256))
        GLES30.glUniform4fv(uRipples, 8, ripplesPacked32, 0)
        GLES30.glUniform1i(uShadowMap, 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexId)

        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL)
        GLES30.glPolygonOffset(-1.5f, -1.5f)

        val halfPi = -(kotlin.math.PI * 0.5).toFloat()
        for (i in puddles.indices) {
            val p = puddles[i]
            // Slight elevation + polygon offset prevents any z-fighting with ground asphalt/concrete
            Mat4.makeTranslation(dc.model, p.x, p.y + 0.014f, p.z)
            if (p.rotY != 0f) {
                Mat4.rotateY(dc.model, p.rotY, dc.tmpMat, dc.scratch)
            }
            Mat4.rotateX(dc.model, halfPi, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, p.rx * 2f, p.rz * 2f, 1f)
            GLES30.glUniformMatrix4fv(uModel, 1, false, dc.model, 0)
            GLES30.glUniform1f(uSeed, p.seed)
            GLES30.glUniform1i(uWetnessOnly, if (p.wetnessOnly) 1 else 0)
            quad.draw()
        }

        GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    fun dispose() = GLES30.glDeleteProgram(programId)
}
