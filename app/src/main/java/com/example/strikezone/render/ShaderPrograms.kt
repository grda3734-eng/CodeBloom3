package com.example.strikezone.render

import android.opengl.GLES30
import android.util.Log

internal object GlShaderCompiler {
    fun linkProgram(vertSrc: String, fragSrc: String, tag: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc, "$tag-VS")
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc, "$tag-FS")
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val status = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("StrikeZoneGL", "Program link failed ($tag): ${GLES30.glGetProgramInfoLog(prog)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String, tag: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("StrikeZoneGL", "Shader compile failed ($tag): ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}

class SkyProgram {
    val programId: Int
    private val uInvProj: Int
    private val uCamWorld: Int
    private val uSunDir: Int
    private val uSkyTop: Int
    private val uSkyBottom: Int
    private val uFogColor: Int
    private val uSunColor: Int
    private val uTime: Int
    private val uCloudCoverage: Int
    private val uHighDetail: Int

    init {
        val vs = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 position;
            layout(location = 1) in vec3 normal;
            layout(location = 2) in vec2 uv;
            out vec2 vNdc;
            void main() {
                vNdc = position.xy * 2.0;
                gl_Position = vec4(vNdc, 0.9999, 1.0);
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision highp float;
            in vec2 vNdc;
            uniform mat4 uInvProj;
            uniform mat4 uCamWorld;
            uniform vec3 uSunDir;
            uniform vec3 uSkyTop;
            uniform vec3 uSkyBottom;
            uniform vec3 uFogColor;
            uniform vec3 uSunColor;
            uniform float uTime;
            uniform float uCloudCoverage;
            uniform int uHighDetail;
            out vec4 fragColor;

            const mat2 OCT_ROT = mat2(0.80, -0.60, 0.60, 0.80);

            float hash21(vec2 p) {
                p = fract(p * vec2(127.1, 311.7));
                p += dot(p, p + 34.53);
                return fract(p.x * p.y);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                float a = hash21(i);
                float b = hash21(i + vec2(1.0, 0.0));
                float c = hash21(i + vec2(0.0, 1.0));
                float d = hash21(i + vec2(1.0, 1.0));
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }

            float fbmClouds(vec2 p, int octaves) {
                float sum = 0.0;
                float amp = 0.52;
                float norm = 0.0;
                for (int i = 0; i < 5; i++) {
                    if (i >= octaves) break;
                    sum += amp * vnoise(p);
                    norm += amp;
                    p = OCT_ROT * p * 2.04 + vec2(11.7, 27.3);
                    amp *= 0.49;
                }
                return sum / max(0.001, norm);
            }

            // Curved planetary atmosphere shell intersection for natural horizon compression
            float domeIntersectDist(float rayY, float layerHeight) {
                float rEarth = 32.0;
                float rLayer = rEarth + layerHeight;
                float b = rEarth * max(rayY, 0.002);
                return sqrt(b * b + (rLayer * rLayer - rEarth * rEarth)) - b;
            }

            // Henyey-Greenstein phase function for realistic Mie & silver-lining scattering
            float hgPhase(float cosTheta, float g) {
                float g2 = g * g;
                float denom = max(0.002, 1.0 + g2 - 2.0 * g * cosTheta);
                return (1.0 - g2) / (4.0 * 3.14159 * pow(denom, 1.5));
            }

            float sampleCumulus(vec2 uv, float t, float coverage, int octaves) {
                // Slow primary wind drift + gentle secondary billowing evolution
                vec2 windA = vec2(0.011, 0.0045) * t;
                vec2 windB = vec2(-0.004, 0.0025) * t;

                // Subtle domain warp for organic cumulus puffs
                vec2 warp = vec2(
                    vnoise(uv * 0.48 + windB + vec2(3.1, 7.4)),
                    vnoise(uv * 0.48 - windB + vec2(19.2, 5.8))
                ) - 0.5;
                vec2 q = uv + windA + warp * 0.65;

                // Macro weather fronts so sky has open clear patches and natural cloud clusters
                float macro = vnoise(q * 0.30 + vec2(4.2, 9.6));
                float base = fbmClouds(q * 0.88, octaves);
                // Billowy puffy shaping (soft ridges like real cumulus tops)
                float billow = 1.0 - abs(vnoise(q * 1.95 + windB * 1.4) * 2.0 - 1.0);
                float shape = mix(base, billow, 0.24) * (0.64 + 0.56 * macro);

                float threshold = mix(0.76, 0.38, clamp(coverage, 0.0, 1.0));
                float density = smoothstep(threshold, threshold + 0.30, shape);

                // Erode thin wispy edges with fine detail when in high detail mode
                if (octaves >= 4) {
                    float wisp = vnoise(q * 4.4 - windA * 0.35);
                    density = smoothstep(0.06, 0.92, density - (1.0 - wisp) * 0.17 * (1.0 - density));
                }
                return clamp(density, 0.0, 1.0);
            }

            float sampleCirrus(vec2 uv, float t) {
                // High-altitude feathery ice-crystal streaks drifting slower in offset direction
                vec2 wind = vec2(0.0052, -0.0018) * t;
                vec2 stretched = vec2(uv.x * 0.42 + uv.y * 0.16, uv.y * 1.38 - uv.x * 0.22);
                vec2 q = stretched + wind;
                float n1 = vnoise(q * 0.72);
                float n2 = vnoise(OCT_ROT * q * 1.85 + vec2(n1 * 1.4, -n1 * 0.9));
                float n3 = vnoise(q * 3.6 + vec2(2.4, 8.1));
                float streak = n1 * 0.45 + n2 * 0.38 + n3 * 0.17;
                return smoothstep(0.60, 0.86, streak) * 0.46;
            }

            void main() {
                vec4 clipPos = vec4(vNdc, -1.0, 1.0);
                vec4 viewRay = uInvProj * clipPos;
                vec3 worldDir = normalize((uCamWorld * vec4(normalize(viewRay.xyz / viewRay.w), 0.0)).xyz);
                vec3 sunDir = normalize(uSunDir);

                // Linearize map sky colors for physically balanced scattering & ACES mapping
                vec3 topLin = pow(max(uSkyTop, vec3(0.001)), vec3(1.85)) * 1.35;
                vec3 botLin = pow(max(uSkyBottom, vec3(0.001)), vec3(1.65)) * 1.25;
                vec3 sunLin = pow(max(uSunColor, vec3(0.001)), vec3(1.45));
                vec3 fogLin = uFogColor; // Matches PbrProgram fog space exactly

                float h = worldDir.y;
                float hPos = max(0.0, h);
                float sunElev = clamp(sunDir.y, 0.0, 1.0);
                float sunDot = max(0.0, dot(worldDir, sunDir));
                float rawSunDot = dot(worldDir, sunDir);

                // 1. Physically-inspired Rayleigh atmospheric gradient
                // Curved optical air-mass: deeper cobalt/azure near zenith, luminous pale haze near horizon
                float zenithCurve = pow(hPos, 0.46);
                vec3 deepZenith = topLin * vec3(0.68, 0.78, 1.08);
                vec3 midSky = mix(botLin, topLin, zenithCurve);
                vec3 sky = mix(midSky, deepZenith, smoothstep(0.32, 0.98, hPos));

                // Horizon belt scatter (warm glow toward sun azimuth, crisp cool mist away from sun)
                float horizonBand = exp(-hPos * 7.2);
                vec2 dirXZ = normalize(worldDir.xz + vec2(1e-5));
                vec2 sunXZ = normalize(sunDir.xz + vec2(1e-5));
                float azimuthSun = max(0.0, dot(dirXZ, sunXZ));
                float goldenFactor = mix(1.0, 0.38, smoothstep(0.12, 0.65, sunElev));
                vec3 warmHorizon = sunLin * mix(vec3(1.0, 0.88, 0.70), vec3(1.08, 0.72, 0.42), goldenFactor);
                sky += warmHorizon * horizonBand * (0.14 + 0.44 * pow(azimuthSun, 2.4)) * (0.45 + 0.55 * goldenFactor);

                // Subtle anti-solar Belt of Venus warmth/coolness on opposite horizon
                float antiSun = max(0.0, -dot(dirXZ, sunXZ));
                sky = mix(sky, botLin * vec3(0.92, 0.94, 1.02), horizonBand * antiSun * 0.22);

                // Mie forward scattering aureole in the atmosphere around the sun
                float mieWide = hgPhase(rawSunDot, 0.48) * 0.48;
                float mieMid = hgPhase(rawSunDot, 0.78) * 0.34;
                float mieTight = hgPhase(rawSunDot, 0.935) * 0.28;
                float aboveHorizonMask = smoothstep(-0.08, 0.08, h);
                vec3 sunHaloCol = mix(sunLin, vec3(1.0, 0.95, 0.86), 0.35);
                sky += sunHaloCol * (mieWide + mieMid * 0.85 + mieTight * 0.55) * aboveHorizonMask;

                // 2. High-altitude cirrus + low/mid volumetric-lit cumulus clouds
                float cloudOccAtRay = 0.0;
                if (h > 0.001) {
                    float horizonFade = smoothstep(0.005, 0.14, h);
                    float distFadeFar = smoothstep(0.002, 0.075, h);

                    // High-altitude feathery cirrus layer (subtle parallax)
                    if (uHighDetail == 1) {
                        float dHigh = domeIntersectDist(h, 5.4);
                        vec2 uvHigh = worldDir.xz * (dHigh * 0.052);
                        float cirrus = sampleCirrus(uvHigh, uTime) * (0.55 + 0.45 * uCloudCoverage);
                        cirrus *= horizonFade;
                        if (cirrus > 0.002) {
                            float cirrusPhase = 0.75 + 0.85 * pow(sunDot, 5.0);
                            vec3 cirrusCol = mix(botLin * 1.15, sunLin * 1.55, 0.52) * cirrusPhase;
                            sky = mix(sky, cirrusCol, cirrus * 0.62);
                            cloudOccAtRay = max(cloudOccAtRay, cirrus * 0.35);
                        }
                    }

                    // Main puffy cumulus cloud layer on curved dome
                    float dLow = domeIntersectDist(h, 2.05);
                    vec2 uvLow = worldDir.xz * (dLow * 0.125);
                    int octs = (uHighDetail == 1) ? 5 : 3;
                    float dens = sampleCumulus(uvLow, uTime, uCloudCoverage, octs);

                    if (dens > 0.003) {
                        // Directional 3-tap self-shadowing march toward the sun
                        vec2 sunStep = sunXZ * mix(0.24, 0.10, sunElev);
                        float occ = 0.0;
                        occ += sampleCumulus(uvLow + sunStep * 0.55, uTime, uCloudCoverage, max(2, octs - 2)) * 0.48;
                        occ += sampleCumulus(uvLow + sunStep * 1.25, uTime, uCloudCoverage, max(2, octs - 2)) * 0.34;
                        if (uHighDetail == 1) {
                            occ += sampleCumulus(uvLow + sunStep * 2.20, uTime, uCloudCoverage, 2) * 0.22;
                        }

                        // Beer-Lambert light transmittance + soft powder scattering
                        float lightEnergy = exp(-occ * 1.65);
                        float powder = 1.0 - exp(-dens * 2.8);
                        float litFactor = clamp(lightEnergy * (0.48 + 0.62 * powder), 0.12, 1.25);

                        // Forward-scattering silver lining around cloud rims near the sun
                        float silverPhase = hgPhase(rawSunDot, 0.76) * 0.55 + pow(sunDot, 12.0) * 0.95;
                        float edgeRim = (1.0 - dens * 0.72) * exp(-occ * 0.85);
                        vec3 silverLining = sunLin * vec3(1.15, 1.06, 0.94) * silverPhase * edgeRim * 0.85;

                        // Natural cloud palette: crisp sunlit crests + soft cool sky-lit undersides
                        vec3 cloudShadowCol = mix(topLin * 0.58 + botLin * 0.32, fogLin * 0.78, 0.38);
                        // Slight warm bounce on low-sun maps (e.g., Cargo golden hour)
                        cloudShadowCol = mix(cloudShadowCol, cloudShadowCol * vec3(0.95, 0.92, 1.04), 0.4);
                        vec3 cloudLitCol = mix(vec3(1.18, 1.18, 1.20), sunLin * 1.55, 0.58 + 0.22 * goldenFactor);

                        vec3 cloudCol = mix(cloudShadowCol, cloudLitCol, clamp(litFactor, 0.0, 1.0));
                        cloudCol += silverLining;

                        // Atmospheric perspective blends distant horizon clouds smoothly into sky haze
                        vec3 horizonTint = mix(botLin, warmHorizon * 0.92, pow(azimuthSun, 2.0) * 0.38 * goldenFactor);
                        cloudCol = mix(horizonTint, cloudCol, smoothstep(0.01, 0.22, h));

                        float alpha = clamp(dens * 0.94, 0.0, 0.95) * distFadeFar;
                        sky = mix(sky, cloudCol, alpha);
                        cloudOccAtRay = clamp(cloudOccAtRay + alpha * (0.72 + 0.28 * dens), 0.0, 0.96);
                    }
                }

                // 3. Natural limb-darkened Sun disk + optical corona + subtle glare rays
                float sunVis = (1.0 - cloudOccAtRay * 0.92) * aboveHorizonMask;
                if (sunDot > 0.88) {
                    // Subtle limb-darkened solar disc (~0.65 deg apparent radius)
                    float diskEdge = smoothstep(0.99915, 0.99968, rawSunDot);
                    float diskCore = smoothstep(0.99950, 0.99992, rawSunDot);
                    vec3 diskCol = mix(sunLin * vec3(1.4, 1.05, 0.72), vec3(4.2, 4.0, 3.65), diskCore);
                    sky += diskCol * diskEdge * (2.6 * sunVis);

                    // Hot inner corona (partially shines through thin clouds for realism)
                    float corona = pow(sunDot, 180.0) * 1.15 + pow(sunDot, 42.0) * 0.32;
                    sky += sunHaloCol * corona * mix(0.28, 1.0, sunVis);

                    // Very gentle soft optical diffraction rays around the sun
                    if (uHighDetail == 1 && sunDot > 0.94) {
                        vec3 sunRight = normalize(cross(vec3(0.0, 1.0, 0.0), sunDir));
                        vec3 sunUp = cross(sunDir, sunRight);
                        vec3 off = worldDir - sunDir * rawSunDot;
                        float ang = atan(dot(off, sunUp), dot(off, sunRight));
                        float rays = pow(abs(cos(ang * 3.0 + 0.35)), 8.0) * 0.55
                                   + pow(abs(cos(ang * 6.0 - 0.50)), 14.0) * 0.45;
                        float rayFalloff = pow(sunDot, 95.0) * (1.0 - diskEdge * 0.5);
                        sky += sunHaloCol * rays * rayFalloff * 0.36 * sunVis;
                    }
                }

                // 4. Seamless transition below horizon into world fog color (matches PbrProgram)
                float belowBlend = smoothstep(-0.14, 0.032, h);
                vec3 lowerHaze = mix(fogLin * 0.82, fogLin, smoothstep(-0.26, 0.0, h));
                sky = mix(lowerHaze, sky, belowBlend);

                // ACES Filmic tone mapping + gamma + subtle dither to prevent 8-bit banding
                vec3 x = max(sky, vec3(0.0));
                vec3 mapped = clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
                vec3 srgb = pow(mapped, vec3(1.0 / 2.2));
                float dither = (hash21(gl_FragCoord.xy + fract(uTime)) - 0.5) / 255.0;
                fragColor = vec4(clamp(srgb + dither, 0.0, 1.0), 1.0);
            }
        """.trimIndent()

        programId = GlShaderCompiler.linkProgram(vs, fs, "Sky")
        uInvProj = GLES30.glGetUniformLocation(programId, "uInvProj")
        uCamWorld = GLES30.glGetUniformLocation(programId, "uCamWorld")
        uSunDir = GLES30.glGetUniformLocation(programId, "uSunDir")
        uSkyTop = GLES30.glGetUniformLocation(programId, "uSkyTop")
        uSkyBottom = GLES30.glGetUniformLocation(programId, "uSkyBottom")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uSunColor = GLES30.glGetUniformLocation(programId, "uSunColor")
        uTime = GLES30.glGetUniformLocation(programId, "uTime")
        uCloudCoverage = GLES30.glGetUniformLocation(programId, "uCloudCoverage")
        uHighDetail = GLES30.glGetUniformLocation(programId, "uHighDetail")
    }

    fun setUniforms(
        invProj: FloatArray,
        camWorld: FloatArray,
        sunDirX: Float, sunDirY: Float, sunDirZ: Float,
        skyTopR: Float, skyTopG: Float, skyTopB: Float,
        skyBotR: Float, skyBotG: Float, skyBotB: Float,
        fogR: Float, fogG: Float, fogB: Float,
        sunR: Float = 1f, sunG: Float = 0.94f, sunB: Float = 0.82f,
        timeSec: Float = 0f,
        cloudCoverage: Float = 0.48f,
        highDetail: Boolean = true
    ) {
        GLES30.glUseProgram(programId)
        GLES30.glUniformMatrix4fv(uInvProj, 1, false, invProj, 0)
        GLES30.glUniformMatrix4fv(uCamWorld, 1, false, camWorld, 0)
        GLES30.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(uSkyTop, skyTopR, skyTopG, skyTopB)
        GLES30.glUniform3f(uSkyBottom, skyBotR, skyBotG, skyBotB)
        GLES30.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES30.glUniform3f(uSunColor, sunR, sunG, sunB)
        GLES30.glUniform1f(uTime, timeSec)
        GLES30.glUniform1f(uCloudCoverage, cloudCoverage)
        GLES30.glUniform1i(uHighDetail, if (highDetail) 1 else 0)
    }

    fun dispose() = GLES30.glDeleteProgram(programId)
}

class ShadowProgram {
    val programId: Int
    private val uLightSpace: Int
    private val uModel: Int

    init {
        val vs = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 position;
            layout(location = 1) in vec3 normal;
            layout(location = 2) in vec2 uv;
            uniform mat4 uLightSpace;
            uniform mat4 uModel;
            void main() {
                gl_Position = uLightSpace * uModel * vec4(position, 1.0);
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision highp float;
            void main() {}
        """.trimIndent()

        programId = GlShaderCompiler.linkProgram(vs, fs, "Shadow")
        uLightSpace = GLES30.glGetUniformLocation(programId, "uLightSpace")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
    }

    fun setLightSpace(lightSpace: FloatArray) {
        GLES30.glUseProgram(programId)
        GLES30.glUniformMatrix4fv(uLightSpace, 1, false, lightSpace, 0)
    }

    fun setModel(model: FloatArray) {
        GLES30.glUniformMatrix4fv(uModel, 1, false, model, 0)
    }

    fun dispose() = GLES30.glDeleteProgram(programId)
}

class PbrProgram {
    val programId: Int
    private val uVP: Int
    private val uModel: Int
    private val uNormalMatrix: Int
    private val uLightSpace: Int
    private val uCameraPos: Int
    private val uSunDir: Int
    private val uSunColor: Int
    private val uSkyColor: Int
    private val uGroundColor: Int
    private val uFogColor: Int
    private val uFogDensity: Int
    private val uMap: Int
    private val uPbrMap: Int
    private val uShadowMap: Int
    private val uTint: Int
    private val uEmissive: Int
    private val uOpacity: Int
    private val uMetalness: Int
    private val uRoughness: Int
    private val uBumpScale: Int
    private val uShadowsEnabled: Int
    private val uIsWater: Int
    private val uTime: Int
    private val uMuzzlePos: Int
    private val uMuzzleColor: Int

