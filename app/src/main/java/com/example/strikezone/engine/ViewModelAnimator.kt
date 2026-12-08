package com.example.strikezone.engine

import com.example.strikezone.model.GameConstants
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object ViewModelAnimator {
    private val piF = PI.toFloat()
    private var prevMeleeTimer = 0f
    private var meleeComboParity = 0

    private fun easeOutCubic(t: Float): Float {
        val c = Math3D.clamp(t, 0f, 1f)
        val inv = 1f - c
        return 1f - inv * inv * inv
    }

    private fun easeInOutSine(t: Float): Float {
        val c = Math3D.clamp(t, 0f, 1f)
        return 0.5f - 0.5f * cos(c * piF)
    }

    private fun easeInQuad(t: Float): Float {
        val c = Math3D.clamp(t, 0f, 1f)
        return c * c
    }

    fun compute(
        prev: ViewModelAnimState,
        activeSlot: Int,
        activeWeapon: WeaponId,
        selectedMelee: MeleeId,
        walkWeight: Float,
        walkBobTime: Float,
        sprintBlend: Float,
        adsBlend: Float,
        idleBreathTime: Float,
        landingDip: Float,
        lookSwayX: Float,
        lookSwayY: Float,
        isGrounded: Boolean,
        playerVelY: Float,
        weaponKickZ: Float,
        weaponKickRotX: Float,
        slideTimer: Float,
        allowAds: Boolean,
        isSwapping: Boolean,
        swapTimer: Float,
        swapDuration: Float,
        isReloading: Boolean,
        reloadTimer: Float,
        shotgunReloadStage: Int,
        shotgunStageTimer: Float,
        shotgunStageDuration: Float,
        meleeAttackTimer: Float,
        meleeAttackDuration: Float,
        meleeAttackHeavy: Boolean,
        isHealing: Boolean,
        healTimer: Float,
        tmpMagGrab: Vec3
    ): ViewModelAnimState {
        val swayAtten = 1f - adsBlend * 0.78f

        if (activeSlot == 3) {
            val wAmp = walkWeight
            val swayX = cos(walkBobTime) * 0.016f * wAmp
            val swayY = abs(sin(walkBobTime)) * 0.02f * wAmp
            val breathY = sin(idleBreathTime * 1.9f) * 0.0025f
            val healBob = if (isHealing) {
                sin(
                    Math3D.clamp(1f - healTimer / GameConstants.MEDKIT_USE_DURATION, 0f, 1f) *
                        piF * 3f
                ) * 0.018f
            } else 0f

            return prev.copy(
                visible = true,
                slot = 3,
                weaponId = activeWeapon,
                meleeId = selectedMelee,
                posX = WeaponMounts.MEDKIT_HIP_OFFSET.x + swayX + lookSwayX * 0.55f,
                posY = WeaponMounts.MEDKIT_HIP_OFFSET.y -
                    (swayY + breathY - landingDip * 0.25f - healBob) +
                    (if (isHealing) 0.025f else 0f) +
                    lookSwayY * 0.55f,
                posZ = WeaponMounts.MEDKIT_HIP_OFFSET.z + (if (isHealing) 0.04f else 0f),
                rotX = (if (isHealing) 0.14f else 0f) - lookSwayY * 0.7f,
                rotY = (if (isHealing) sin(idleBreathTime * 6f) * 0.05f else 0f) + lookSwayX * 0.9f,
                rotZ = sin(walkBobTime) * 0.03f * wAmp - lookSwayX * 0.6f,
                leftHandGrip = LeftHandGripPose.MEDKIT_CRADLE,
                triggerPull = 0f
            )
        }

        if (activeSlot == 2) {
            // Detect a fresh melee swing to alternate light attack combo direction naturally
            if (meleeAttackTimer > prevMeleeTimer + 0.02f && !meleeAttackHeavy) {
                meleeComboParity = (meleeComboParity + 1) and 1
            }
            prevMeleeTimer = meleeAttackTimer

            val mount = WeaponMounts.MELEE_MOUNTS.getValue(selectedMelee)
            val wAmp = walkWeight
            val swayX = cos(walkBobTime) * (0.018f + sprintBlend * 0.026f) * wAmp
            val swayY = abs(sin(walkBobTime)) * (0.021f + sprintBlend * 0.028f) * wAmp
            // Subtle figure-8 idle breathing so the weapon feels alive in the operator's hands
            val breathX = sin(idleBreathTime * 0.95f) * 0.0022f
            val breathY = sin(idleBreathTime * 1.9f) * 0.0032f
            val breathRoll = cos(idleBreathTime * 0.95f) * 0.012f

            // Weapon-specific athletic sprint tuck offsets
            val sprintOffX = when (selectedMelee) {
                MeleeId.KATANA -> 0.025f
                MeleeId.KNIFE -> -0.055f
                MeleeId.WRENCH -> -0.025f
            } * sprintBlend
            val sprintOffY = when (selectedMelee) {
                MeleeId.KATANA -> -0.045f
                MeleeId.KNIFE -> -0.028f
                MeleeId.WRENCH -> -0.036f
            } * sprintBlend
            val sprintOffZ = when (selectedMelee) {
                MeleeId.KATANA -> 0.03f
                else -> 0.02f
            } * sprintBlend

            val sprintRotX = when (selectedMelee) {
                MeleeId.KATANA -> -0.18f
                MeleeId.KNIFE -> 0.14f
                MeleeId.WRENCH -> -0.10f
            } * sprintBlend
            val sprintRotY = when (selectedMelee) {
                MeleeId.KATANA -> -0.28f
                MeleeId.KNIFE -> 0.36f
                MeleeId.WRENCH -> 0.24f
            } * sprintBlend
            val sprintRotZ = when (selectedMelee) {
                MeleeId.KATANA -> -0.22f
                MeleeId.KNIFE -> -0.18f
                MeleeId.WRENCH -> -0.12f
            } * sprintBlend

            var px = mount.hipOffset.x + swayX + breathX + sprintOffX
            var py = mount.hipOffset.y - (swayY + breathY - landingDip * 0.28f) + sprintOffY
            var pz = mount.hipOffset.z + sprintOffZ

            val slideCant = if (slideTimer > 0f) 0.28f else 0f
            val walkRoll = sin(walkBobTime) * 0.038f * wAmp
            val walkPitch = cos(walkBobTime * 2f) * 0.022f * wAmp

            var extraRotX = 0f
            var extraRotY = 0f
            var extraRotZ = 0f
            var guardRecoil = 0f
            var guardDrop = 0f

            if (isSwapping) {
                val sp = Math3D.clamp(1f - swapTimer / swapDuration, 0f, 1f)
                if (sp < 0.30f) {
                    val easeDown = easeInQuad(sp / 0.30f)
                    py -= 0.30f * easeDown
                    extraRotX = -0.58f * easeDown
                    extraRotZ = 0.24f * easeDown
                    guardDrop = 0.24f * easeDown
                } else {
                    val up = (sp - 0.30f) / 0.70f
                    val lift = easeOutCubic(min(1f, up / 0.62f))
                    val settle = sin(Math3D.clamp((up - 0.45f) / 0.55f, 0f, 1f) * piF) * 0.09f
                    py -= 0.30f * (1f - lift)
                    extraRotX = -0.46f * (1f - lift) + settle
                    extraRotY = -0.22f * (1f - lift)
                    extraRotZ = (if (selectedMelee == MeleeId.KATANA) -0.32f else 0.30f) * sin(up * piF)
                    guardDrop = 0.24f * (1f - lift)
                }
            } else if (meleeAttackTimer > 0f) {
                val swingP = Math3D.clamp(1f - meleeAttackTimer / max(0.01f, meleeAttackDuration), 0f, 1f)
                val backhand = meleeComboParity == 1

                when (selectedMelee) {
                    MeleeId.KNIFE -> {
                        if (meleeAttackHeavy) {
                            // Heavy Tactical Lunge Stab: coiled pullback -> explosive forward thrust -> hit-stop -> pull-out
                            val chamber = when {
                                swingP < 0.22f -> easeInOutSine(swingP / 0.22f)
                                swingP < 0.38f -> 1f - easeOutCubic((swingP - 0.22f) / 0.16f)
                                else -> 0f
                            }
                            val thrust = when {
                                swingP < 0.20f -> 0f
                                swingP < 0.40f -> easeOutCubic((swingP - 0.20f) / 0.20f)
                                swingP < 0.54f -> 1f // crisp impact hold
                                else -> 1f - easeInOutSine((swingP - 0.54f) / 0.46f)
                            }
                            val twist = if (swingP in 0.42f..0.72f) {
                                sin(((swingP - 0.42f) / 0.30f) * piF) * 0.22f
                            } else 0f

                            px += 0.055f * chamber - 0.105f * thrust
                            py += 0.032f * chamber - 0.025f * thrust
                            pz += 0.075f * chamber - 0.26f * thrust
                            extraRotX = 0.18f * chamber - 0.34f * thrust
                            extraRotY = -0.26f * chamber - 0.14f * thrust
                            extraRotZ = -0.28f * chamber + 0.62f * thrust + twist
                            guardRecoil = thrust * 0.9f
                        } else if (!backhand) {
                            // Light Hit 0: Fast Forehand Diagonal Snap-Slash (high-right -> low-left)
                            val wind = when {
                                swingP < 0.16f -> easeInOutSine(swingP / 0.16f)
                                swingP < 0.32f -> 1f - easeOutCubic((swingP - 0.16f) / 0.16f)
                                else -> 0f
                            }
                            val slash = when {
                                swingP < 0.14f -> 0f
                                swingP < 0.36f -> easeOutCubic((swingP - 0.14f) / 0.22f)
                                swingP < 0.48f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.48f) / 0.52f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.12f) / 0.34f, 0f, 1f) * piF)

                            px += 0.07f * wind - 0.24f * slash
                            py += 0.05f * wind - 0.075f * slash
                            pz += 0.035f * wind - 0.15f * arcFwd
                            extraRotX = 0.22f * wind - 0.36f * slash
                            extraRotY = -0.44f * wind + 1.08f * slash
                            extraRotZ = -0.32f * wind + 0.86f * slash
                            guardRecoil = slash * 0.72f
                        } else {
                            // Light Hit 1: Quick Backhand Return Slash (low-left -> mid-right)
                            val tuck = when {
                                swingP < 0.18f -> easeInOutSine(swingP / 0.18f)
                                swingP < 0.36f -> 1f - easeOutCubic((swingP - 0.18f) / 0.18f)
                                else -> 0f
                            }
                            val whip = when {
                                swingP < 0.16f -> 0f
                                swingP < 0.38f -> easeOutCubic((swingP - 0.16f) / 0.22f)
                                swingP < 0.50f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.50f) / 0.50f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.14f) / 0.34f, 0f, 1f) * piF)

                            px -= 0.18f * tuck - 0.11f * whip
                            py -= 0.06f * tuck - 0.045f * whip
                            pz += 0.03f * tuck - 0.14f * arcFwd
                            extraRotX = -0.24f * tuck + 0.12f * whip
                            extraRotY = 0.78f * tuck - 0.62f * whip
                            extraRotZ = 0.72f * tuck - 0.74f * whip
                            guardRecoil = (tuck * 0.4f + whip * 0.65f)
                        }
                    }
                    MeleeId.WRENCH -> {
                        if (meleeAttackHeavy) {
                            // Heavy Overhead Skull-Crusher Slam with tactile impact bounce
                            val windup = when {
                                swingP < 0.28f -> easeInOutSine(swingP / 0.28f)
                                swingP < 0.44f -> 1f - easeOutCubic((swingP - 0.28f) / 0.16f)
                                else -> 0f
                            }
                            val smash = when {
                                swingP < 0.26f -> 0f
                                swingP < 0.46f -> easeOutCubic((swingP - 0.26f) / 0.20f)
                                swingP < 0.60f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.60f) / 0.40f)
                            }
                            val bounce = if (swingP in 0.46f..0.62f) {
                                sin(((swingP - 0.46f) / 0.16f) * piF) * 0.14f
                            } else 0f

                            px -= 0.06f * windup + 0.09f * smash
                            py += 0.16f * windup - 0.19f * smash + 0.025f * bounce
                            pz += 0.055f * windup - 0.19f * smash
                            extraRotX = 0.68f * windup - 1.56f * smash + bounce
                            extraRotY = -0.14f * windup + 0.22f * smash
                            extraRotZ = 0.16f * windup + 0.24f * smash
                            guardRecoil = smash * 0.95f
                        } else if (!backhand) {
                            // Light Hit 0: Heavy Horizontal Brawler Bash (right -> left)
                            val wind = when {
                                swingP < 0.21f -> easeInOutSine(swingP / 0.21f)
                                swingP < 0.38f -> 1f - easeOutCubic((swingP - 0.21f) / 0.17f)
                                else -> 0f
                            }
                            val bash = when {
                                swingP < 0.19f -> 0f
                                swingP < 0.43f -> easeOutCubic((swingP - 0.19f) / 0.24f)
                                swingP < 0.56f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.56f) / 0.44f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.18f) / 0.36f, 0f, 1f) * piF)

                            px += 0.09f * wind - 0.26f * bash
                            py += 0.045f * wind - 0.07f * bash
                            pz += 0.045f * wind - 0.16f * arcFwd
                            extraRotX = 0.20f * wind - 0.48f * bash
                            extraRotY = -0.48f * wind + 0.98f * bash
                            extraRotZ = -0.36f * wind + 1.04f * bash
                            guardRecoil = bash * 0.80f
                        } else {
                            // Light Hit 1: Diagonal Backhand Crack (low-left -> high-right)
                            val tuck = when {
                                swingP < 0.21f -> easeInOutSine(swingP / 0.21f)
                                swingP < 0.39f -> 1f - easeOutCubic((swingP - 0.21f) / 0.18f)
                                else -> 0f
                            }
                            val crack = when {
                                swingP < 0.19f -> 0f
                                swingP < 0.43f -> easeOutCubic((swingP - 0.19f) / 0.24f)
                                swingP < 0.56f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.56f) / 0.44f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.18f) / 0.36f, 0f, 1f) * piF)

                            px -= 0.19f * tuck - 0.12f * crack
                            py -= 0.075f * tuck - 0.055f * crack
                            pz += 0.04f * tuck - 0.15f * arcFwd
                            extraRotX = -0.32f * tuck + 0.18f * crack
                            extraRotY = 0.72f * tuck - 0.56f * crack
                            extraRotZ = 0.80f * tuck - 0.68f * crack
                            guardRecoil = (tuck * 0.35f + crack * 0.72f)
                        }
                    }
                    MeleeId.KATANA -> {
                        if (meleeAttackHeavy) {
                            // Jodan-no-kamae Two-Handed Overhead Vertical Cleave
                            val lift = when {
                                swingP < 0.27f -> easeInOutSine(swingP / 0.27f)
                                swingP < 0.43f -> 1f - easeOutCubic((swingP - 0.27f) / 0.16f)
                                else -> 0f
                            }
                            val cleave = when {
                                swingP < 0.25f -> 0f
                                swingP < 0.46f -> easeOutCubic((swingP - 0.25f) / 0.21f)
                                swingP < 0.61f -> 1f // disciplined Zanshin stop
                                else -> 1f - easeInOutSine((swingP - 0.61f) / 0.39f)
                            }
                            val settleBounce = if (swingP in 0.46f..0.60f) {
                                sin(((swingP - 0.46f) / 0.14f) * piF) * 0.08f
                            } else 0f

                            px -= 0.11f * lift + 0.05f * cleave
                            py += 0.18f * lift - 0.22f * cleave
                            pz += 0.045f * lift - 0.24f * cleave
                            extraRotX = 0.84f * lift - 1.72f * cleave + settleBounce
                            extraRotY = -0.18f * lift + 0.16f * cleave
                            extraRotZ = 0.22f * lift + 0.24f * cleave
                        } else if (!backhand) {
                            // Light Hit 0: Kesa-giri (high-right -> low-left diagonal two-handed cleave)
                            val chamber = when {
                                swingP < 0.17f -> easeInOutSine(swingP / 0.17f)
                                swingP < 0.34f -> 1f - easeOutCubic((swingP - 0.17f) / 0.17f)
                                else -> 0f
                            }
                            val sweep = when {
                                swingP < 0.15f -> 0f
                                swingP < 0.38f -> easeOutCubic((swingP - 0.15f) / 0.23f)
                                swingP < 0.52f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.52f) / 0.48f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.14f) / 0.36f, 0f, 1f) * piF)

                            px += 0.095f * chamber - 0.27f * sweep
                            py += 0.075f * chamber - 0.105f * sweep
                            pz += 0.04f * chamber - 0.17f * arcFwd
                            extraRotX = 0.28f * chamber - 0.54f * sweep
                            extraRotY = -0.46f * chamber + 1.32f * sweep
                            extraRotZ = -0.34f * chamber + 0.96f * sweep
                        } else {
                            // Light Hit 1: Gyaku-Kesa (low-left -> high-right reverse diagonal cleave)
                            val chamber = when {
                                swingP < 0.18f -> easeInOutSine(swingP / 0.18f)
                                swingP < 0.35f -> 1f - easeOutCubic((swingP - 0.18f) / 0.17f)
                                else -> 0f
                            }
                            val sweep = when {
                                swingP < 0.16f -> 0f
                                swingP < 0.39f -> easeOutCubic((swingP - 0.16f) / 0.23f)
                                swingP < 0.52f -> 1f
                                else -> 1f - easeInOutSine((swingP - 0.52f) / 0.48f)
                            }
                            val arcFwd = sin(Math3D.clamp((swingP - 0.15f) / 0.35f, 0f, 1f) * piF)

                            px -= 0.22f * chamber - 0.12f * sweep
                            py -= 0.09f * chamber - 0.07f * sweep
                            pz += 0.035f * chamber - 0.16f * arcFwd
                            extraRotX = -0.42f * chamber + 0.22f * sweep
                            extraRotY = 0.96f * chamber - 0.68f * sweep
                            extraRotZ = 0.82f * chamber - 0.52f * sweep
                        }
                    }
                }
            }

            // Two-handed Katana locks the left hand onto the tsuka handle in weapon space;
            // 1-handed Knife & Wrench place the left guard hand independently in camera space.
            val outLeftX: Float
            val outLeftY: Float
            val outLeftZ: Float
            if (selectedMelee == MeleeId.KATANA) {
                outLeftX = mount.leftHandRestPos.x
                outLeftY = mount.leftHandRestPos.y
                outLeftZ = mount.leftHandRestPos.z
            } else {
                val sprintPumpZ = sin(walkBobTime) * 0.042f * sprintBlend * wAmp
                val sprintPumpY = cos(walkBobTime) * 0.022f * sprintBlend * wAmp
                outLeftX = -0.225f - swayX * 0.55f - breathX * 0.8f - 0.055f * guardRecoil + lookSwayX * 0.45f
                outLeftY = -0.235f - swayY * 0.55f - breathY * 0.9f + landingDip * 0.22f - 0.048f * guardRecoil - guardDrop + sprintPumpY + lookSwayY * 0.45f
                outLeftZ = -0.335f + 0.085f * guardRecoil + sprintPumpZ
            }

            return prev.copy(
                visible = true,
                slot = 2,
                weaponId = activeWeapon,
                meleeId = selectedMelee,
                posX = px + lookSwayX * 0.65f,
                posY = py + lookSwayY * 0.65f,
                posZ = pz,
                rotX = mount.idleRot.x + extraRotX + walkPitch + sprintRotX - lookSwayY * 0.82f,
                rotY = mount.idleRot.y + extraRotY + sprintRotY + lookSwayX * 1.08f,
                rotZ = mount.idleRot.z + extraRotZ + slideCant + walkRoll + breathRoll + sprintRotZ - lookSwayX * 0.72f,
                leftHandX = outLeftX,
                leftHandY = outLeftY,
                leftHandZ = outLeftZ,
                leftHandGrip = if (selectedMelee == MeleeId.KATANA) LeftHandGripPose.KATANA_TWO_HAND else LeftHandGripPose.MELEE_GUARD,
                triggerPull = 0f
            )
        }

        val cfg = GameConstants.WEAPONS.getValue(activeWeapon)
        val mount = WeaponMounts.WEAPON_MOUNTS.getValue(activeWeapon)
        val hideForScope = cfg.isSniperScope && adsBlend > 0.78f && !isSwapping

        val wAmp = walkWeight * (1f - adsBlend * 0.88f)
        val swayX = cos(walkBobTime) * (0.019f + sprintBlend * 0.025f) * wAmp
        val swayY = abs(sin(walkBobTime)) * (0.022f + sprintBlend * 0.026f) * wAmp
        val breathY = sin(idleBreathTime * 1.9f) * 0.0026f * (1f - adsBlend * 0.75f)
        val airLagY = if (!isGrounded) {
            Math3D.clamp(-playerVelY * 0.0038f, -0.028f, 0.022f) * (1f - adsBlend * 0.7f)
        } else 0f

        var px = Math3D.lerp(mount.hipOffset.x, mount.adsOffset.x, adsBlend) + swayX - 0.055f * sprintBlend
        var py = Math3D.lerp(mount.hipOffset.y, mount.adsOffset.y, adsBlend) -
            (swayY + breathY + 0.034f * sprintBlend - landingDip * 0.28f - airLagY)
        var pz = Math3D.lerp(mount.hipOffset.z, mount.adsOffset.z, adsBlend) + weaponKickZ + 0.024f * sprintBlend

        val slideCant = if (slideTimer > 0f && !allowAds) 0.34f else 0f
        val walkRoll = sin(walkBobTime) * 0.042f * wAmp
        val walkPitch = cos(walkBobTime * 2f) * 0.025f * wAmp

        var extraRotX = 0f
        var extraRotY = 0f
        var extraRotZ = 0f
        var magVisible = true
        var magX = mount.magRestPos.x
        var magY = mount.magRestPos.y
        var magZ = mount.magRestPos.z
        var magRotX = 0f
        var chZ = mount.chargingRestZ
        var lhX = mount.leftHandRestPos.x
        var lhY = mount.leftHandRestPos.y
        var lhZ = mount.leftHandRestPos.z
        var leftGrip = LeftHandGripPose.SUPPORT
        var shellVisible = false
        var shellX = 0f
        var shellY = 0f
        var shellZ = 0f
        var shellRotX = 0f

        if (isSwapping) {
            val sp = Math3D.clamp(1f - swapTimer / swapDuration, 0f, 1f)
            if (sp < 0.34f) {
                val down = sp / 0.34f
                val easeDown = down * down
                py -= 0.34f * easeDown
                pz += 0.06f * easeDown
                extraRotX = -0.62f * easeDown
                extraRotZ = 0.25f * easeDown
            } else {
                val up = (sp - 0.34f) / 0.66f
                val lift = min(1f, up / 0.36f)
                val easeLift = 1f - (1f - lift).pow(3)
                py -= 0.34f * (1f - easeLift)
                extraRotX = -0.45f * (1f - easeLift) + sin(up * piF) * 0.08f
                extraRotY = 0.22f * sin(up * piF)
                extraRotZ = 0.32f * sin(up * piF)

                if (up < 0.28f) {
                    val k = up / 0.28f
                    if (k > 0.55f) leftGrip = LeftHandGripPose.CHARGING_HOOK
                    lhX = Math3D.lerp(mount.leftHandRestPos.x, mount.chargingHandOffset.x, k)
                    lhY = Math3D.lerp(mount.leftHandRestPos.y, mount.chargingHandOffset.y, k)
                    lhZ = Math3D.lerp(mount.leftHandRestPos.z, mount.chargingHandOffset.z, k)
                } else if (up < 0.56f) {
                    val pull = (up - 0.28f) / 0.28f
                    val pullZ = pull * 0.056f
                    chZ = mount.chargingRestZ + pullZ
                    leftGrip = LeftHandGripPose.CHARGING_HOOK
                    lhX = mount.chargingHandOffset.x
                    lhY = mount.chargingHandOffset.y
                    lhZ = mount.chargingHandOffset.z + pullZ
                } else if (up < 0.72f) {
                    val snap = 1f - (up - 0.56f) / 0.16f
                    val pullZ = snap * 0.056f
                    chZ = mount.chargingRestZ + pullZ
                    leftGrip = LeftHandGripPose.CHARGING_HOOK
                    lhX = mount.chargingHandOffset.x
                    lhY = mount.chargingHandOffset.y
                    lhZ = mount.chargingHandOffset.z + pullZ * 0.6f
                } else {
                    val ret = (up - 0.72f) / 0.28f
                    if (ret < 0.35f) leftGrip = LeftHandGripPose.CHARGING_HOOK
                    lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, ret)
                    lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, ret)
                    lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, ret)
                }
            }
        } else if (isReloading) {
            if (activeWeapon == WeaponId.SHOTGUN) {
                val sp = Math3D.clamp(1f - shotgunStageTimer / max(0.01f, shotgunStageDuration), 0f, 1f)
                if (shotgunReloadStage == 1) {
                    val e = sp * sp * (3f - 2f * sp)
                    if (e > 0.4f) leftGrip = LeftHandGripPose.MAG_PINCH
                    px -= 0.045f * e
                    py += 0.025f * e
                    extraRotX = 0.24f * e
                    extraRotY = 0.28f * e
                    extraRotZ = 0.56f * e
                    lhX = Math3D.lerp(mount.leftHandRestPos.x, 0.015f, e)
                    lhY = Math3D.lerp(mount.leftHandRestPos.y, -0.22f, e)
                    lhZ = Math3D.lerp(mount.leftHandRestPos.z, -0.02f, e)
                } else if (shotgunReloadStage == 2) {
                    leftGrip = LeftHandGripPose.MAG_PINCH
                    val feedKick = if (sp > 0.55f) sin(((sp - 0.55f) / 0.45f) * piF) * 0.014f else 0f
                    px -= 0.045f
                    py += 0.025f + feedKick
                    extraRotX = 0.24f + feedKick * 1.4f
                    extraRotY = 0.28f
                    extraRotZ = 0.56f

                    val handUp = if (sp < 0.68f) 1f - (1f - sp / 0.68f).pow(2) else 1f - (sp - 0.68f) / 0.32f
                    lhX = Math3D.lerp(0.015f, 0f, handUp)
                    lhY = Math3D.lerp(-0.22f, -0.055f, handUp)
                    lhZ = Math3D.lerp(-0.02f, -0.042f, handUp)

                    shellVisible = sp < 0.72f
                    val sLift = min(1f, sp / 0.68f)
                    val sEase = 1f - (1f - sLift).pow(2.2f)
                    shellX = 0f
                    shellY = Math3D.lerp(-0.18f, -0.018f, sEase)
                    shellZ = Math3D.lerp(-0.015f, -0.048f, sEase)
                    shellRotX = Math3D.lerp(0.75f, 1.48f, sEase)
                } else {
                    val levelOut = min(1f, sp / 0.35f)
                    val cantRemain = 1f - levelOut * levelOut
                    px -= 0.045f * cantRemain
                    py += 0.025f * cantRemain
                    extraRotX = 0.24f * cantRemain
                    extraRotY = 0.28f * cantRemain
                    extraRotZ = 0.56f * cantRemain

                    val pumpSlide = when {
                        sp < 0.25f -> 0f
                        sp < 0.58f -> ((sp - 0.25f) / 0.33f) * 0.078f
                        sp < 0.85f -> (1f - (sp - 0.58f) / 0.27f) * 0.078f
                        else -> 0f
                    }
                    chZ = mount.chargingRestZ + pumpSlide
                    if (sp < 0.25f) {
                        val k = sp / 0.25f
                        lhX = Math3D.lerp(0.015f, mount.leftHandRestPos.x, k)
                        lhY = Math3D.lerp(-0.22f, mount.leftHandRestPos.y, k)
                        lhZ = Math3D.lerp(-0.02f, mount.leftHandRestPos.z, k)
                    } else {
                        lhX = mount.leftHandRestPos.x
                        lhY = mount.leftHandRestPos.y
                        lhZ = mount.leftHandRestPos.z + pumpSlide
                    }
                }
            } else {
                val p = Math3D.clamp(1f - reloadTimer / cfg.reloadTime, 0f, 1f)
                val cant = sin(p * piF)
                leftGrip = when {
                    p < 0.10f -> LeftHandGripPose.SUPPORT
                    p < 0.68f -> LeftHandGripPose.MAG_PINCH
                    p < 0.88f -> LeftHandGripPose.CHARGING_HOOK
                    else -> LeftHandGripPose.SUPPORT
                }
                when (activeWeapon) {
                    WeaponId.P90 -> {
                        px -= 0.025f * cant
                        py -= 0.022f * cant
                        extraRotX = 0.14f * cant
                        extraRotY = 0.26f * cant
                        extraRotZ = 0.24f * cant
                        tmpMagGrab.set(mount.magRestPos.x - 0.016f, mount.magRestPos.y + 0.022f, mount.magRestPos.z - 0.02f)
                        val magOutY = mount.magRestPos.y + 0.18f
                        when {
                            p < 0.16f -> {
                                val k = p / 0.16f
                                lhX = Math3D.lerp(mount.leftHandRestPos.x, tmpMagGrab.x, k)
                                lhY = Math3D.lerp(mount.leftHandRestPos.y, tmpMagGrab.y, k)
                                lhZ = Math3D.lerp(mount.leftHandRestPos.z, tmpMagGrab.z, k)
                            }
                            p < 0.44f -> {
                                val k = (p - 0.16f) / 0.28f
                                val lift = k * k
                                magVisible = p < 0.4f
                                magY = Math3D.lerp(mount.magRestPos.y, magOutY, lift)
                                magZ = Math3D.lerp(mount.magRestPos.z, mount.magRestPos.z - 0.03f, lift)
                                magRotX = -0.26f * lift
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(tmpMagGrab.y, magOutY + 0.03f, lift)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.7f -> {
                                val k = (p - 0.44f) / 0.26f
                                val seat = 1f - (1f - k).pow(2.5f)
                                magVisible = p > 0.46f
                                magY = Math3D.lerp(magOutY, mount.magRestPos.y, seat)
                                magZ = Math3D.lerp(mount.magRestPos.z - 0.03f, mount.magRestPos.z, seat)
                                magRotX = -0.26f * (1f - seat)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(magOutY + 0.03f, tmpMagGrab.y, seat)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.88f -> {
                                val r = (p - 0.7f) / 0.18f
                                when {
                                    r < 0.36f -> {
                                        val k = r / 0.36f
                                        lhX = Math3D.lerp(tmpMagGrab.x, mount.chargingHandOffset.x, k)
                                        lhY = Math3D.lerp(tmpMagGrab.y, mount.chargingHandOffset.y, k)
                                        lhZ = Math3D.lerp(tmpMagGrab.z, mount.chargingHandOffset.z, k)
                                    }
                                    r < 0.72f -> {
                                        val pull = ((r - 0.36f) / 0.36f) * 0.048f
                                        chZ = mount.chargingRestZ + pull
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + pull
                                    }
                                    else -> {
                                        val snap = (1f - (r - 0.72f) / 0.28f) * 0.048f
                                        chZ = mount.chargingRestZ + snap
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + snap * 0.5f
                                    }
                                }
                            }
                            else -> {
                                val k = (p - 0.88f) / 0.12f
                                lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, k)
                                lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, k)
                                lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, k)
                            }
                        }
                    }
                    WeaponId.DEAGLE -> {
                        px -= 0.035f * cant
                        py += 0.015f * cant
                        extraRotX = 0.22f * cant
                        extraRotY = 0.24f * cant
                        extraRotZ = 0.48f * cant
                        tmpMagGrab.set(mount.magRestPos.x - 0.012f, mount.magRestPos.y - 0.048f, mount.magRestPos.z + 0.012f)
                        when {
                            p < 0.14f -> {
                                val k = p / 0.14f
                                lhX = Math3D.lerp(mount.leftHandRestPos.x, tmpMagGrab.x, k)
                                lhY = Math3D.lerp(mount.leftHandRestPos.y, tmpMagGrab.y, k)
                                lhZ = Math3D.lerp(mount.leftHandRestPos.z, tmpMagGrab.z, k)
                            }
                            p < 0.42f -> {
                                val k = (p - 0.14f) / 0.28f
                                val drop = k * k
                                magVisible = p < 0.37f
                                magY = mount.magRestPos.y - 0.2f * drop
                                magZ = mount.magRestPos.z + 0.055f * drop
                                magRotX = -0.26f
                                lhX = tmpMagGrab.x
                                lhY = tmpMagGrab.y - 0.18f * drop
                                lhZ = tmpMagGrab.z + 0.048f * drop
                            }
                            p < 0.68f -> {
                                val k = (p - 0.42f) / 0.26f
                                val ease = 1f - (1f - k).pow(2.5f)
                                magVisible = p > 0.45f
                                magY = Math3D.lerp(mount.magRestPos.y - 0.2f, mount.magRestPos.y, ease)
                                magZ = Math3D.lerp(mount.magRestPos.z + 0.055f, mount.magRestPos.z, ease)
                                magRotX = -0.26f * (1f - ease)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(tmpMagGrab.y - 0.18f, tmpMagGrab.y, ease)
                                lhZ = Math3D.lerp(tmpMagGrab.z + 0.048f, tmpMagGrab.z, ease)
                            }
                            p < 0.88f -> {
                                val r = (p - 0.68f) / 0.2f
                                when {
                                    r < 0.35f -> {
                                        val k = r / 0.35f
                                        lhX = Math3D.lerp(tmpMagGrab.x, mount.chargingHandOffset.x, k)
                                        lhY = Math3D.lerp(tmpMagGrab.y, mount.chargingHandOffset.y, k)
                                        lhZ = Math3D.lerp(tmpMagGrab.z, mount.chargingHandOffset.z, k)
                                    }
                                    r < 0.7f -> {
                                        val pull = ((r - 0.35f) / 0.35f) * 0.052f
                                        chZ = mount.chargingRestZ + pull
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + pull
                                    }
                                    else -> {
                                        val snap = (1f - (r - 0.7f) / 0.3f) * 0.052f
                                        chZ = mount.chargingRestZ + snap
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + snap * 0.5f
                                    }
                                }
                            }
                            else -> {
                                val k = (p - 0.88f) / 0.12f
                                lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, k)
                                lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, k)
                                lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, k)
                            }
                        }
                    }
                    WeaponId.AK47, WeaponId.AK47_MYTHIC, WeaponId.AKS_TACTICAL -> {
                        px -= 0.032f * cant
                        py -= 0.016f * cant
                        extraRotX = 0.2f * cant
                        extraRotY = 0.34f * cant
                        extraRotZ = 0.38f * cant
                        tmpMagGrab.set(mount.magRestPos.x - 0.018f, mount.magRestPos.y - 0.072f, mount.magRestPos.z - 0.012f)
                        val magOutY = mount.magRestPos.y - 0.19f
                        when {
                            p < 0.15f -> {
                                val k = p / 0.15f
                                lhX = Math3D.lerp(mount.leftHandRestPos.x, tmpMagGrab.x, k)
                                lhY = Math3D.lerp(mount.leftHandRestPos.y, tmpMagGrab.y, k)
                                lhZ = Math3D.lerp(mount.leftHandRestPos.z, tmpMagGrab.z, k)
                            }
                            p < 0.42f -> {
                                val k = (p - 0.15f) / 0.27f
                                val drop = k * k
                                magVisible = p < 0.38f
                                magRotX = 0.58f * min(1f, k * 1.4f)
                                magY = Math3D.lerp(mount.magRestPos.y, magOutY, drop)
                                magZ = Math3D.lerp(mount.magRestPos.z, mount.magRestPos.z - 0.045f, drop)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(tmpMagGrab.y, magOutY - 0.055f, drop)
                                lhZ = Math3D.lerp(tmpMagGrab.z, tmpMagGrab.z - 0.04f, drop)
                            }
                            p < 0.68f -> {
                                val k = (p - 0.42f) / 0.26f
                                val ease = 1f - (1f - k).pow(2.4f)
                                magVisible = p > 0.45f
                                magRotX = 0.52f * (1f - ease)
                                magY = Math3D.lerp(magOutY, mount.magRestPos.y, ease)
                                magZ = Math3D.lerp(mount.magRestPos.z - 0.045f, mount.magRestPos.z, ease)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(magOutY - 0.055f, tmpMagGrab.y, ease)
                                lhZ = Math3D.lerp(tmpMagGrab.z - 0.04f, tmpMagGrab.z, ease)
                            }
                            p < 0.88f -> {
                                val r = (p - 0.68f) / 0.2f
                                when {
                                    r < 0.38f -> {
                                        val k = r / 0.38f
                                        lhX = Math3D.lerp(tmpMagGrab.x, mount.chargingHandOffset.x, k)
                                        lhY = Math3D.lerp(tmpMagGrab.y, mount.chargingHandOffset.y, k)
                                        lhZ = Math3D.lerp(tmpMagGrab.z, mount.chargingHandOffset.z, k)
                                    }
                                    r < 0.72f -> {
                                        val pull = ((r - 0.38f) / 0.34f) * 0.062f
                                        chZ = mount.chargingRestZ + pull
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + pull
                                    }
                                    else -> {
                                        val snap = (1f - (r - 0.72f) / 0.28f) * 0.062f
                                        chZ = mount.chargingRestZ + snap
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + snap * 0.4f
                                    }
                                }
                            }
                            else -> {
                                val k = (p - 0.88f) / 0.12f
                                lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, k)
                                lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, k)
                                lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, k)
                            }
                        }
                    }
                    WeaponId.MP5 -> {
                        px -= 0.03f * cant
                        py -= 0.015f * cant
                        extraRotX = 0.16f * cant
                        extraRotY = 0.3f * cant
                        extraRotZ = 0.36f * cant
                        tmpMagGrab.set(mount.magRestPos.x - 0.016f, mount.magRestPos.y - 0.064f, mount.magRestPos.z)
                        val magOutY = mount.magRestPos.y - 0.18f
                        when {
                            p < 0.16f -> {
                                val k = p / 0.16f
                                lhX = Math3D.lerp(mount.leftHandRestPos.x, tmpMagGrab.x, k)
                                lhY = Math3D.lerp(mount.leftHandRestPos.y, tmpMagGrab.y, k)
                                lhZ = Math3D.lerp(mount.leftHandRestPos.z, tmpMagGrab.z, k)
                            }
                            p < 0.42f -> {
                                val k = (p - 0.16f) / 0.26f
                                val drop = k * k
                                magVisible = p < 0.38f
                                magRotX = 0.22f * drop
                                magY = Math3D.lerp(mount.magRestPos.y, magOutY, drop)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(tmpMagGrab.y, magOutY - 0.05f, drop)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.66f -> {
                                val k = (p - 0.42f) / 0.24f
                                val ease = 1f - (1f - k).pow(2.5f)
                                magVisible = p > 0.45f
                                magRotX = 0.22f * (1f - ease)
                                magY = Math3D.lerp(magOutY, mount.magRestPos.y, ease)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(magOutY - 0.05f, tmpMagGrab.y, ease)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.88f -> {
                                val r = (p - 0.66f) / 0.22f
                                when {
                                    r < 0.4f -> {
                                        val k = r / 0.4f
                                        chZ = mount.chargingRestZ + 0.038f
                                        lhX = Math3D.lerp(tmpMagGrab.x, mount.chargingHandOffset.x - 0.025f, k)
                                        lhY = Math3D.lerp(tmpMagGrab.y, mount.chargingHandOffset.y + 0.045f, k)
                                        lhZ = Math3D.lerp(tmpMagGrab.z, mount.chargingHandOffset.z + 0.035f, k)
                                    }
                                    r < 0.68f -> {
                                        val slap = (r - 0.4f) / 0.28f
                                        chZ = mount.chargingRestZ + (1f - slap) * 0.038f
                                        extraRotZ -= 0.12f * sin(slap * piF)
                                        py -= 0.012f * sin(slap * piF)
                                        lhX = Math3D.lerp(mount.chargingHandOffset.x - 0.025f, mount.chargingHandOffset.x, slap)
                                        lhY = Math3D.lerp(mount.chargingHandOffset.y + 0.045f, mount.chargingHandOffset.y - 0.01f, slap)
                                        lhZ = mount.chargingHandOffset.z + (1f - slap) * 0.035f
                                    }
                                    else -> {
                                        val ret = (r - 0.68f) / 0.32f
                                        lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, ret)
                                        lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, ret)
                                        lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, ret)
                                    }
                                }
                            }
                            else -> {
                                lhX = mount.leftHandRestPos.x
                                lhY = mount.leftHandRestPos.y
                                lhZ = mount.leftHandRestPos.z
                            }
                        }
                    }
                    else -> {
                        px -= 0.03f * cant
                        py -= 0.015f * cant
                        extraRotX = (if (activeWeapon == WeaponId.AWP) 0.22f else 0.18f) * cant
                        extraRotY = 0.32f * cant
                        extraRotZ = 0.36f * cant
                        tmpMagGrab.set(mount.magRestPos.x - 0.018f, mount.magRestPos.y - 0.068f, mount.magRestPos.z)
                        val magOutY = mount.magRestPos.y - 0.19f
                        val boltPull = if (activeWeapon == WeaponId.AWP) 0.072f else 0.056f
                        when {
                            p < 0.16f -> {
                                val k = p / 0.16f
                                lhX = Math3D.lerp(mount.leftHandRestPos.x, tmpMagGrab.x, k)
                                lhY = Math3D.lerp(mount.leftHandRestPos.y, tmpMagGrab.y, k)
                                lhZ = Math3D.lerp(mount.leftHandRestPos.z, tmpMagGrab.z, k)
                            }
                            p < 0.42f -> {
                                val k = (p - 0.16f) / 0.26f
                                val drop = k * k
                                magVisible = p < 0.38f
                                magY = Math3D.lerp(mount.magRestPos.y, magOutY, drop)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(tmpMagGrab.y, magOutY - 0.055f, drop)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.68f -> {
                                val k = (p - 0.42f) / 0.26f
                                val ease = 1f - (1f - k).pow(2.5f)
                                magVisible = p > 0.45f
                                magY = Math3D.lerp(magOutY, mount.magRestPos.y, ease)
                                lhX = tmpMagGrab.x
                                lhY = Math3D.lerp(magOutY - 0.055f, tmpMagGrab.y, ease)
                                lhZ = tmpMagGrab.z
                            }
                            p < 0.88f -> {
                                val r = (p - 0.68f) / 0.2f
                                when {
                                    r < 0.38f -> {
                                        val k = r / 0.38f
                                        lhX = Math3D.lerp(tmpMagGrab.x, mount.chargingHandOffset.x, k)
                                        lhY = Math3D.lerp(tmpMagGrab.y, mount.chargingHandOffset.y, k)
                                        lhZ = Math3D.lerp(tmpMagGrab.z, mount.chargingHandOffset.z, k)
                                    }
                                    r < 0.72f -> {
                                        val pull = (r - 0.38f) / 0.34f
                                        val pullZ = pull * boltPull
                                        chZ = mount.chargingRestZ + pullZ
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + pullZ
                                    }
                                    else -> {
                                        val snap = 1f - (r - 0.72f) / 0.28f
                                        val pullZ = snap * boltPull
                                        chZ = mount.chargingRestZ + pullZ
                                        lhX = mount.chargingHandOffset.x
                                        lhY = mount.chargingHandOffset.y
                                        lhZ = mount.chargingHandOffset.z + pullZ * 0.5f
                                    }
                                }
                            }
                            else -> {
                                val k = (p - 0.88f) / 0.12f
                                lhX = Math3D.lerp(mount.chargingHandOffset.x, mount.leftHandRestPos.x, k)
                                lhY = Math3D.lerp(mount.chargingHandOffset.y, mount.leftHandRestPos.y, k)
                                lhZ = Math3D.lerp(mount.chargingHandOffset.z, mount.leftHandRestPos.z, k)
                            }
                        }
                    }
                }
            }
        }

        val trigPull = Math3D.clamp(max(abs(weaponKickZ) * 26f, weaponKickRotX * 14f), 0f, 1f)

        return ViewModelAnimState(
            visible = !hideForScope,
            slot = activeSlot,
            weaponId = activeWeapon,
            meleeId = selectedMelee,
            posX = px + lookSwayX * 0.45f * swayAtten,
            posY = py + lookSwayY * 0.45f * swayAtten,
            posZ = pz,
            rotX = weaponKickRotX + extraRotX + walkPitch + 0.12f * sprintBlend - lookSwayY * 0.75f * swayAtten,
            rotY = extraRotY + 0.44f * sprintBlend + lookSwayX * 0.95f * swayAtten,
            rotZ = extraRotZ + slideCant + walkRoll - 0.22f * sprintBlend - lookSwayX * 0.65f * swayAtten,
            magVisible = magVisible,
            magX = magX,
            magY = magY,
            magZ = magZ,
            magRotX = magRotX,
            magRotY = 0f,
            magRotZ = 0f,
            chargingHandleZ = chZ,
            leftHandX = lhX,
            leftHandY = lhY,
            leftHandZ = lhZ,
            leftHandGrip = leftGrip,
            triggerPull = trigPull,
            shellVisible = shellVisible,
            shellX = shellX,
            shellY = shellY,
            shellZ = shellZ,
            shellRotX = shellRotX
        )
    }
}
