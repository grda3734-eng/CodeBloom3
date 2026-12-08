package com.example.strikezone.render

import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.WeaponId

enum class PartMaterialRole {
    SKIN,
    DARK_STEEL,
    BRUSHED_STEEL,
    CHROME_STEEL,
    DAMASCUS_STEEL,
    PARACORD_WRAP,
    CARBON_FIBER,
    OPTIC_COATED,
    BRASS_ROUND,
    POLYMER,
    WALNUT,
    BRASS,
    TITANIUM,
    OBSIDIAN,
    VIOLET_PLASMA,
    CYAN_ENERGY,
    MAGMA_TIP,
    CRYSTAL_MAG,
    CRYSTAL_CORE,
    RETICLE,
    OPTIC_GLASS,
    SHELL_RED,
    AMBER_MAG,
    MEDKIT_WHITE,
    MEDKIT_RED,
    MEDKIT_BIO
}

enum class PartAttachGroup {
    BASE,
    MAG,
    CHARGING
}

data class ModelPart(
    val shape: PrimitiveShape,
    val role: PartMaterialRole,
    val group: PartAttachGroup,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val px: Float,
    val py: Float,
    val pz: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val additive: Boolean
)

internal fun modelPart(
    shape: PrimitiveShape,
    role: PartMaterialRole,
    sx: Float,
    sy: Float,
    sz: Float,
    px: Float,
    py: Float,
    pz: Float,
    group: PartAttachGroup = PartAttachGroup.BASE,
    rx: Float = 0f,
    ry: Float = 0f,
    rz: Float = 0f,
    additive: Boolean = false
): ModelPart = ModelPart(
    shape = shape,
    role = role,
    group = group,
    sx = sx,
    sy = sy,
    sz = sz,
    px = px,
    py = py,
    pz = pz,
    rx = rx,
    ry = ry,
    rz = rz,
    additive = additive
)

object WeaponBlueprintFactory {
    val weaponParts: Map<WeaponId, List<ModelPart>> = mapOf(
        WeaponId.M4A1 to WeaponPartsFirearms.buildM4A1(),
        WeaponId.AK47 to WeaponPartsFirearms.buildAK47(),
        WeaponId.AK47_MYTHIC to WeaponPartsFirearms.buildAK47Mythic(),
        WeaponId.AKS_TACTICAL to WeaponPartsFirearms.buildAK47(),
        WeaponId.MP5 to WeaponPartsFirearms.buildMP5(),
        WeaponId.P90 to WeaponPartsFirearms.buildP90(),
        WeaponId.SHOTGUN to WeaponPartsFirearms.buildShotgun(),
        WeaponId.AWP to WeaponPartsFirearms.buildAWP(),
        WeaponId.DEAGLE to WeaponPartsFirearms.buildDeagle()
    )

    val meleeParts: Map<MeleeId, List<ModelPart>> = mapOf(
        MeleeId.KNIFE to WeaponPartsGear.buildKnife(),
        MeleeId.WRENCH to WeaponPartsGear.buildWrench(),
        MeleeId.KATANA to WeaponPartsGear.buildKatana()
    )

    val medkitParts: List<ModelPart> = WeaponPartsGear.buildMedkit()
    val shotgunShellParts: List<ModelPart> = WeaponPartsGear.buildShotgunShell()
}