    init {
        val vs = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 position;
            layout(location = 1) in vec3 normal;
            layout(location = 2) in vec2 uv;

            uniform mat4 uVP;
            uniform mat4 uModel;
            uniform mat3 uNormalMatrix;
            uniform mat4 uLightSpace;

            out vec2 vUv;
            out vec3 vNormal;
            out vec3 vWorldPos;
            out vec4 vLightSpacePos;

            void main() {
                vec4 wp = uModel * vec4(position, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(uNormalMatrix * normal);
                vUv = uv;
                vLightSpacePos = uLightSpace * wp;
                gl_Position = uVP * wp;
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision highp float;

            in vec2 vUv;
            in vec3 vNormal;
            in vec3 vWorldPos;
            in vec4 vLightSpacePos;

            uniform sampler2D uMap;
            uniform sampler2D uPbrMap;
            uniform sampler2D uShadowMap;
            uniform vec3 uCameraPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyColor;
            uniform vec3 uGroundColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uTint;
            uniform vec3 uEmissive;
            uniform float uOpacity;
            uniform float uMetalness;
            uniform float uRoughness;
            uniform float uBumpScale;
            uniform int uShadowsEnabled;
            uniform int uIsWater;
            uniform float uTime;
            uniform vec3 uMuzzlePos;
            uniform vec3 uMuzzleColor;

            out vec4 fragColor;

            vec3 perturbNormal(vec3 N, vec3 V, vec2 texcoord, vec2 normalXY) {
                vec3 dp1 = dFdx(-V);
                vec3 dp2 = dFdy(-V);
                vec2 duv1 = dFdx(texcoord);
                vec2 duv2 = dFdy(texcoord);
                vec3 dp2perp = cross(dp2, N);
                vec3 dp1perp = cross(N, dp1);
                vec3 T = dp2perp * duv1.x + dp1perp * duv2.x;
                vec3 B = dp2perp * duv1.y + dp1perp * duv2.y;
                float invmax = inversesqrt(max(dot(T, T), dot(B, B)) + 1e-6);
                vec2 nxy = (normalXY * 2.0 - 1.0) * uBumpScale;
                float nz = sqrt(max(0.01, 1.0 - dot(nxy, nxy)));
                mat3 tbn = mat3(T * invmax, B * invmax, N);
                return normalize(tbn * vec3(nxy, nz));
            }

            float computeShadow(vec3 N, vec3 L) {
                if (uShadowsEnabled == 0) return 1.0;
                vec3 proj = vLightSpacePos.xyz / max(0.0001, vLightSpacePos.w);
                proj = proj * 0.5 + 0.5;
                if (proj.z > 1.0 || proj.x < 0.0 || proj.x > 1.0 || proj.y < 0.0 || proj.y > 1.0) return 1.0;
                float bias = max(0.0009, 0.0032 * (1.0 - max(0.0, dot(N, L))));
                float texel = 1.0 / 1024.0;
                float shadow = 0.0;
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        float d = texture(uShadowMap, proj.xy + vec2(float(x), float(y)) * texel).r;
                        shadow += (proj.z - bias > d) ? 0.34 : 1.0;
                    }
                }
                return shadow / 9.0;
            }

            void main() {
                vec2 sampleUv = vUv;
                if (uIsWater == 1) {
                    sampleUv += vec2(uTime * 0.035, uTime * 0.022);
                }

                vec4 texel = texture(uMap, sampleUv);
                vec4 pbrSample = texture(uPbrMap, sampleUv);
                vec3 albedoSrgb = texel.rgb * uTint;
                vec3 albedo = pow(max(albedoSrgb, vec3(0.0001)), vec3(2.2));

                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 N0 = normalize(vNormal);
                if (!gl_FrontFacing) N0 = -N0;
                vec3 N = (uBumpScale > 0.01) ? perturbNormal(N0, V, sampleUv, pbrSample.xy) : N0;

                float rough = clamp(uRoughness * (0.50 + pbrSample.z * 0.90), 0.05, 0.99);
                float ao = mix(0.46, 1.0, pbrSample.w);

                vec3 L = normalize(uSunDir);
                vec3 H = normalize(L + V);
                float ndotl = max(0.0, dot(N, L));
                float ndotv = max(0.001, dot(N, V));
                float ndoth = max(0.0, dot(N, H));

                vec3 F0 = mix(vec3(0.04), albedo, uMetalness);
                float fresnelPow = pow(1.0 - max(0.0, dot(H, V)), 5.0);
                vec3 F = F0 + (1.0 - F0) * fresnelPow;

                float alpha = rough * rough;
                float a2 = alpha * alpha;
                float denom = ndoth * ndoth * (a2 - 1.0) + 1.0;
                float D = a2 / max(0.001, 3.14159 * denom * denom);
                float k = (rough + 1.0);
                k = (k * k) / 8.0;
                float G = (ndotl / (ndotl * (1.0 - k) + k)) * (ndotv / (ndotv * (1.0 - k) + k));
                vec3 spec = (D * G * F) / max(0.001, 4.0 * ndotl * ndotv);

                vec3 kD = (vec3(1.0) - F) * (1.0 - uMetalness);
                vec3 diff = kD * albedo / 3.14159;

                float shadow = computeShadow(N0, L);
                float specOcc = mix(0.48, 1.0, pbrSample.w);
                vec3 direct = (diff + spec * specOcc) * uSunColor * ndotl * shadow;

                // Hemisphere + cavity-occluded rim specular environment
                float hemi = N.y * 0.5 + 0.5;
                vec3 env = mix(uGroundColor, uSkyColor, hemi);
                vec3 ambient = env * albedo * 0.86 * ao;
                vec3 refl = F0 * env * (1.0 - rough * 0.72) * 0.62 * specOcc;

                // Dynamic Muzzle Light
                vec3 pToLight = uMuzzlePos - vWorldPos;
                float distSq = dot(pToLight, pToLight);
                float mAtten = 1.0 / (1.0 + distSq * 0.22);
                vec3 mL = normalize(pToLight + vec3(0.0001));
                float mNdotL = max(0.0, dot(N, mL));
                vec3 muzzleLit = albedo * uMuzzleColor * mNdotL * mAtten * 2.2;

                vec3 color = ambient + direct + refl + muzzleLit + uEmissive;

                if (uFogDensity > 0.0001) {
                    float dist = length(uCameraPos - vWorldPos);
                    float fogFactor = clamp(1.0 - exp(-uFogDensity * uFogDensity * dist * dist), 0.0, 0.92);
                    color = mix(color, uFogColor, fogFactor);
                }

                // ACES Filmic tone mapping & gamma
                vec3 mapped = clamp((color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14), 0.0, 1.0);
                vec3 outSrgb = pow(mapped, vec3(1.0 / 2.2));
                fragColor = vec4(outSrgb, uOpacity * texel.a);
            }
        """.trimIndent()

        programId = GlShaderCompiler.linkProgram(vs, fs, "Pbr")
        uVP = GLES30.glGetUniformLocation(programId, "uVP")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
        uNormalMatrix = GLES30.glGetUniformLocation(programId, "uNormalMatrix")
        uLightSpace = GLES30.glGetUniformLocation(programId, "uLightSpace")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uSunDir = GLES30.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES30.glGetUniformLocation(programId, "uSunColor")
        uSkyColor = GLES30.glGetUniformLocation(programId, "uSkyColor")
        uGroundColor = GLES30.glGetUniformLocation(programId, "uGroundColor")
        uFogColor = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uMap = GLES30.glGetUniformLocation(programId, "uMap")
        uPbrMap = GLES30.glGetUniformLocation(programId, "uPbrMap")
        uShadowMap = GLES30.glGetUniformLocation(programId, "uShadowMap")
        uTint = GLES30.glGetUniformLocation(programId, "uTint")
        uEmissive = GLES30.glGetUniformLocation(programId, "uEmissive")
        uOpacity = GLES30.glGetUniformLocation(programId, "uOpacity")
        uMetalness = GLES30.glGetUniformLocation(programId, "uMetalness")
        uRoughness = GLES30.glGetUniformLocation(programId, "uRoughness")
        uBumpScale = GLES30.glGetUniformLocation(programId, "uBumpScale")
        uShadowsEnabled = GLES30.glGetUniformLocation(programId, "uShadowsEnabled")
        uIsWater = GLES30.glGetUniformLocation(programId, "uIsWater")
        uTime = GLES30.glGetUniformLocation(programId, "uTime")
        uMuzzlePos = GLES30.glGetUniformLocation(programId, "uMuzzlePos")
        uMuzzleColor = GLES30.glGetUniformLocation(programId, "uMuzzleColor")
    }

    fun beginFrame(
        vp: FloatArray,
        lightSpace: FloatArray,
        camX: Float, camY: Float, camZ: Float,
        sunDirX: Float, sunDirY: Float, sunDirZ: Float,
        sunR: Float, sunG: Float, sunB: Float,
        skyR: Float, skyG: Float, skyB: Float,
        gndR: Float, gndG: Float, gndB: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogDensity: Float,
        shadowsEnabled: Boolean,
        shadowTexId: Int,
        timeSec: Float,
        muzzleX: Float, muzzleY: Float, muzzleZ: Float,
        muzzleR: Float, muzzleG: Float, muzzleB: Float
    ) {
        GLES30.glUseProgram(programId)
        GLES30.glUniformMatrix4fv(uVP, 1, false, vp, 0)
        GLES30.glUniformMatrix4fv(uLightSpace, 1, false, lightSpace, 0)
        GLES30.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES30.glUniform3f(uSunDir, sunDirX, sunDirY, sunDirZ)
        GLES30.glUniform3f(uSunColor, sunR, sunG, sunB)
        GLES30.glUniform3f(uSkyColor, skyR, skyG, skyB)
        GLES30.glUniform3f(uGroundColor, gndR, gndG, gndB)
        GLES30.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES30.glUniform1f(uFogDensity, fogDensity)
        GLES30.glUniform1i(uShadowsEnabled, if (shadowsEnabled) 1 else 0)
        GLES30.glUniform1f(uTime, timeSec)
        GLES30.glUniform3f(uMuzzlePos, muzzleX, muzzleY, muzzleZ)
        GLES30.glUniform3f(uMuzzleColor, muzzleR, muzzleG, muzzleB)
        GLES30.glUniform1i(uMap, 0)
        GLES30.glUniform1i(uPbrMap, 1)
        GLES30.glUniform1i(uShadowMap, 2)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowTexId)
    }

    fun setObject(
        model: FloatArray,
        normalMat3: FloatArray,
        albedoTexId: Int,
        pbrTexId: Int,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f,
        emissiveR: Float = 0f, emissiveG: Float = 0f, emissiveB: Float = 0f,
        opacity: Float = 1f,
        metalness: Float = 0.1f,
        roughness: Float = 0.7f,
        bumpScale: Float = 0.25f,
        isWater: Boolean = false
    ) {
        GLES30.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES30.glUniformMatrix3fv(uNormalMatrix, 1, false, normalMat3, 0)
        GLES30.glUniform3f(uTint, tintR, tintG, tintB)
        GLES30.glUniform3f(uEmissive, emissiveR, emissiveG, emissiveB)
        GLES30.glUniform1f(uOpacity, opacity)
        GLES30.glUniform1f(uMetalness, metalness)
        GLES30.glUniform1f(uRoughness, roughness)
        GLES30.glUniform1f(uBumpScale, bumpScale)
        GLES30.glUniform1i(uIsWater, if (isWater) 1 else 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, albedoTexId)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, pbrTexId)
    }

    fun dispose() = GLES30.glDeleteProgram(programId)
}

class UnlitProgram {
    val programId: Int
    private val uVP: Int
    private val uModel: Int
    private val uMap: Int
    private val uColor: Int
    private val uOpacity: Int

    init {
        val vs = """
            #version 300 es
            precision highp float;
            layout(location = 0) in vec3 position;
            layout(location = 1) in vec3 normal;
            layout(location = 2) in vec2 uv;
            uniform mat4 uVP;
            uniform mat4 uModel;
            out vec2 vUv;
            void main() {
                vUv = uv;
                gl_Position = uVP * uModel * vec4(position, 1.0);
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision highp float;
            in vec2 vUv;
            uniform sampler2D uMap;
            uniform vec3 uColor;
            uniform float uOpacity;
            out vec4 fragColor;
            void main() {
                vec4 t = texture(uMap, vUv);
                float a = t.a * uOpacity;
                if (a < 0.015) discard;
                fragColor = vec4(t.rgb * uColor, a);
            }
        """.trimIndent()

        programId = GlShaderCompiler.linkProgram(vs, fs, "Unlit")
        uVP = GLES30.glGetUniformLocation(programId, "uVP")
        uModel = GLES30.glGetUniformLocation(programId, "uModel")
        uMap = GLES30.glGetUniformLocation(programId, "uMap")
        uColor = GLES30.glGetUniformLocation(programId, "uColor")
        uOpacity = GLES30.glGetUniformLocation(programId, "uOpacity")
    }

    fun begin(vp: FloatArray) {
        GLES30.glUseProgram(programId)
        GLES30.glUniformMatrix4fv(uVP, 1, false, vp, 0)
        GLES30.glUniform1i(uMap, 0)
    }

    fun setObject(model: FloatArray, texId: Int, r: Float, g: Float, b: Float, opacity: Float) {
        GLES30.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES30.glUniform3f(uColor, r, g, b)
        GLES30.glUniform1f(uOpacity, opacity)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
    }

    fun dispose() = GLES30.glDeleteProgram(programId)
}
