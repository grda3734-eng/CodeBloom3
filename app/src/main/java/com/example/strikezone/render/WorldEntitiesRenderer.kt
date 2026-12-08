package com.example.strikezone.render

import android.opengl.GLES30
import com.example.strikezone.engine.BotAgent
import com.example.strikezone.engine.BotDeathStyle
import com.example.strikezone.engine.BotManager
import com.example.strikezone.engine.GameEngine
import com.example.strikezone.engine.ParticleKind
import com.example.strikezone.engine.SupplyDropManager
import com.example.strikezone.engine.TracerStyle
import com.example.strikezone.engine.VFXManager
import com.example.strikezone.engine.WeaponMounts
import com.example.strikezone.model.GameMode
import com.example.strikezone.model.LootKind
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.SupplyDropState
import com.example.strikezone.model.Team
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object WorldEntitiesRenderer {
    private val botBodyRoot = FloatArray(16)
    private val botUpperRoot = FloatArray(16)
    private val botWepLocal = FloatArray(16)
    private val botWepRoot = FloatArray(16)
    private val botRightHandIk = FloatArray(3)
    private val botLeftHandIk = FloatArray(3)

    fun drawBotsAndCratesPbr(
        botManager: BotManager,
        supplyDrops: SupplyDropManager,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean,
        timeSec: Float
    ) {
        for (i in botManager.bots.indices) {
            drawSingleBot(botManager.bots[i], selectedSkin, prims, tex, glbWeapons, glbMelees, pbr, shadowProg, dc, shadowPass)
        }
        drawSupplyCrates(supplyDrops, prims, tex, pbr, shadowProg, dc, shadowPass)
        if (!shadowPass) {
            drawGroundLoot(supplyDrops, selectedSkin, prims, tex, glbWeapons, pbr, dc, timeSec)
        }
    }

    private fun drawSingleBot(
        bot: BotAgent,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean
    ) {
        if (!bot.alive && bot.deathStyle == BotDeathStyle.DIAMOND && bot.crystalStage >= 2) {
            return
        }

        val isFriendly = bot.team == Team.BLUE
        val style = if (isFriendly) {
            OperatorVisualStyle(
                suitTex = tex.multicamBlue,
                vestTex = tex.molleVestBlue,
                headTex = tex.ghostMask,
                helmetR = 0.40f, helmetG = 0.50f, helmetB = 0.62f,
                accentR = 0.26f, accentG = 0.72f, accentB = 1.0f,
                visorR = 0.90f, visorG = 0.96f, visorB = 1.0f,
                hasNvg = true
            )
        } else {
            OperatorVisualStyle(
                suitTex = tex.multicamRed,
                vestTex = tex.molleVestRed,
                headTex = tex.halfMask,
                helmetR = 0.56f, helmetG = 0.32f, helmetB = 0.32f,
                accentR = 1.0f, accentG = 0.28f, accentB = 0.24f,
                visorR = 1.0f, visorG = 0.82f, visorB = 0.72f,
                hasNvg = false
            )
        }

        val freezeAmt = if (!bot.alive && bot.deathStyle == BotDeathStyle.DIAMOND) {
            min(1f, bot.deathElapsed / 0.45f)
        } else 0f

        // Compute body root
        val bodyRoot = botBodyRoot
        Mat4.makeTranslation(bodyRoot, bot.position.x, bot.position.y, bot.position.z)
        Mat4.rotateY(bodyRoot, bot.yaw, dc.tmpMat, dc.scratch)

        val sliding = bot.alive && bot.slideTimer > 0f
        if (!bot.alive) {
            val t = min(1f, bot.deathElapsed / 0.58f)
            val ease = 1f - (1f - t).pow(2.4f)
            val bounce = if (t > 0.7f) sin(((t - 0.7f) / 0.3f) * PI.toFloat()) * 0.065f else 0f
            Mat4.translate(bodyRoot, 0f, 0.14f * ease + bounce, 0f)
            Mat4.applyEulerXYZ(bodyRoot, bot.deathDir * 1.48f * ease, 0f, bot.deathSideRoll * ease, dc.tmpMat, dc.scratch)
        } else if (sliding) {
            Mat4.translate(bodyRoot, 0f, -0.34f, 0f)
            Mat4.rotateX(bodyRoot, -0.78f, dc.tmpMat, dc.scratch)
        } else {
            val bob = abs(sin(bot.walkPhase)) * 0.044f * bot.walkWeight - bot.crouchAmount * 0.04f
            Mat4.translate(bodyRoot, 0f, -bot.crouchAmount * 0.24f + bob, 0f)
        }

        val swingAmt = if (bot.meleeSwingTimer > 0f) sin((bot.meleeSwingTimer / 0.34f) * PI.toFloat()) * 1.15f else 0f
        val recoilAmt = if (bot.alive && !bot.holdingMelee && bot.flashTimer > 0f) {
            min(1f, bot.flashTimer / 0.05f)
        } else 0f
        val reloading = bot.alive && !bot.holdingMelee && bot.reloadTimer > 0f
        val swayX = if (bot.alive && !sliding) sin(bot.walkPhase) * 0.012f * bot.walkWeight else 0f
        val swayY = if (bot.alive && !sliding) abs(cos(bot.walkPhase)) * 0.010f * bot.walkWeight else 0f

        // Build weapon local transform in upperRoot space FIRST so 2-bone IK locks both hands directly onto the grips
        val wepLocal = botWepLocal
        Mat4.identity(wepLocal)

        val useRightIk: Boolean
        val useLeftIk: Boolean

        if (!bot.alive) {
            // Downed: relax weapon loosely along the right side held in right hand, left arm relaxed out
            val dropX = -0.32f
            val dropY = 0.08f
            val dropZ = 0.16f
            Mat4.translate(wepLocal, dropX, dropY, dropZ)
            Mat4.applyEulerXYZ(wepLocal, 0.65f, 0.35f, -0.55f, dc.tmpMat, dc.scratch)
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)
            if (bot.holdingMelee) {
                val mount = WeaponMounts.MELEE_MOUNTS.getValue(bot.meleeId)
                OperatorRenderer.transformPoint(wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, botRightHandIk)
            } else {
                val mount = WeaponMounts.WEAPON_MOUNTS.getValue(bot.weapon)
                OperatorRenderer.transformPoint(wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, botRightHandIk)
            }
            useRightIk = true
            useLeftIk = false
        } else if (bot.holdingMelee) {
            val isKatana = bot.meleeId == MeleeId.KATANA
            val meleeScale = if (isKatana) 0.85f else 1f
            val baseX = if (isKatana) -0.10f - swingAmt * 0.04f else -0.20f + swingAmt * 0.09f
            val baseY = (if (isKatana) 0.32f else 0.30f) + swayY - swingAmt * 0.07f
            val baseZ = (if (isKatana) 0.30f else 0.31f) + swingAmt * 0.10f
            Mat4.translate(wepLocal, baseX + swayX, baseY, baseZ)
            // Blade local -Z becomes +Z after rotateY(PI); negative rx tilts blade UP and forward at rest, positive rx slashes DOWN & across
            val pitch = -0.78f + swingAmt * 1.48f
            val yaw = 0.16f - swingAmt * 0.58f
            val roll = if (isKatana) -0.34f + swingAmt * 0.32f else -0.22f + swingAmt * 0.28f
            Mat4.applyEulerXYZ(wepLocal, pitch, yaw, roll, dc.tmpMat, dc.scratch)
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)
            if (meleeScale != 1f) {
                Mat4.scale(wepLocal, meleeScale, meleeScale, meleeScale)
            }

            val mount = WeaponMounts.MELEE_MOUNTS.getValue(bot.meleeId)
            OperatorRenderer.transformPoint(
                wepLocal,
                mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z,
                botRightHandIk
            )
            useRightIk = true
            if (isKatana) {
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z,
                    botLeftHandIk
                )
            } else {
                // Raised tactical left guard hand in front of chest
                botLeftHandIk[0] = 0.16f - swingAmt * 0.05f
                botLeftHandIk[1] = 0.30f + swayY
                botLeftHandIk[2] = 0.28f - swingAmt * 0.06f
            }
            useLeftIk = true
        } else {
            val isPistol = bot.weapon == WeaponId.DEAGLE
            val baseX = when {
                isPistol -> -0.04f
                sliding -> -0.05f
                else -> -0.062f
            }
            val baseY = when {
                reloading -> 0.31f
                sliding -> 0.34f
                isPistol -> 0.365f
                else -> 0.355f
            } + swayY + recoilAmt * 0.012f
            val baseZ = when (bot.weapon) {
                WeaponId.DEAGLE -> 0.39f
                WeaponId.SHOTGUN -> 0.22f
                WeaponId.AKS_TACTICAL -> 0.25f
                WeaponId.AWP -> 0.25f
                WeaponId.P90, WeaponId.MP5 -> 0.28f
                else -> 0.265f
            } - recoilAmt * 0.036f

            Mat4.translate(wepLocal, baseX + swayX, baseY, baseZ)

            val slidePitch = if (sliding) 0.42f else 0f // Keeps barrel roughly level forward during slide lean
            val slideCant = if (sliding) -0.32f else 0f
            val crouchPitch = if (!sliding) -bot.crouchAmount * 0.16f else 0f
            val recoilPitch = -recoilAmt * 0.13f
            val reloadPitch = if (reloading) -0.26f else 0f
            val reloadYaw = if (reloading) -0.28f else 0f
            val reloadRoll = if (reloading) -0.48f else 0f

            Mat4.applyEulerXYZ(
                wepLocal,
                slidePitch + crouchPitch + recoilPitch + reloadPitch,
                reloadYaw,
                slideCant + reloadRoll,
                dc.tmpMat,
                dc.scratch
            )
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)

            val mount = WeaponMounts.WEAPON_MOUNTS.getValue(bot.weapon)
            OperatorRenderer.transformPoint(
                wepLocal,
                mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z,
                botRightHandIk
            )
            if (reloading) {
                // Animate left hand between chest mag pouch and weapon mag well
                val cycle = sin(bot.reloadTimer * 5.2f) * 0.5f + 0.5f
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.magRestPos.x, mount.magRestPos.y - 0.03f, mount.magRestPos.z,
                    botLeftHandIk
                )
                val pouchX = 0.04f
                val pouchY = 0.19f
                val pouchZ = 0.21f
                botLeftHandIk[0] = botLeftHandIk[0] * cycle + pouchX * (1f - cycle)
                botLeftHandIk[1] = botLeftHandIk[1] * cycle + pouchY * (1f - cycle)
                botLeftHandIk[2] = botLeftHandIk[2] * cycle + pouchZ * (1f - cycle)
            } else {
                OperatorRenderer.transformPoint(
                    wepLocal,
                    mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z,
                    botLeftHandIk
                )
            }
            useRightIk = true
            useLeftIk = true
        }

        val pose = OperatorRenderer.buildCombatBotPose(
            alive = bot.alive,
            sliding = sliding,
            walkPhase = bot.walkPhase,
            walkWeight = bot.walkWeight,
            crouchAmount = bot.crouchAmount,
            holdingMelee = bot.holdingMelee,
            meleeSwingTimer = bot.meleeSwingTimer,
            recoilAmt = recoilAmt,
            rightHandTarget = if (useRightIk) botRightHandIk else null,
            leftHandTarget = if (useLeftIk) botLeftHandIk else null
        )
        val upperRoot = botUpperRoot
        OperatorRenderer.drawOperator(
            bodyRoot = bodyRoot,
            outUpperRoot = upperRoot,
            style = style,
            pose = pose,
            prims = prims,
            tex = tex,
            pbr = pbr,
            shadowProg = shadowProg,
            dc = dc,
            shadowPass = shadowPass,
            freezeAmt = freezeAmt
        )

        // Draw held weapon/melee at the exact upperRoot * wepLocal matrix that the IK hands gripped
        val wepRoot = botWepRoot
        Mat4.multiply(wepRoot, upperRoot, wepLocal, dc.scratch)
        if (bot.holdingMelee) {
            val mGlb = glbMelees[bot.meleeId]?.takeIf { it.isLoaded }
            if (mGlb != null) {
                mGlb.draw(
                    wepRoot, selectedSkin, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            } else {
                val mParts = WeaponBlueprintFactory.meleeParts[bot.meleeId].orEmpty()
                RendererDrawHelpers.drawModelParts(
                    mParts, wepRoot, selectedSkin, prims, tex, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            }
        } else {
            val glb = glbWeapons[bot.weapon]?.takeIf { it.isLoaded }
            if (glb != null) {
                glb.draw(
                    wepRoot, SkinId.MATTE_BLACK, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            } else {
                val wParts = WeaponBlueprintFactory.weaponParts[bot.weapon].orEmpty()
                RendererDrawHelpers.drawModelParts(
                    wParts, wepRoot, SkinId.MATTE_BLACK, prims, tex, pbr, dc,
                    crystalFreezeAmt = freezeAmt, shadowPass = shadowPass, shadowProg = shadowProg
                )
            }
        }
    }

    private fun drawSupplyCrates(
        supplyDrops: SupplyDropManager,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        pbr: PbrProgram,
        shadowProg: ShadowProgram?,
        dc: DrawContext,
        shadowPass: Boolean
    ) {
        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            val root = FloatArray(16)
            Mat4.makeTranslation(root, c.position.x, c.position.y, c.position.z)
            Mat4.applyEulerXYZ(root, c.swayX, 0f, c.swayZ, dc.tmpMat, dc.scratch)

            // Crate body
            Mat4.copy(dc.model, root)
            Mat4.translate(dc.model, 0f, 0.45f, 0f)
            Mat4.scale(dc.model, 1.05f, 0.9f, 1.05f)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            } else {
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.supplyCrateBody.albedoTexId, tex.supplyCrateBody.pbrTexId, metalness = 0.2f, roughness = 0.72f)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            }

            // Crate lid hinged open
            Mat4.copy(dc.model, root)
            Mat4.translate(dc.model, 0f, 0.92f, -0.52f)
            Mat4.rotateX(dc.model, -c.openAnim * 1.65f, dc.tmpMat, dc.scratch)
            Mat4.translate(dc.model, 0f, 0.04f, 0.52f)
            Mat4.scale(dc.model, 1.12f, 0.12f, 1.12f)
            if (shadowPass && shadowProg != null) {
                shadowProg.setModel(dc.model)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            } else {
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.crateLid.albedoTexId, tex.crateLid.pbrTexId, metalness = 0.45f, roughness = 0.58f)
                prims.get(PrimitiveShape.CHAMFER_CUBE).draw()
            }

            if (c.state == SupplyDropState.FALLING && !shadowPass) {
                // Parachute canopy + 4 cords
                Mat4.copy(dc.model, root)
                Mat4.translate(dc.model, 0f, 3.3f, 0f)
                Mat4.scale(dc.model, 2.7f, 1.1f, 2.7f)
                Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                pbr.setObject(dc.model, dc.normalMat3, tex.supplyCanopy.albedoTexId, tex.supplyCanopy.pbrTexId, metalness = 0.05f, roughness = 0.85f)
                prims.get(PrimitiveShape.SPHERE).draw()

                for (cx in floatArrayOf(-0.45f, 0.45f)) {
                    for (cz in floatArrayOf(-0.45f, 0.45f)) {
                        Mat4.copy(dc.model, root)
                        Mat4.translate(dc.model, cx * 1.15f, 2.0f, cz * 1.15f)
                        Mat4.applyEulerXYZ(dc.model, -cz * 0.28f, 0f, cx * 0.28f, dc.tmpMat, dc.scratch)
                        Mat4.scale(dc.model, 0.025f, 2.4f, 0.025f)
                        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                        pbr.setObject(dc.model, dc.normalMat3, tex.paracordWrap.albedoTexId, tex.paracordWrap.pbrTexId)
                        prims.get(PrimitiveShape.CYLINDER).draw()
                    }
                }
            }
        }
    }

    private fun drawGroundLoot(
        supplyDrops: SupplyDropManager,
        selectedSkin: SkinId,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        pbr: PbrProgram,
        dc: DrawContext,
        timeSec: Float
    ) {
        for (i in supplyDrops.lootItems.indices) {
            val item = supplyDrops.lootItems[i]
            val root = FloatArray(16)
            Mat4.makeTranslation(root, item.renderPos.x, item.renderPos.y + item.hoverOffsetY + 0.14f, item.renderPos.z)
            Mat4.rotateY(root, item.spinYaw, dc.tmpMat, dc.scratch)

            when (item.kind) {
                LootKind.MEDKIT -> {
                    Mat4.scale(root, 1.85f, 1.85f, 1.85f)
                    RendererDrawHelpers.drawModelParts(WeaponBlueprintFactory.medkitParts, root, selectedSkin, prims, tex, pbr, dc)
                }
                LootKind.AMMO -> {
                    Mat4.copy(dc.model, root)
                    Mat4.scale(dc.model, 0.34f, 0.24f, 0.22f)
                    Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                    pbr.setObject(dc.model, dc.normalMat3, tex.crateLid.albedoTexId, tex.crateLid.pbrTexId, metalness = 0.4f, roughness = 0.52f)
                    prims.get(PrimitiveShape.CHAMFER_CUBE).draw()

                    Mat4.copy(dc.model, root)
                    Mat4.translate(dc.model, 0f, 0.02f, 0f)
                    Mat4.scale(dc.model, 0.35f, 0.06f, 0.23f)
                    Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
                    pbr.setObject(dc.model, dc.normalMat3, tex.brass.albedoTexId, tex.brass.pbrTexId, emissiveR = 0.08f, emissiveG = 0.25f, emissiveB = 0.38f, metalness = 0.8f, roughness = 0.28f)
                    prims.get(PrimitiveShape.CUBE).draw()
                }
                LootKind.WEAPON -> {
                    val wId = item.weaponId ?: WeaponId.M4A1
                    val bob = sin(timeSec * 3.5f + item.id) * 0.04f
                    Mat4.translate(root, 0f, bob, 0f)
                    Mat4.scale(root, 1.35f, 1.35f, 1.35f)
                    val glb = glbWeapons[wId]?.takeIf { it.isLoaded }
                    if (glb != null) {
                        glb.draw(root, selectedSkin, pbr, dc)
                    } else {
                        val wParts = WeaponBlueprintFactory.weaponParts[wId].orEmpty()
                        RendererDrawHelpers.drawModelParts(wParts, root, if (wId == WeaponId.AK47_MYTHIC) SkinId.CYBER_NEON else selectedSkin, prims, tex, pbr, dc)
                    }
                }
            }
        }
    }

    fun drawTranslucentVfxAndBadges(
        botManager: BotManager,
        supplyDrops: SupplyDropManager,
        vfx: VFXManager,
        mode: GameMode,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        unlit: UnlitProgram,
        dc: DrawContext
    ) {
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        val quad = prims.get(PrimitiveShape.QUAD)
        val cube = prims.get(PrimitiveShape.CUBE)
        val cyl = prims.get(PrimitiveShape.CYLINDER)
        val oct = prims.get(PrimitiveShape.OCTAHEDRON)
        val ring = prims.get(PrimitiveShape.RING)

        // Contact shadows beneath alive bots & landed crates
        for (i in botManager.bots.indices) {
            val b = botManager.bots[i]
            if (!b.alive) continue
            Mat4.makeTranslation(dc.model, b.position.x, b.position.y + 0.025f, b.position.z)
            Mat4.rotateX(dc.model, -PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 0.95f, 0.95f, 1f)
            unlit.setObject(dc.model, tex.shadowBlobTexId, 1f, 1f, 1f, 0.72f)
            quad.draw()
        }

        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            Mat4.makeTranslation(dc.model, c.position.x, c.targetGroundY + 0.025f, c.position.z)
            Mat4.rotateX(dc.model, -PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 1.4f, 1.4f, 1f)
            unlit.setObject(dc.model, tex.shadowBlobTexId, 1f, 1f, 1f, 0.78f)
            quad.draw()

            if (c.state == SupplyDropState.LANDED) {
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                Mat4.makeTranslation(dc.model, c.position.x, c.position.y + 16f, c.position.z)
                Mat4.scale(dc.model, 0.16f * c.flareScale, 32f, 0.16f * c.flareScale)
                unlit.setObject(dc.model, tex.whiteTexId, 0.98f, 0.72f, 0.16f, 0.34f * c.flareScale)
                cyl.draw()
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }
        }

        // Brass casings & solid non-additive particles
        for (i in vfx.particles.indices) {
            val p = vfx.particles[i]
            if (!p.active) continue
            if (p.kind == ParticleKind.CASING) {
                Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
                Mat4.scale(dc.model, 0.014f, 0.045f, 0.014f)
                unlit.setObject(dc.model, tex.whiteTexId, 0.92f, 0.74f, 0.26f, 1f)
                cyl.draw()
            } else if (p.kind == ParticleKind.BLOOD) {
                Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
                Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
                Mat4.scale(dc.model, 0.045f * p.currentScale, 0.045f * p.currentScale, 0.045f * p.currentScale)
                unlit.setObject(dc.model, tex.whiteTexId, 0.72f, 0.06f, 0.06f, p.alpha)
                cube.draw()
            } else if (p.kind == ParticleKind.SMOKE) {
                RendererDrawHelpers.setBillboardMatrix(
                    dc.model, p.pos.x, p.pos.y, p.pos.z,
                    p.currentScale * 0.45f, p.currentScale * 0.45f,
                    dc.camRight, dc.camUp, dc.camFwd, p.rot.z
                )
                unlit.setObject(dc.model, tex.smokeTexId, 0.82f, 0.85f, 0.9f, p.alpha)
                quad.draw()
            }
        }

        // Additive VFX: Tracers, Sparks, Muzzle Blasts, Diamond Shatter Shards
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)

        for (i in vfx.particles.indices) {
            val p = vfx.particles[i]
            if (!p.active || p.kind != ParticleKind.SPARK) continue
            Mat4.makeTranslation(dc.model, p.pos.x, p.pos.y, p.pos.z)
            Mat4.applyEulerXYZ(dc.model, p.rot.x, p.rot.y, p.rot.z, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 0.032f * p.currentScale, 0.032f * p.currentScale, 0.068f * p.currentScale)
            if (p.isMythic) {
                unlit.setObject(dc.model, tex.whiteTexId, 0.42f, 0.88f, 1.0f, p.alpha)
            } else {
                unlit.setObject(dc.model, tex.whiteTexId, 1.0f, 0.74f, 0.22f, p.alpha)
            }
            cube.draw()
        }

        for (i in vfx.tracers.indices) {
            val t = vfx.tracers[i]
            if (!t.active) continue
            val dx = t.end.x - t.start.x
            val dy = t.end.y - t.start.y
            val dz = t.end.z - t.start.z
            val len = hypot(dx.toDouble(), hypot(dy.toDouble(), dz.toDouble())).toFloat()
            if (len < 0.05f) continue

            val yaw = atan2(dx, dz)
            val horiz = hypot(dx, dz)
            val pitch = -atan2(dy, max(1e-4f, horiz))
            val mx = (t.start.x + t.end.x) * 0.5f
            val my = (t.start.y + t.end.y) * 0.5f
            val mz = (t.start.z + t.end.z) * 0.5f

            Mat4.makeTranslation(dc.model, mx, my, mz)
            Mat4.rotateY(dc.model, yaw, dc.tmpMat, dc.scratch)
            Mat4.rotateX(dc.model, pitch, dc.tmpMat, dc.scratch)
            val width = if (t.style == TracerStyle.MYTHIC) 0.036f else 0.022f
            Mat4.scale(dc.model, width, width, len)
            val fade = max(0f, 1f - t.age / t.maxAge)
            when (t.style) {
                TracerStyle.MYTHIC -> unlit.setObject(dc.model, tex.whiteTexId, 0.72f, 0.42f, 1.0f, fade * 0.92f)
                TracerStyle.ENEMY -> unlit.setObject(dc.model, tex.whiteTexId, 1.0f, 0.34f, 0.18f, fade * 0.88f)
                TracerStyle.PLAYER -> unlit.setObject(dc.model, tex.whiteTexId, 1.0f, 0.88f, 0.42f, fade * 0.9f)
            }
            cube.draw()
        }

        for (i in vfx.blasts.indices) {
            val b = vfx.blasts[i]
            if (!b.active) continue
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, b.pos.x, b.pos.y, b.pos.z,
                b.currentScale * 0.42f, b.currentScale * 0.42f,
                dc.camRight, dc.camUp, dc.camFwd, b.rot.z
            )
            val fTex = if (b.isMythic) tex.mythicFlashTexId else tex.muzzleFlashTexId
            unlit.setObject(dc.model, fTex, 1f, 1f, 1f, b.alpha)
            quad.draw()

            Mat4.makeTranslation(dc.model, b.pos.x, b.pos.y, b.pos.z)
            Mat4.applyEulerXYZ(dc.model, b.rot.x, b.rot.y, b.rot.z, dc.tmpMat, dc.scratch)
            Mat4.scale(dc.model, 0.16f * b.ringScale, 0.16f * b.ringScale, 0.16f * b.ringScale)
            if (b.isMythic) {
                unlit.setObject(dc.model, tex.whiteTexId, 0.68f, 0.38f, 1f, b.alpha * 0.65f)
            } else {
                unlit.setObject(dc.model, tex.whiteTexId, 1f, 0.72f, 0.25f, b.alpha * 0.55f)
            }
            ring.draw()
        }

        for (i in vfx.diamondShards.indices) {
            val s = vfx.diamondShards[i]
            if (!s.active) continue
            Mat4.makeTranslation(dc.model, s.pos.x, s.pos.y, s.pos.z)
            Mat4.applyEulerXYZ(dc.model, s.rot.x, s.rot.y, s.rot.z, dc.tmpMat, dc.scratch)
            if (s.isSpike) {
                Mat4.scale(dc.model, 0.08f * s.currentScale, 0.24f * s.currentScale, 0.08f * s.currentScale)
            } else {
                Mat4.scale(dc.model, 0.13f * s.currentScale, 0.13f * s.currentScale, 0.13f * s.currentScale)
            }
            when (s.colorVariant) {
                0 -> unlit.setObject(dc.model, tex.whiteTexId, 0.76f * s.emissivePulse, 0.35f * s.emissivePulse, 1.0f, s.alpha)
                1 -> unlit.setObject(dc.model, tex.whiteTexId, 0.28f * s.emissivePulse, 0.92f * s.emissivePulse, 1.0f, s.alpha)
                else -> unlit.setObject(dc.model, tex.whiteTexId, 0.95f * s.emissivePulse, 0.48f * s.emissivePulse, 0.98f, s.alpha)
            }
            oct.draw()
        }

        // Standard Alpha Blend for Bot HP Badges & Floating Crate/Loot Pills
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        val isTeamMode = mode == GameMode.TDM || mode == GameMode.KNIVES
        for (i in botManager.bots.indices) {
            val b = botManager.bots[i]
            if (!b.alive) continue
            val d = GameEngine.cameraPos.distanceTo(b.position)
            if (d > 38f) continue
            val isFriendly = isTeamMode && b.team == Team.BLUE
            val badgeTex = tex.getOrUpdateBotBadge(b.id, b.badgeRevision, b.name, b.health, b.maxHealth, isFriendly)
            val by = b.position.y + 2.08f - b.crouchAmount * 0.3f - (if (b.slideTimer > 0f) 0.55f else 0f)
            val s = max(0.85f, min(1.45f, 0.75f + d * 0.025f))
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, b.position.x, by, b.position.z,
                0.96f * s, 0.24f * s,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, badgeTex, 1f, 1f, 1f, 0.96f)
            quad.draw()
        }

        for (i in supplyDrops.crates.indices) {
            val c = supplyDrops.crates[i]
            if (c.state == SupplyDropState.OPENED) continue
            val d = GameEngine.cameraPos.distanceTo(c.position)
            if (d > 28f) continue
            val labelTex = tex.getOrCreateLabelTexture(c.labelText, 0xfff5b82eL)
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, c.position.x, c.position.y + c.labelY, c.position.z,
                1.55f, 0.28f,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, labelTex, 1f, 1f, 1f, 0.96f)
            quad.draw()
        }

        for (i in supplyDrops.lootItems.indices) {
            val l = supplyDrops.lootItems[i]
            val d = GameEngine.cameraPos.distanceTo(l.renderPos)
            if (d > 14f) continue
            val labelTex = tex.getOrCreateLabelTexture(l.labelFa, l.borderColorArgb)
            RendererDrawHelpers.setBillboardMatrix(
                dc.model, l.renderPos.x, l.renderPos.y + l.hoverOffsetY + 0.56f, l.renderPos.z,
                1.25f, 0.22f,
                dc.camRight, dc.camUp, dc.camFwd
            )
            unlit.setObject(dc.model, labelTex, 1f, 1f, 1f, 0.94f)
            quad.draw()
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }
}
