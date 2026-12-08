package com.example.strikezone.engine

import com.example.strikezone.model.HudSnapshot
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId

data class VictoryUiState(
    val victory: Boolean,
    val snapshot: HudSnapshot
)

data class WeaponAmmoState(
    var mag: Int,
    var reserve: Int
)

enum class LeftHandGripPose {
    SUPPORT,
    MAG_PINCH,
    CHARGING_HOOK,
    KATANA_TWO_HAND,
    MELEE_GUARD,
    MEDKIT_CRADLE
}

data class ViewModelAnimState(
    val visible: Boolean = false,
    val slot: Int = 0,
    val weaponId: WeaponId = WeaponId.M4A1,
    val meleeId: MeleeId = MeleeId.KNIFE,
    val posX: Float = 0.2f,
    val posY: Float = -0.185f,
    val posZ: Float = -0.44f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val magVisible: Boolean = true,
    val magX: Float = 0f,
    val magY: Float = 0f,
    val magZ: Float = 0f,
    val magRotX: Float = 0f,
    val magRotY: Float = 0f,
    val magRotZ: Float = 0f,
    val chargingHandleZ: Float = 0f,
    val leftHandX: Float = -0.022f,
    val leftHandY: Float = -0.036f,
    val leftHandZ: Float = -0.22f,
    val leftHandGrip: LeftHandGripPose = LeftHandGripPose.SUPPORT,
    val triggerPull: Float = 0f,
    val shellVisible: Boolean = false,
    val shellX: Float = 0f,
    val shellY: Float = 0f,
    val shellZ: Float = 0f,
    val shellRotX: Float = 0f
)

data class WeaponMountSpec(
    val hipOffset: Vec3,
    val adsOffset: Vec3,
    val muzzleLocal: Vec3,
    val ejectLocal: Vec3,
    val magRestPos: Vec3,
    val chargingRestZ: Float,
    val chargingHandOffset: Vec3,
    val leftHandRestPos: Vec3,
    val rightGripPos: Vec3,
    val idleRot: Vec3 = Vec3()
)

object WeaponMounts {
    val MEDKIT_HIP_OFFSET = Vec3(0f, -0.21f, -0.44f)

