package com.lordofshadow.core.graphics.gl

import android.opengl.GLES20

/**
 * Custom GLSL ES 1.00 shaders (universal across OpenGL ES 2.0 & 3.0, minSdk 24–37, and cloud emulators).
 */
object Shadow3DShaders {

    val WORLD_VERTEX_SHADER = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform vec2 uUvScale;

        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;

        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vUv;

        void main() {
            vec4 worldPos = uModel * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWorldNormal = normalize(mat3(uModel) * aNormal);
            vUv = aTexCoord * uUvScale;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val WORLD_FRAGMENT_SHADER = """
        precision mediump float;

        uniform sampler2D uTexture;
        uniform vec4 uColor;
        uniform vec3 uEmissive;
        uniform float uMetallic;
        uniform float uRoughness;
        uniform float uUseTexture;
        uniform float uRimStrength;
        uniform vec3 uRimColor;
        uniform vec3 uCameraPos;
        uniform vec3 uMoonDir;
        uniform vec3 uMoonColor;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;

        uniform int uLightCount;
        uniform vec3 uLightPos[8];
        uniform vec3 uLightColor[8];
        uniform float uLightIntensity[8];

        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vUv;

        void main() {
            vec4 texData = texture2D(uTexture, vUv);
            vec3 texSample = mix(vec3(1.0), texData.rgb, uUseTexture);
            float texAlpha = mix(1.0, texData.a, uUseTexture);
            float outAlpha = uColor.a * texAlpha;
            if (outAlpha < 0.015) discard;
            vec3 albedo = uColor.rgb * texSample;

            vec3 N = normalize(vWorldNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);

            // Ambient sky + cool stone hemisphere fill with crisp base ambient occlusion near floor contact
            float hemi = N.y * 0.5 + 0.5;
            float baseAo = mix(0.68, 1.0, smoothstep(0.0, 0.85, vWorldPos.y + abs(N.y) * 0.9));
            vec3 lighting = albedo * mix(uAmbientColor * 0.48, uAmbientColor * 1.18, hemi) * baseAo;

            // Directional moonlight with crisp specular sheen on wet cobblestones, sharp stone edges & armor
            vec3 Lmoon = normalize(uMoonDir);
            float ndl = max(dot(N, Lmoon), 0.0);
            vec3 Hmoon = normalize(Lmoon + V);
            float shininess = mix(118.0, 12.0, uRoughness);
            float specPow = pow(max(dot(N, Hmoon), 0.0), shininess);
            float specStrength = mix(0.32, 0.98, uMetallic) * (1.0 - uRoughness * 0.62);
            lighting += (albedo * ndl * 1.18 + uMoonColor * specPow * specStrength * 0.72) * uMoonColor;

            // Dynamic flickering point lights (braziers, fire pools & violet portal)
            for (int i = 0; i < 8; i++) {
                if (i >= uLightCount) break;
                vec3 toLight = uLightPos[i] - vWorldPos;
                float dist = length(toLight);
                vec3 L = toLight / max(dist, 0.001);
                float atten = uLightIntensity[i] / (1.0 + 0.12 * dist + 0.052 * dist * dist);
                float diff = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float pSpec = pow(max(dot(N, H), 0.0), shininess * 0.90) * specStrength;
                lighting += (albedo * diff * 1.28 + uLightColor[i] * pSpec * 0.92) * uLightColor[i] * atten;
            }

            // Crisp Fresnel dark-fantasy rim lighting so silhouettes & armor ridges read sharply
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.6);
            lighting += uRimColor * fresnel * uRimStrength * 1.18;

            // Emissive runes / glowing portal / fire cores
            lighting += uEmissive;

            // Atmospheric midnight fog kept light near player so walls & models stay razor-sharp
            float camDist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-uFogDensity * max(camDist - 7.5, 0.0) * max(camDist - 7.5, 0.0) * 0.013), 0.0, 0.90);
            vec3 finalColor = mix(lighting, uFogColor, fogFactor);

            // Crisp filmic tone-mapping + balanced dark-fantasy contrast curve
            finalColor = finalColor / (finalColor + vec3(0.68));
            finalColor = pow(max(finalColor, vec3(0.0)), vec3(0.88));

            gl_FragColor = vec4(finalColor, outAlpha);
        }
    """.trimIndent()

    val PARTICLE_VERTEX_SHADER = """
        uniform mat4 uVP;
        uniform float uPointScale;

        attribute vec3 aPosition;
        attribute vec4 aColor;
        attribute float aSize;

        varying vec4 vColor;

        void main() {
            vColor = aColor;
            vec4 clipPos = uVP * vec4(aPosition, 1.0);
            gl_Position = clipPos;
            gl_PointSize = clamp(aSize * uPointScale / max(clipPos.w, 0.5), 2.0, 96.0);
        }
    """.trimIndent()

    val PARTICLE_FRAGMENT_SHADER = """
        precision mediump float;
        varying vec4 vColor;

        void main() {
            vec2 c = gl_PointCoord - vec2(0.5);
            float r = length(c);
            if (r > 0.5) discard;
            float glow = pow(clamp(1.0 - r * 2.0, 0.0, 1.0), 1.8);
            gl_FragColor = vec4(vColor.rgb * (0.8 + glow * 0.9), vColor.a * glow);
        }
    """.trimIndent()

    val SKY_VERTEX_SHADER = """
        uniform mat4 uVP;
        attribute vec3 aPosition;
        varying vec3 vDir;

        void main() {
            vDir = normalize(aPosition);
            vec4 p = uVP * vec4(aPosition, 1.0);
            gl_Position = p.xyww;
        }
    """.trimIndent()

    val SKY_FRAGMENT_SHADER = """
        precision mediump float;
        uniform vec3 uMoonDir;
        uniform float uTime;
        uniform float uIsCrypt;
        varying vec3 vDir;

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
        }

        void main() {
            vec3 dir = normalize(vDir);
            float h = clamp(dir.y, 0.0, 1.0);

            vec3 horizonPrison = vec3(0.14, 0.12, 0.24);
            vec3 zenithPrison = vec3(0.03, 0.04, 0.11);
            vec3 horizonCrypt = vec3(0.16, 0.07, 0.26);
            vec3 zenithCrypt = vec3(0.03, 0.01, 0.07);

            vec3 col = mix(
                mix(horizonPrison, horizonCrypt, uIsCrypt),
                mix(zenithPrison, zenithCrypt, uIsCrypt),
                pow(h, 0.55)
            );

            // Drifting storm cloud bands
            float cloudWave = sin(dir.x * 7.5 + uTime * 0.06) * cos(dir.z * 6.0 - uTime * 0.04);
            float cloudMask = smoothstep(-0.2, 0.8, cloudWave) * (1.0 - abs(h - 0.35) * 1.8);
            col += vec3(0.08, 0.08, 0.14) * max(cloudMask, 0.0) * (1.0 - uIsCrypt);

            // Full moon disc & luminous halo (exterior prison)
            vec3 moonD = normalize(uMoonDir);
            float moonDot = max(dot(dir, moonD), 0.0);
            float halo = pow(moonDot, 10.0) * 0.38 + pow(moonDot, 48.0) * 0.55;
            float disc = smoothstep(0.9920, 0.9942, moonDot);
            float craters = 0.86 + 0.14 * sin(dir.x * 65.0 + dir.y * 42.0) * cos(dir.z * 58.0);
            vec3 moonCol = vec3(0.84, 0.90, 1.0) * craters;
            col += (vec3(0.42, 0.48, 0.72) * halo + moonCol * disc * 1.45) * (1.0 - uIsCrypt);

            // Twinkling stars high above the courtyard
            if (h > 0.18 && uIsCrypt < 0.5) {
                vec2 starUv = floor(dir.xz / max(h, 0.15) * 90.0);
                float s = hash(starUv);
                if (s > 0.992) {
                    float twinkle = 0.5 + 0.5 * sin(uTime * 2.5 + s * 100.0);
                    col += vec3(0.75, 0.82, 1.0) * twinkle * 0.65 * (1.0 - disc);
                }
            }

            gl_FragColor = vec4(col, 1.0);
        }
    """.trimIndent()

    fun linkProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw IllegalStateException("GLSL program link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("GLSL compile failed: $log")
        }
        return shader
    }
}
