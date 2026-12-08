package com.example.strikezone.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

class SoundEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
        private const val MASTER_VOLUME = 0.72f
    }

    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<String, Int>()
    private val loadedIds = ConcurrentHashMap<Int, Boolean>()
    private val prebakingStarted = AtomicBoolean(false)

    @Volatile
    private var muted = false
    private var stepParity = 0
    private var rngSeed: Long = 42L

    fun init(context: Context) {
        if (soundPool == null) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val sp = SoundPool.Builder()
                .setMaxStreams(24)
                .setAudioAttributes(attrs)
                .build()
            sp.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedIds[sampleId] = true
                }
            }
            soundPool = sp
        }
        if (prebakingStarted.compareAndSet(false, true)) {
            val sfxDir = File(context.cacheDir, "sfx").apply { mkdirs() }
            Thread({
                prebakeCoreSounds(sfxDir)
            }, "StrikeZone-SFX-Bake").apply {
                priority = Thread.NORM_PRIORITY
                start()
            }
        }
    }

    private fun rand(): Float {
        rngSeed = (rngSeed * 1664525L + 1013904223L) and 0xFFFFFFFFL
        return rngSeed.toFloat() / 4294967296.0f
    }

    fun unlock() {
        soundPool?.autoResume()
    }

    fun start() {
        soundPool?.autoResume()
    }

    fun isMuted(): Boolean = muted

    fun setMuted(value: Boolean) {
        muted = value
        if (value) {
            soundPool?.autoPause()
        } else {
            soundPool?.autoResume()
        }
    }

    fun toggleMute(): Boolean {
        setMuted(!muted)
        return muted
    }

    fun release() {
        soundIds.clear()
        loadedIds.clear()
        soundPool?.release()
        soundPool = null
        prebakingStarted.set(false)
    }

    private fun playBuffer(key: String, gain: Float) {
        if (muted) return
        val sp = soundPool ?: return
        val id = soundIds[key] ?: return
        if (loadedIds[id] != true) return
        val vol = (gain.coerceIn(0.02f, 1.0f) * MASTER_VOLUME).coerceIn(0.01f, 1.0f)
        sp.play(id, vol, vol, 1, 0, 1.0f)
    }

    private fun registerSound(sfxDir: File, key: String, pcm: FloatArray) {
        val sp = soundPool ?: return
        val outFile = File(sfxDir, "$key.wav")
        try {
            writeWavFile(outFile, pcm)
            val id = sp.load(outFile.absolutePath, 1)
            soundIds[key] = id
        } catch (_: Exception) {
        }
    }

    private fun writeWavFile(file: File, pcm: FloatArray) {
        val numSamples = pcm.size
        val dataSize = numSamples * 2
        val byteData = ByteArray(44 + dataSize)

        // RIFF header
        byteData[0] = 'R'.code.toByte()
        byteData[1] = 'I'.code.toByte()
        byteData[2] = 'F'.code.toByte()
        byteData[3] = 'F'.code.toByte()
        writeIntLE(byteData, 4, 36 + dataSize)
        byteData[8] = 'W'.code.toByte()
        byteData[9] = 'A'.code.toByte()
        byteData[10] = 'V'.code.toByte()
        byteData[11] = 'E'.code.toByte()

        // fmt chunk
        byteData[12] = 'f'.code.toByte()
        byteData[13] = 'm'.code.toByte()
        byteData[14] = 't'.code.toByte()
        byteData[15] = ' '.code.toByte()
        writeIntLE(byteData, 16, 16)
        writeShortLE(byteData, 20, 1) // PCM
        writeShortLE(byteData, 22, 1) // Mono
        writeIntLE(byteData, 24, SAMPLE_RATE)
        writeIntLE(byteData, 28, SAMPLE_RATE * 2)
        writeShortLE(byteData, 32, 2)
        writeShortLE(byteData, 34, 16)

        // data chunk
        byteData[36] = 'd'.code.toByte()
        byteData[37] = 'a'.code.toByte()
        byteData[38] = 't'.code.toByte()
        byteData[39] = 'a'.code.toByte()
        writeIntLE(byteData, 40, dataSize)

        var idx = 44
        for (i in 0 until numSamples) {
            val clamped = pcm[i].coerceIn(-0.98f, 0.98f)
            val s = (clamped * 32767f).toInt().coerceIn(-32768, 32767)
            byteData[idx++] = (s and 0xFF).toByte()
            byteData[idx++] = ((s ushr 8) and 0xFF).toByte()
        }

        FileOutputStream(file).use { it.write(byteData) }
    }

    private fun writeIntLE(buf: ByteArray, off: Int, v: Int) {
        buf[off] = (v and 0xFF).toByte()
        buf[off + 1] = ((v ushr 8) and 0xFF).toByte()
        buf[off + 2] = ((v ushr 16) and 0xFF).toByte()
        buf[off + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun writeShortLE(buf: ByteArray, off: Int, v: Int) {
        buf[off] = (v and 0xFF).toByte()
        buf[off + 1] = ((v ushr 8) and 0xFF).toByte()
    }

    private fun prebakeCoreSounds(sfxDir: File) {
        registerSound(sfxDir, "ui", synthUiClick())
        registerSound(sfxDir, "deploy", synthDeploy())
        for (w in WeaponId.entries) {
            registerSound(sfxDir, "shot_${w.name}_1", synthShot(w, true))
            registerSound(sfxDir, "shot_${w.name}_0", synthShot(w, false))
            if (w != WeaponId.SHOTGUN) {
                registerSound(sfxDir, "reload_${w.name}", synthWeaponReload(w))
            }
        }
        registerSound(sfxDir, "shotgun_shell", synthShotgunShellInsert())
        registerSound(sfxDir, "shotgun_pump", synthShotgunPump())
        registerSound(sfxDir, "equip", synthEquip())
        registerSound(sfxDir, "empty", synthClick(1500f, 0.16f))
        registerSound(sfxDir, "hm_0_0", synthHitmarker(false, false))
        registerSound(sfxDir, "hm_1_0", synthHitmarker(true, false))
        registerSound(sfxDir, "hm_0_1", synthHitmarker(false, true))
        registerSound(sfxDir, "hm_1_1", synthHitmarker(true, true))
        registerSound(sfxDir, "body_0", synthBodyImpact(false))
        registerSound(sfxDir, "body_1", synthBodyImpact(true))
        for (m in MeleeId.entries) {
            registerSound(sfxDir, "swing_${m.name}_0", synthMeleeSwing(m, false))
            registerSound(sfxDir, "swing_${m.name}_1", synthMeleeSwing(m, true))
            registerSound(sfxDir, "mhit_${m.name}_flesh", synthMeleeHit(m, "flesh"))
            registerSound(sfxDir, "mhit_${m.name}_head", synthMeleeHit(m, "head"))
            registerSound(sfxDir, "mhit_${m.name}_wall", synthMeleeHit(m, "wall"))
        }
        registerSound(sfxDir, "hurt", synthHurt())
        registerSound(sfxDir, "step_0", synthFootstep(false, 0))
        registerSound(sfxDir, "step_1", synthFootstep(false, 1))
        registerSound(sfxDir, "step_sprint_0", synthFootstep(true, 0))
        registerSound(sfxDir, "step_sprint_1", synthFootstep(true, 1))
        registerSound(sfxDir, "step_wet_0", synthWetFootstep(false, 0))
        registerSound(sfxDir, "step_wet_1", synthWetFootstep(false, 1))
        registerSound(sfxDir, "step_wet_sprint_0", synthWetFootstep(true, 0))
        registerSound(sfxDir, "step_wet_sprint_1", synthWetFootstep(true, 1))
        registerSound(sfxDir, "land", synthLand(false))
        registerSound(sfxDir, "land_heavy", synthLand(true))
        registerSound(sfxDir, "land_wet", synthWetLand())
        registerSound(sfxDir, "slide", synthSlide())
        registerSound(sfxDir, "slide_wet", synthWetSlide())
        registerSound(sfxDir, "jump", synthJump())
        registerSound(sfxDir, "breath_light", synthBreath(false))
        registerSound(sfxDir, "breath_heavy", synthBreath(true))
        registerSound(sfxDir, "heartbeat", synthHeartbeat())
        registerSound(sfxDir, "casing", synthCasingClink())
        registerSound(sfxDir, "crystal_freeze", synthCrystalFreeze())
        registerSound(sfxDir, "crystal_crack", synthCrystalCrack())
        registerSound(sfxDir, "crystal", synthCrystalShatter())
        registerSound(sfxDir, "death", synthDeathGroan())
        registerSound(sfxDir, "win", synthMatchEnd(true))
        registerSound(sfxDir, "lose", synthMatchEnd(false))
        registerSound(sfxDir, "airdrop", synthParachuteCue())
        registerSound(sfxDir, "crate", synthCrateOpen())
        registerSound(sfxDir, "loot", synthLootPickup())
        registerSound(sfxDir, "medkit", synthMedkitHeal())
    }

    fun playShot(weapon: WeaponId, volumeScale: Float = 1.0f) {
        val localFlag = if (volumeScale > 0.5f) "1" else "0"
        playBuffer("shot_${weapon.name}_$localFlag", volumeScale)
    }

    fun playBotShot(weapon: WeaponId, distance: Float) {
        val atten = max(0.04f, 1f - distance / 58f)
        if (atten <= 0.04f) return
        playShot(weapon, atten * 0.48f)
    }

    fun playReload(weaponId: WeaponId) {
        if (weaponId == WeaponId.SHOTGUN) {
            playShotgunShellInsert()
            return
        }
        playBuffer("reload_${weaponId.name}", 0.82f)
    }

    fun playShotgunShellInsert() = playBuffer("shotgun_shell", 0.82f)
    fun playShotgunPump() = playBuffer("shotgun_pump", 0.86f)
    fun playWeaponEquip() = playBuffer("equip", 0.72f)
    fun playEmptyClick() = playBuffer("empty", 0.7f)

    fun playHitmarker(headshot: Boolean, killed: Boolean) {
        playBuffer("hm_${if (headshot) 1 else 0}_${if (killed) 1 else 0}", 0.85f)
    }

    fun playBulletBodyImpact(headshot: Boolean) {
        playBuffer("body_${if (headshot) 1 else 0}", 0.85f)
    }

    fun playMeleeSwing(meleeId: MeleeId, heavy: Boolean) {
        playBuffer("swing_${meleeId.name}_${if (heavy) 1 else 0}", 0.85f)
    }

    fun playMeleeHit(meleeId: MeleeId, hitType: String) {
        playBuffer("mhit_${meleeId.name}_$hitType", 0.85f)
    }

    fun playHurt() = playBuffer("hurt", 0.82f)

    fun playFootstep(sprinting: Boolean, waterLevel: Int = 0) {
        stepParity = 1 - stepParity
        if (waterLevel > 0) {
            val key = if (sprinting) "step_wet_sprint_$stepParity" else "step_wet_$stepParity"
            val baseGain = if (sprinting) 0.72f else 0.52f
            val gain = if (waterLevel >= 2) baseGain else baseGain * 0.65f
            playBuffer(key, gain)
            return
        }
        val key = if (sprinting) "step_sprint_$stepParity" else "step_$stepParity"
        playBuffer(key, if (sprinting) 0.56f else 0.38f)
    }

    fun playLandImpact(impactSpeed: Float = 7f, waterLevel: Int = 0) {
        val heavy = impactSpeed > 9.5f
        if (waterLevel > 0) {
            playBuffer("land_wet", if (heavy) 0.94f else if (waterLevel >= 2) 0.80f else 0.60f)
            return
        }
        playBuffer(if (heavy) "land_heavy" else "land", if (heavy) 0.86f else 0.72f)
    }

    fun playSlide(waterLevel: Int = 0) {
        playBuffer(if (waterLevel > 0) "slide_wet" else "slide", if (waterLevel >= 2) 0.86f else 0.72f)
    }
    fun playJumpTakeoff() = playBuffer("jump", 0.78f)
    fun playPlayerBreath(heavy: Boolean, volume: Float = 0.52f) =
        playBuffer(if (heavy) "breath_heavy" else "breath_light", volume)

    fun playLowHpHeartbeat(volume: Float = 0.65f) = playBuffer("heartbeat", volume)
    fun playCasingClink() = playBuffer("casing", 0.24f)
    fun playCrystalFreeze() = playBuffer("crystal_freeze", 0.85f)

    fun playCrystalCrack(distance: Float = 0f) {
        val vol = if (distance <= 0f) 0.86f else max(0.08f, (1f - distance / 46f) * 0.82f)
        if (vol <= 0.08f) return
        playBuffer("crystal_crack", vol)
    }

    fun playCrystalShatter(distance: Float = 0f) {
        val vol = if (distance <= 0f) 0.92f else max(0.08f, (1f - distance / 46f) * 0.88f)
        if (vol <= 0.08f) return
        playBuffer("crystal", vol)
    }

    fun playDeathGroan(distance: Float = 0f) {
        val vol = if (distance <= 0f) 0.85f else max(0.06f, (1f - distance / 42f) * 0.72f)
        if (vol <= 0.06f) return
        playBuffer("death", vol)
    }

    fun playUiClick() = playBuffer("ui", 0.55f)
    fun playDeploy() = playBuffer("deploy", 0.75f)
    fun playMatchEnd(victory: Boolean) = playBuffer(if (victory) "win" else "lose", 0.75f)
    fun playParachuteDropCue() = playBuffer("airdrop", 0.7f)
    fun playCrateOpen() = playBuffer("crate", 0.8f)
    fun playLootPickup() = playBuffer("loot", 0.72f)
    fun playMedkitHeal() = playBuffer("medkit", 0.75f)

    private fun makeBuf(durSec: Float): FloatArray =
        FloatArray(max(1, (SAMPLE_RATE * durSec).toInt()))

    private fun addTone(
        buf: FloatArray,
        startSec: Float,
        durSec: Float,
        f0: Float,
        f1: Float,
        amp: Float,
        wave: Int = 0
    ) {
        val startIdx = max(0, (startSec * SAMPLE_RATE).toInt())
        val len = max(1, (durSec * SAMPLE_RATE).toInt())
        val endIdx = min(buf.size, startIdx + len)
        var phase = 0.0
        val safeF0 = max(1f, f0).toDouble()
        val ratio = f1.toDouble() / safeF0
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toDouble() / len
            val freq = f0 * ratio.pow(t)
            phase += freq / SAMPLE_RATE
            val p = phase - floor(phase)
            val sample = when (wave) {
                1 -> 1.0 - 4.0 * abs(p - 0.5)
                2 -> 2.0 * p - 1.0
                3 -> if (p < 0.5) 1.0 else -1.0
                else -> sin(p * 2.0 * PI)
            }
            val env = exp(-5.2 * t)
            buf[i] += (sample * amp * env).toFloat()
        }
    }

    private fun addFilteredNoise(
        buf: FloatArray,
        startSec: Float,
        durSec: Float,
        cutoff0: Float,
        cutoff1: Float,
        amp: Float,
        highpass: Boolean = false,
        decayRate: Float = 4.8f,
        attackFrac: Float = 0.04f
    ) {
        val startIdx = max(0, (startSec * SAMPLE_RATE).toInt())
        val len = max(1, (durSec * SAMPLE_RATE).toInt())
        val endIdx = min(buf.size, startIdx + len)
        var lp = 0.0
        var prevIn = 0.0
        var hp = 0.0
        val safeC0 = max(20f, cutoff0).toDouble()
        val ratio = cutoff1.toDouble() / safeC0
        val dt = 1.0 / SAMPLE_RATE
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toDouble() / len
            val white = rand() * 2.0 - 1.0
            val fc = cutoff0 * ratio.pow(t)
            val rc = 1.0 / (2.0 * PI * fc)
            val alpha = dt / (rc + dt)
            val filtered: Double
            if (highpass) {
                hp = (1.0 - alpha) * (hp + white - prevIn)
                prevIn = white
                filtered = hp
            } else {
                lp += alpha * (white - lp)
                filtered = lp
            }
            val attack = if (attackFrac > 0f && t < attackFrac) t / attackFrac else 1.0
            val env = attack * exp(-decayRate * max(0.0, t - attackFrac))
            buf[i] += (filtered * amp * env).toFloat()
        }
    }

    private fun synthShot(w: WeaponId, isLocal: Boolean): FloatArray {
        val dur = when (w) {
            WeaponId.AWP -> 0.72f
            WeaponId.SHOTGUN -> 0.56f
            else -> 0.3f
        }
        val buf = makeBuf(dur)
        when (w) {
            WeaponId.M4A1 -> {
                addTone(buf, 0f, 0.12f, 185f, 44f, 0.62f, 1)
                addFilteredNoise(buf, 0f, 0.18f, 2200f, 380f, 0.72f, false, 5.4f)
                addFilteredNoise(buf, 0.04f, 0.24f, 900f, 240f, 0.24f, false, 3.2f)
                addTone(buf, 0.014f, 0.03f, 960f, 260f, 0.18f, 3)
            }
            WeaponId.AK47 -> {
                addTone(buf, 0f, 0.16f, 165f, 36f, 0.76f, 2)
                addFilteredNoise(buf, 0f, 0.21f, 1480f, 300f, 0.8f, false, 4.6f)
                addFilteredNoise(buf, 0.05f, 0.24f, 820f, 210f, 0.26f, false, 3.0f)
                addTone(buf, 0.02f, 0.036f, 720f, 310f, 0.18f, 3)
            }
            WeaponId.AK47_MYTHIC -> {
                addTone(buf, 0f, 0.18f, 175f, 32f, 0.78f, 2)
                addTone(buf, 0f, 0.14f, 1950f, 460f, 0.3f, 1)
                addTone(buf, 0.01f, 0.2f, 2640f, 1480f, 0.16f, 0)
                addFilteredNoise(buf, 0f, 0.22f, 1850f, 360f, 0.78f)
            }
            WeaponId.AKS_TACTICAL -> {
                addTone(buf, 0f, 0.11f, 210f, 52f, 0.56f, 1)
                addFilteredNoise(buf, 0f, 0.13f, 1380f, 310f, 0.46f, false, 6.2f)
                addTone(buf, 0.012f, 0.028f, 1080f, 420f, 0.18f, 3)
            }
            WeaponId.SHOTGUN -> {
                addTone(buf, 0f, 0.3f, 130f, 24f, 0.96f, 0)
                addFilteredNoise(buf, 0f, 0.42f, 3400f, 220f, 0.96f, false, 3.6f)
                if (isLocal) {
                    addTone(buf, 0.32f, 0.045f, 640f, 270f, 0.24f, 3)
                    addTone(buf, 0.43f, 0.045f, 910f, 390f, 0.26f, 3)
                }
            }
            WeaponId.DEAGLE -> {
                addTone(buf, 0f, 0.19f, 255f, 40f, 0.84f, 1)
                addFilteredNoise(buf, 0f, 0.26f, 2800f, 440f, 0.88f)
                addTone(buf, 0.024f, 0.038f, 1520f, 620f, 0.22f, 3)
            }
            WeaponId.AWP -> {
                addTone(buf, 0f, 0.38f, 145f, 26f, 0.96f, 0)
                addFilteredNoise(buf, 0f, 0.65f, 4200f, 240f, 0.92f, false, 3.2f)
                if (isLocal) {
                    addTone(buf, 0.36f, 0.045f, 1140f, 480f, 0.2f, 3)
                    addTone(buf, 0.49f, 0.045f, 840f, 350f, 0.22f, 3)
                }
            }
            WeaponId.P90 -> {
                addTone(buf, 0f, 0.06f, 290f, 86f, 0.42f, 1)
                addFilteredNoise(buf, 0f, 0.09f, 3100f, 880f, 0.5f)
            }
            WeaponId.MP5 -> {
                addTone(buf, 0f, 0.075f, 235f, 72f, 0.46f, 1)
                addFilteredNoise(buf, 0f, 0.1f, 2500f, 680f, 0.5f)
            }
        }
        return buf
    }

    private fun synthClick(freq: Float, amp: Float): FloatArray {
        val buf = makeBuf(0.05f)
        addTone(buf, 0f, 0.045f, freq, freq * 0.45f, amp, 3)
        return buf
    }

    private fun synthWeaponReload(weapon: WeaponId): FloatArray {
        val dur = GameConstants.WEAPONS[weapon]?.reloadTime ?: 2.0f
        val buf = makeBuf(dur)
        when (weapon) {
            WeaponId.M4A1 -> {
                addTone(buf, dur * 0.14f, 0.035f, 920f, 410f, 0.25f, 3)
                addFilteredNoise(buf, dur * 0.16f, 0.16f, 1600f, 700f, 0.24f)
                addTone(buf, dur * 0.56f, 0.045f, 460f, 210f, 0.34f, 3)
                addFilteredNoise(buf, dur * 0.57f, 0.09f, 1100f, 480f, 0.22f)
                addTone(buf, dur * 0.63f, 0.035f, 1180f, 560f, 0.26f, 3)
                addFilteredNoise(buf, dur * 0.74f, 0.11f, 2200f, 1300f, 0.26f, true)
                addTone(buf, dur * 0.77f, 0.04f, 1080f, 520f, 0.25f, 3)
                addTone(buf, dur * 0.86f, 0.045f, 1480f, 640f, 0.34f, 3)
            }
            WeaponId.AK47, WeaponId.AKS_TACTICAL -> {
                addTone(buf, dur * 0.13f, 0.04f, 740f, 310f, 0.28f, 3)
                addFilteredNoise(buf, dur * 0.16f, 0.18f, 1250f, 460f, 0.28f)
                addTone(buf, dur * 0.5f, 0.045f, 620f, 280f, 0.24f, 3)
                addTone(buf, dur * 0.58f, 0.055f, 310f, 130f, 0.42f, 2)
                addFilteredNoise(buf, dur * 0.58f, 0.1f, 950f, 350f, 0.28f)
                addFilteredNoise(buf, dur * 0.74f, 0.13f, 1900f, 950f, 0.32f, true)
                addTone(buf, dur * 0.76f, 0.045f, 890f, 390f, 0.28f, 3)
                addTone(buf, dur * 0.85f, 0.05f, 1220f, 490f, 0.36f, 3)
            }
            WeaponId.AK47_MYTHIC -> {
                addTone(buf, dur * 0.12f, 0.09f, 1760f, 880f, 0.22f, 0)
                addFilteredNoise(buf, dur * 0.15f, 0.2f, 2400f, 900f, 0.22f, true)
                addTone(buf, dur * 0.54f, 0.16f, 660f, 1320f, 0.24f, 1)
                addTone(buf, dur * 0.58f, 0.18f, 2217f, 2640f, 0.18f, 0)
                addTone(buf, dur * 0.59f, 0.05f, 320f, 140f, 0.34f, 2)
                addFilteredNoise(buf, dur * 0.74f, 0.14f, 3200f, 1600f, 0.26f, true)
                addTone(buf, dur * 0.83f, 0.2f, 1480f, 2960f, 0.2f, 0)
                addTone(buf, dur * 0.85f, 0.05f, 1320f, 540f, 0.3f, 3)
            }
            WeaponId.MP5 -> {
                addTone(buf, dur * 0.14f, 0.035f, 880f, 390f, 0.24f, 3)
                addFilteredNoise(buf, dur * 0.16f, 0.14f, 1700f, 750f, 0.22f)
                addTone(buf, dur * 0.55f, 0.045f, 440f, 210f, 0.32f, 3)
                addTone(buf, dur * 0.61f, 0.035f, 1040f, 510f, 0.24f, 3)
                addTone(buf, dur * 0.77f, 0.055f, 260f, 95f, 0.42f, 1)
                addFilteredNoise(buf, dur * 0.77f, 0.08f, 2600f, 1100f, 0.36f)
                addTone(buf, dur * 0.81f, 0.045f, 1680f, 760f, 0.36f, 3)
            }
            WeaponId.P90 -> {
                addTone(buf, dur * 0.12f, 0.035f, 1280f, 640f, 0.22f, 3)
                addFilteredNoise(buf, dur * 0.15f, 0.24f, 2100f, 1150f, 0.22f)
                addFilteredNoise(buf, dur * 0.48f, 0.18f, 1350f, 2200f, 0.2f)
                addTone(buf, dur * 0.62f, 0.045f, 520f, 230f, 0.34f, 3)
                addTone(buf, dur * 0.66f, 0.035f, 1460f, 720f, 0.28f, 3)
                addFilteredNoise(buf, dur * 0.78f, 0.1f, 2000f, 1200f, 0.22f, true)
                addTone(buf, dur * 0.85f, 0.04f, 1350f, 610f, 0.3f, 3)
            }
            WeaponId.DEAGLE -> {
                addTone(buf, dur * 0.13f, 0.03f, 1320f, 620f, 0.24f, 3)
                addFilteredNoise(buf, dur * 0.15f, 0.12f, 2400f, 1200f, 0.2f, true)
                addTone(buf, dur * 0.56f, 0.04f, 540f, 240f, 0.34f, 3)
                addTone(buf, dur * 0.61f, 0.03f, 1520f, 780f, 0.26f, 3)
                addTone(buf, dur * 0.77f, 0.04f, 1180f, 520f, 0.28f, 3)
                addTone(buf, dur * 0.85f, 0.045f, 1740f, 760f, 0.38f, 3)
                addFilteredNoise(buf, dur * 0.85f, 0.07f, 2800f, 1400f, 0.26f)
            }
            WeaponId.AWP -> {
                addTone(buf, dur * 0.12f, 0.045f, 620f, 260f, 0.3f, 3)
                addFilteredNoise(buf, dur * 0.15f, 0.2f, 1100f, 420f, 0.26f)
                addTone(buf, dur * 0.54f, 0.06f, 260f, 110f, 0.44f, 2)
                addTone(buf, dur * 0.58f, 0.04f, 940f, 440f, 0.28f, 3)
                addTone(buf, dur * 0.72f, 0.038f, 1240f, 560f, 0.28f, 3)
                addFilteredNoise(buf, dur * 0.76f, 0.11f, 1850f, 900f, 0.26f, true)
                addTone(buf, dur * 0.84f, 0.045f, 880f, 370f, 0.3f, 3)
                addTone(buf, dur * 0.9f, 0.045f, 1120f, 480f, 0.34f, 3)
            }
            WeaponId.SHOTGUN -> return synthShotgunShellInsert()
        }
        return buf
    }

    private fun synthShotgunShellInsert(): FloatArray {
        val buf = makeBuf(0.32f)
        addTone(buf, 0.02f, 0.032f, 1240f, 540f, 0.28f, 3)
        addTone(buf, 0.09f, 0.085f, 235f, 82f, 0.46f, 1)
        addFilteredNoise(buf, 0.08f, 0.11f, 1450f, 520f, 0.3f)
        addTone(buf, 0.2f, 0.035f, 1520f, 680f, 0.3f, 3)
        return buf
    }

    private fun synthShotgunPump(): FloatArray {
        val buf = makeBuf(0.38f)
        addFilteredNoise(buf, 0.02f, 0.12f, 1800f, 880f, 0.3f, true)
        addTone(buf, 0.04f, 0.045f, 680f, 290f, 0.34f, 3)
        addFilteredNoise(buf, 0.18f, 0.13f, 2100f, 750f, 0.34f)
        addTone(buf, 0.2f, 0.055f, 960f, 380f, 0.42f, 3)
        addTone(buf, 0.22f, 0.09f, 220f, 75f, 0.36f, 1)
        return buf
    }

    private fun synthEquip(): FloatArray {
        val buf = makeBuf(0.36f)
        addFilteredNoise(buf, 0f, 0.2f, 900f, 420f, 0.22f)
        addTone(buf, 0.18f, 0.04f, 960f, 430f, 0.22f, 3)
        addTone(buf, 0.29f, 0.04f, 1320f, 590f, 0.26f, 3)
        return buf
    }

    private fun synthHitmarker(headshot: Boolean, killed: Boolean): FloatArray {
        val buf = makeBuf(0.24f)
        addTone(buf, 0f, 0.055f, if (headshot) 2100f else 1450f, if (headshot) 1100f else 720f, 0.36f, 0)
        if (headshot) addTone(buf, 0f, 0.14f, 2900f, 2400f, 0.26f, 1)
        if (killed) addTone(buf, 0.02f, 0.18f, 160f, 55f, 0.42f, 0)
        return buf
    }

    private fun synthBodyImpact(headshot: Boolean): FloatArray {
        val buf = makeBuf(0.12f)
        addTone(buf, 0f, 0.085f, if (headshot) 195f else 148f, 42f, 0.64f, 1)
        addFilteredNoise(buf, 0f, 0.095f, if (headshot) 1350f else 880f, 240f, 0.74f)
        if (headshot) addFilteredNoise(buf, 0f, 0.085f, 2750f, 1900f, 0.62f, true)
        return buf
    }

    private fun synthMeleeSwing(m: MeleeId, heavy: Boolean): FloatArray {
        val dur = if (heavy) 0.26f else 0.19f
        val buf = makeBuf(dur)
        val f0 = when (m) {
            MeleeId.WRENCH -> if (heavy) 520f else 680f
            MeleeId.KATANA -> if (heavy) 1850f else 2300f
            MeleeId.KNIFE -> if (heavy) 1600f else 2100f
        }
        val f1 = when (m) {
            MeleeId.WRENCH -> 170f
            MeleeId.KATANA -> 520f
            MeleeId.KNIFE -> 640f
        }
        addFilteredNoise(buf, 0f, dur, f0, f1, if (heavy) 0.58f else 0.42f)
        return buf
    }

    private fun synthMeleeHit(m: MeleeId, hitType: String): FloatArray {
        val buf = makeBuf(0.22f)
        if (hitType == "wall") {
            val freq = when (m) {
                MeleeId.WRENCH -> 460f
                MeleeId.KATANA -> 1780f
                MeleeId.KNIFE -> 1420f
            }
            addTone(buf, 0f, 0.045f, freq, freq * 0.45f, 0.36f, 3)
            addTone(buf, 0.015f, 0.045f, freq * 1.45f, freq * 0.65f, 0.22f, 3)
            return buf
        }
        addTone(
            buf,
            0f,
            if (m == MeleeId.WRENCH) 0.18f else 0.11f,
            if (m == MeleeId.WRENCH) 140f else 185f,
            34f,
            0.8f,
            1
        )
        addFilteredNoise(
            buf,
            0f,
            0.13f,
            if (m == MeleeId.WRENCH) 680f else 2100f,
            if (m == MeleeId.WRENCH) 190f else 580f,
            0.72f
        )
        if (hitType == "head" || m == MeleeId.WRENCH) {
            addTone(buf, 0f, 0.04f, if (hitType == "head") 1950f else 620f, 320f, 0.28f, 3)
        }
        return buf
    }

    private fun synthHurt(): FloatArray {
        val buf = makeBuf(0.18f)
        addTone(buf, 0f, 0.14f, 165f, 75f, 0.34f, 1)
        addFilteredNoise(buf, 0f, 0.16f, 720f, 240f, 0.52f)
        return buf
    }

    private fun synthFootstep(sprinting: Boolean, parity: Int): FloatArray {
        val buf = makeBuf(0.12f)
        addTone(buf, 0f, 0.065f, if (parity == 0) 98f else 88f, 38f, if (sprinting) 0.34f else 0.2f, 0)
        addFilteredNoise(buf, 0f, 0.09f, if (parity == 0) 560f else 480f, 180f, if (sprinting) 0.36f else 0.22f)
        if (sprinting) addFilteredNoise(buf, 0.02f, 0.08f, 1600f, 900f, 0.14f, true)
        return buf
    }

    private fun synthLand(heavy: Boolean): FloatArray {
        val buf = makeBuf(if (heavy) 0.28f else 0.21f)
        addTone(buf, 0f, 0.19f, if (heavy) 115f else 98f, 30f, if (heavy) 0.62f else 0.44f, 0)
        addTone(buf, 0.028f, 0.12f, 82f, 28f, if (heavy) 0.4f else 0.26f, 1)
        addFilteredNoise(buf, 0f, 0.17f, 640f, 160f, if (heavy) 0.48f else 0.34f)
        addFilteredNoise(buf, 0.015f, 0.14f, 1550f, 820f, if (heavy) 0.22f else 0.14f, true)
        if (heavy) addTone(buf, 0.01f, 0.15f, 145f, 88f, 0.26f, 2)
        return buf
    }

    private fun synthWetFootstep(sprinting: Boolean, parity: Int): FloatArray {
        val dur = if (sprinting) 0.24f else 0.19f
        val buf = makeBuf(dur)
        val pitchShift = if (parity == 0) 1.0f else 0.91f
        // Muted damp boot sole slap
        addTone(buf, 0f, 0.055f, 132f * pitchShift, 48f, if (sprinting) 0.32f else 0.20f, 0)
        // Quick hollow water-cavity plop sweep
        addTone(buf, 0.008f, 0.048f, 340f * pitchShift, 760f * pitchShift, if (sprinting) 0.16f else 0.11f, 0)
        // Primary liquid splash burst (sweeping upward then relaxing)
        addFilteredNoise(buf, 0.0f, if (sprinting) 0.11f else 0.085f, 920f * pitchShift, 2650f * pitchShift, if (sprinting) 0.52f else 0.36f, false, 3.2f, 0.08f)
        // Crisp high-frequency water spray & droplet scatter tail
        addFilteredNoise(buf, 0.018f, dur - 0.024f, 3200f * pitchShift, 1350f * pitchShift, if (sprinting) 0.44f else 0.29f, true, 3.8f, 0.05f)
        addFilteredNoise(buf, 0.055f, dur - 0.065f, 4100f * pitchShift, 2100f * pitchShift, if (sprinting) 0.22f else 0.13f, true, 4.4f)
        return buf
    }

    private fun synthWetLand(): FloatArray {
        val buf = makeBuf(0.36f)
        addTone(buf, 0f, 0.15f, 118f, 34f, 0.52f, 0)
        addTone(buf, 0.01f, 0.07f, 290f, 820f, 0.22f, 0)
        addFilteredNoise(buf, 0f, 0.22f, 840f, 2900f, 0.66f, false, 2.8f, 0.06f)
        addFilteredNoise(buf, 0.02f, 0.31f, 3600f, 1180f, 0.54f, true, 3.2f, 0.04f)
        addFilteredNoise(buf, 0.09f, 0.24f, 4400f, 1950f, 0.28f, true, 3.8f)
        return buf
    }

    private fun synthSlide(): FloatArray {
        val buf = makeBuf(0.56f)
        addTone(buf, 0f, 0.14f, 130f, 52f, 0.28f, 0)
        addFilteredNoise(buf, 0f, 0.52f, 1650f, 340f, 0.44f, false, 3.2f, 0.06f)
        addFilteredNoise(buf, 0.02f, 0.42f, 2600f, 1150f, 0.2f, true, 3.6f)
        return buf
    }

    private fun synthWetSlide(): FloatArray {
        val buf = makeBuf(0.60f)
        addTone(buf, 0f, 0.14f, 128f, 48f, 0.30f, 0)
        addFilteredNoise(buf, 0f, 0.54f, 2200f, 680f, 0.58f, false, 2.8f, 0.05f)
        addFilteredNoise(buf, 0.015f, 0.50f, 3900f, 1450f, 0.46f, true, 3.0f, 0.04f)
        return buf
    }

    private fun synthJump(): FloatArray {
        val buf = makeBuf(0.22f)
        addTone(buf, 0f, 0.1f, 138f, 64f, 0.36f, 0)
        addTone(buf, 0.02f, 0.13f, 158f, 118f, 0.18f, 1)
        addFilteredNoise(buf, 0f, 0.16f, 580f, 1850f, 0.28f, false, 4.2f)
        addFilteredNoise(buf, 0.03f, 0.15f, 920f, 620f, 0.2f, false, 4.8f, 0.15f)
        return buf
    }

    private fun synthBreath(heavy: Boolean): FloatArray {
        val dur = if (heavy) 0.72f else 0.58f
        val buf = makeBuf(dur)
        val inDur = if (heavy) 0.25f else 0.2f
        val exStart = inDur + 0.04f
        val exDur = dur - exStart
        addFilteredNoise(buf, 0f, inDur, 480f, 920f, if (heavy) 0.34f else 0.2f, false, 2.0f, 0.32f)
        addFilteredNoise(buf, exStart, exDur, if (heavy) 840f else 680f, 310f, if (heavy) 0.42f else 0.25f, false, 2.6f, 0.18f)
        if (heavy) addTone(buf, exStart + 0.02f, exDur * 0.7f, 155f, 115f, 0.09f, 1)
        return buf
    }

    private fun synthHeartbeat(): FloatArray {
        val buf = makeBuf(0.46f)
        addTone(buf, 0f, 0.13f, 64f, 36f, 0.52f, 0)
        addTone(buf, 0.18f, 0.15f, 54f, 32f, 0.4f, 0)
        return buf
    }

    private fun synthCasingClink(): FloatArray {
        val buf = makeBuf(0.11f)
        addTone(buf, 0f, 0.06f, 4280f, 3920f, 0.22f, 0)
        addTone(buf, 0.038f, 0.05f, 4720f, 4450f, 0.14f, 0)
        return buf
    }

    private fun synthCrystalFreeze(): FloatArray {
        val buf = makeBuf(0.38f)
        addTone(buf, 0f, 0.2f, 220f, 64f, 0.36f, 0)
        addTone(buf, 0f, 0.24f, 1760f, 2637.02f, 0.2f, 0)
        addTone(buf, 0.03f, 0.26f, 2637.02f, 3520f, 0.16f, 1)
        addTone(buf, 0.07f, 0.25f, 3520f, 4698.63f, 0.14f, 0)
        addFilteredNoise(buf, 0f, 0.3f, 3800f, 5200f, 0.22f, true, 4.2f)
        return buf
    }

    private fun synthCrystalCrack(): FloatArray {
        val buf = makeBuf(0.45f)
        val snapTimes = floatArrayOf(0f, 0.1f, 0.2f, 0.3f, 0.38f)
        snapTimes.forEachIndexed { idx, t ->
            val f = 1480f + idx * 340f
            addTone(buf, t, 0.055f, f, f * 0.42f, 0.26f + idx * 0.03f, 3)
            addFilteredNoise(buf, t, 0.075f, 3200f, 1400f, 0.24f + idx * 0.03f, true)
        }
        addTone(buf, 0.04f, 0.4f, 440f, 1320f, 0.18f, 1)
        addTone(buf, 0.08f, 0.36f, 880f, 2217.46f, 0.16f, 0)
        return buf
    }

    private fun synthCrystalShatter(): FloatArray {
        val buf = makeBuf(0.58f)
        addTone(buf, 0f, 0.26f, 195f, 38f, 0.5f, 0)
        val chimes = floatArrayOf(2217.46f, 2793.83f, 3322.44f, 3951.07f, 4434.92f, 5274.04f)
        chimes.forEachIndexed { idx, freq ->
            addTone(buf, idx * 0.022f, 0.3f, freq, freq * 0.88f, 0.22f, 1)
        }
        val tinkles = floatArrayOf(3135.96f, 4186.01f, 3729.31f, 4698.63f)
        tinkles.forEachIndexed { idx, freq ->
            addTone(buf, 0.18f + idx * 0.075f, 0.14f, freq, freq * 0.94f, 0.11f, 0)
        }
        addFilteredNoise(buf, 0f, 0.44f, 3200f, 1600f, 0.32f, true)
        return buf
    }

    private fun synthDeathGroan(): FloatArray {
        val buf = makeBuf(0.62f)
        addTone(buf, 0f, 0.54f, 145f, 80f, 0.42f, 2)
        addFilteredNoise(buf, 0f, 0.56f, 920f, 420f, 0.22f)
        addTone(buf, 0.34f, 0.2f, 88f, 30f, 0.52f, 0)
        return buf
    }

    private fun synthUiClick(): FloatArray {
        val buf = makeBuf(0.045f)
        addTone(buf, 0f, 0.04f, 980f, 520f, 0.16f, 0)
        return buf
    }

    private fun synthDeploy(): FloatArray {
        val buf = makeBuf(0.42f)
        floatArrayOf(220f, 330f, 440f).forEachIndexed { idx, f ->
            addTone(buf, idx * 0.07f, 0.25f, f, f, 0.2f, 1)
        }
        return buf
    }

    private fun synthMatchEnd(victory: Boolean): FloatArray {
        val buf = makeBuf(0.95f)
        val notes = if (victory) {
            floatArrayOf(392f, 493.88f, 587.33f, 783.99f)
        } else {
            floatArrayOf(330f, 293.66f, 246.94f, 196f)
        }
        notes.forEachIndexed { idx, f ->
            addTone(buf, idx * 0.13f, 0.44f, f, f, 0.18f, 1)
        }
        return buf
    }

    private fun synthParachuteCue(): FloatArray {
        val buf = makeBuf(0.35f)
        addTone(buf, 0f, 0.18f, 660f, 660f, 0.18f, 0)
        addTone(buf, 0.11f, 0.18f, 880f, 880f, 0.18f, 0)
        return buf
    }

    private fun synthCrateOpen(): FloatArray {
        val buf = makeBuf(0.45f)
        addTone(buf, 0f, 0.04f, 780f, 360f, 0.28f, 3)
        addTone(buf, 0.08f, 0.04f, 1020f, 460f, 0.26f, 3)
        addFilteredNoise(buf, 0.06f, 0.35f, 550f, 1600f, 0.26f)
        return buf
    }

    private fun synthLootPickup(): FloatArray {
        val buf = makeBuf(0.16f)
        addTone(buf, 0f, 0.04f, 1180f, 520f, 0.2f, 3)
        addTone(buf, 0.02f, 0.12f, 520f, 980f, 0.18f, 1)
        return buf
    }

    private fun synthMedkitHeal(): FloatArray {
        val buf = makeBuf(0.95f)
        addFilteredNoise(buf, 0f, 0.55f, 1800f, 1400f, 0.16f, true)
        floatArrayOf(440f, 554.37f, 659.25f).forEachIndexed { idx, f ->
            addTone(buf, 0.25f + idx * 0.12f, 0.35f, f, f, 0.18f, 0)
        }
        return buf
    }
}