    val WEAPON_MOUNTS: Map<WeaponId, WeaponMountSpec> = mapOf(
        WeaponId.M4A1 to WeaponMountSpec(
            hipOffset = Vec3(0.195f, -0.175f, -0.43f),
            adsOffset = Vec3(0f, -0.062f, -0.24f),
            muzzleLocal = Vec3(0f, 0.004f, -0.515f),
            ejectLocal = Vec3(0.032f, 0.012f, -0.02f),
            magRestPos = Vec3(0f, -0.095f, -0.120f),
            chargingRestZ = 0.095f,
            chargingHandOffset = Vec3(-0.042f, 0.030f, 0.115f),
            leftHandRestPos = Vec3(-0.018f, -0.032f, -0.245f),
            rightGripPos = Vec3(0.008f, -0.068f, 0.078f)
        ),
        WeaponId.AK47 to WeaponMountSpec(
            hipOffset = Vec3(0.2f, -0.185f, -0.44f),
            adsOffset = Vec3(0f, -0.068f, -0.24f),
            muzzleLocal = Vec3(0f, 0.006f, -0.68f),
            ejectLocal = Vec3(0.032f, 0.018f, -0.015f),
            magRestPos = Vec3(0f, -0.042f, -0.085f),
            chargingRestZ = -0.025f,
            chargingHandOffset = Vec3(0.042f, 0.022f, -0.015f),
            leftHandRestPos = Vec3(-0.022f, -0.036f, -0.22f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.088f)
        ),
        WeaponId.AK47_MYTHIC to WeaponMountSpec(
            hipOffset = Vec3(0.2f, -0.185f, -0.44f),
            adsOffset = Vec3(0f, -0.069f, -0.24f),
            muzzleLocal = Vec3(0f, 0.005f, -0.71f),
            ejectLocal = Vec3(0.032f, 0.018f, -0.015f),
            magRestPos = Vec3(0f, -0.044f, -0.085f),
            chargingRestZ = -0.03f,
            chargingHandOffset = Vec3(0.044f, 0.022f, -0.015f),
            leftHandRestPos = Vec3(-0.022f, -0.036f, -0.22f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.088f)
        ),
        WeaponId.AKS_TACTICAL to WeaponMountSpec(
            hipOffset = Vec3(0.2f, -0.185f, -0.44f),
            adsOffset = Vec3(0f, -0.059f, -0.25f),
            muzzleLocal = Vec3(0f, 0.0075f, -0.775f),
            ejectLocal = Vec3(0.032f, 0.02f, -0.08f),
            magRestPos = Vec3(0f, -0.045f, -0.11f),
            chargingRestZ = -0.095f,
            chargingHandOffset = Vec3(0.042f, 0.022f, -0.085f),
            leftHandRestPos = Vec3(-0.022f, -0.036f, -0.25f),
            rightGripPos = Vec3(0.01f, -0.062f, 0.072f)
        ),
        WeaponId.P90 to WeaponMountSpec(
            hipOffset = Vec3(0.19f, -0.18f, -0.42f),
            adsOffset = Vec3(0f, -0.095f, -0.21f),
            muzzleLocal = Vec3(0f, 0.026f, -0.44f),
            ejectLocal = Vec3(0.01f, -0.055f, 0.1f),
            magRestPos = Vec3(0f, 0.052f, 0.08f),
            chargingRestZ = -0.14f,
            chargingHandOffset = Vec3(-0.045f, 0.034f, -0.13f),
            leftHandRestPos = Vec3(-0.022f, -0.046f, -0.17f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.015f)
        ),
        WeaponId.SHOTGUN to WeaponMountSpec(
            hipOffset = Vec3(0.2f, -0.19f, -0.45f),
            adsOffset = Vec3(0f, -0.056f, -0.26f),
            muzzleLocal = Vec3(0f, 0.018f, -0.64f),
            ejectLocal = Vec3(0.035f, 0.016f, -0.02f),
            magRestPos = Vec3(-0.03f, 0.006f, 0f),
            chargingRestZ = -0.32f,
            chargingHandOffset = Vec3(-0.022f, -0.036f, -0.31f),
            leftHandRestPos = Vec3(-0.022f, -0.036f, -0.31f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.1f)
        ),
        WeaponId.AWP to WeaponMountSpec(
            hipOffset = Vec3(0.21f, -0.19f, -0.43f),
            adsOffset = Vec3(0f, -0.086f, -0.18f),
            muzzleLocal = Vec3(0f, 0.024f, -0.8f),
            ejectLocal = Vec3(0.035f, 0.028f, 0f),
            magRestPos = Vec3(0f, -0.05f, -0.065f),
            chargingRestZ = 0.06f,
            chargingHandOffset = Vec3(0.048f, 0.025f, 0.07f),
            leftHandRestPos = Vec3(-0.022f, -0.034f, -0.21f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.13f)
        ),
        WeaponId.DEAGLE to WeaponMountSpec(
            hipOffset = Vec3(0.17f, -0.17f, -0.42f),
            adsOffset = Vec3(0f, -0.052f, -0.29f),
            muzzleLocal = Vec3(0f, 0.028f, -0.17f),
            ejectLocal = Vec3(0.024f, 0.036f, -0.02f),
            magRestPos = Vec3(0f, -0.066f, 0.058f),
            chargingRestZ = 0f,
            chargingHandOffset = Vec3(-0.028f, 0.036f, 0.025f),
            leftHandRestPos = Vec3(-0.018f, -0.068f, 0.036f),
            rightGripPos = Vec3(0.01f, -0.054f, 0.042f)
        ),
        WeaponId.MP5 to WeaponMountSpec(
            hipOffset = Vec3(0.195f, -0.18f, -0.43f),
            adsOffset = Vec3(0f, -0.074f, -0.21f),
            muzzleLocal = Vec3(0f, 0.008f, -0.45f),
            ejectLocal = Vec3(0.03f, 0.016f, -0.02f),
            magRestPos = Vec3(0f, -0.045f, -0.072f),
            chargingRestZ = -0.2f,
            chargingHandOffset = Vec3(-0.04f, 0.038f, -0.18f),
            leftHandRestPos = Vec3(-0.022f, -0.036f, -0.17f),
            rightGripPos = Vec3(0.01f, -0.058f, 0.068f)
        )
    )

    val MELEE_MOUNTS: Map<MeleeId, WeaponMountSpec> = mapOf(
        MeleeId.KNIFE to WeaponMountSpec(
            hipOffset = Vec3(0.21f, -0.185f, -0.39f),
            adsOffset = Vec3(0.21f, -0.185f, -0.39f),
            muzzleLocal = Vec3(0f, 0f, -0.35f),
            ejectLocal = Vec3(),
            magRestPos = Vec3(),
            chargingRestZ = 0f,
            chargingHandOffset = Vec3(),
            leftHandRestPos = Vec3(-0.22f, -0.09f, -0.08f),
            rightGripPos = Vec3(0.010f, -0.012f, 0.012f),
            idleRot = Vec3(0.36f, 0.30f, 0.24f)
        ),
        MeleeId.WRENCH to WeaponMountSpec(
            hipOffset = Vec3(0.245f, -0.195f, -0.40f),
            adsOffset = Vec3(0.245f, -0.195f, -0.40f),
            muzzleLocal = Vec3(0f, 0f, -0.35f),
            ejectLocal = Vec3(),
            magRestPos = Vec3(),
            chargingRestZ = 0f,
            chargingHandOffset = Vec3(),
            leftHandRestPos = Vec3(-0.24f, -0.10f, -0.09f),
            rightGripPos = Vec3(0.010f, -0.010f, 0.010f),
            idleRot = Vec3(0.54f, 0.18f, 0.12f)
        ),
        MeleeId.KATANA to WeaponMountSpec(
            hipOffset = Vec3(0.185f, -0.195f, -0.42f),
            adsOffset = Vec3(0.185f, -0.195f, -0.42f),
            muzzleLocal = Vec3(0f, 0f, -0.35f),
            ejectLocal = Vec3(),
            magRestPos = Vec3(),
            chargingRestZ = 0f,
            chargingHandOffset = Vec3(),
            leftHandRestPos = Vec3(-0.010f, -0.004f, 0.092f),
            rightGripPos = Vec3(0.010f, -0.002f, -0.018f),
            idleRot = Vec3(0.66f, 0.36f, -0.22f)
        )
    )
}
