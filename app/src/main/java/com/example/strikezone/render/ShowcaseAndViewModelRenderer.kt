package com.example.strikezone.render

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.strikezone.engine.GameEngine
import com.example.strikezone.engine.LeftHandGripPose
import com.example.strikezone.engine.ViewModelAnimState
import com.example.strikezone.engine.WeaponMounts
import com.example.strikezone.model.MeleeId
import com.example.strikezone.model.SkinId
import com.example.strikezone.model.WeaponId
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

internal object ShowcaseAndViewModelRenderer {
    private val overlayProj = FloatArray(16)
    private val overlayIdentity = FloatArray(16).apply { Mat4.identity(this) }

    fun renderLobbyShowcase(
        aspect: Float,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        dc: DrawContext,
        timeSec: Float
    ) {
        val isLoadout = GameEngine.lobbyViewMode == "loadout"
        Matrix.perspectiveM(overlayProj, 0, if (isLoadout) 42f else 46f, max(0.5f, aspect), 0.05f, 24f)

        pbr.beginFrame(
            vp = overlayProj,
            lightSpace = overlayIdentity,
            camX = 0f, camY = 0f, camZ = 0f,
            sunDirX = 0.58f, sunDirY = 0.68f, sunDirZ = 0.45f,
            sunR = 1.15f, sunG = 1.08f, sunB = 0.96f,
            skyR = 0.38f, skyG = 0.48f, skyB = 0.64f,
            gndR = 0.24f, gndG = 0.22f, gndB = 0.20f,
            fogR = 0f, fogG = 0f, fogB = 0f,
            fogDensity = 0f,
            shadowsEnabled = false,
            shadowTexId = tex.whiteTexId,
            timeSec = timeSec,
            muzzleX = 0f, muzzleY = 0.4f, muzzleZ = -0.8f,
            muzzleR = 0f, muzzleG = 0f, muzzleB = 0f
        )

        val skin = GameEngine.selectedSkin
        val showMelee = GameEngine.lobbyShowcaseMode == "melee"

        if (isLoadout) {
            // Turntable pedestal beneath weapon inspect
            drawTurntableDisc(0.22f, -0.44f, -1.32f, 0.52f, prims, tex, pbr, dc)

            val root = FloatArray(16)
            Mat4.makeTranslation(root, 0.22f, 0.02f + GameEngine.lobbyWeaponBobY, -1.06f)
            Mat4.rotateY(root, GameEngine.lobbyAnchorYaw + GameEngine.lobbyWeaponSpinY + PI.toFloat() * 0.45f, dc.tmpMat, dc.scratch)
            Mat4.rotateX(root, 0.08f, dc.tmpMat, dc.scratch)
            Mat4.rotateZ(root, -0.06f, dc.tmpMat, dc.scratch)

            if (showMelee) {
                val mId = GameEngine.selectedMelee
                val scale = when (mId) {
                    MeleeId.KATANA -> 0.72f
                    MeleeId.WRENCH -> 1.25f
                    MeleeId.KNIFE -> 1.35f
                }
                Mat4.scale(root, scale, scale, scale)
                val glb = glbMelees[mId]?.takeIf { it.isLoaded }
                if (glb != null) {
                    glb.draw(root, skin, pbr, dc)
                } else {
                    val parts = WeaponBlueprintFactory.meleeParts[mId].orEmpty()
                    RendererDrawHelpers.drawModelParts(parts, root, skin, prims, tex, pbr, dc)
                }
            } else {
                val wId = GameEngine.selectedWeapon
                val scale = when (wId) {
                    WeaponId.AWP -> 1.02f
                    WeaponId.AKS_TACTICAL -> 1.12f
                    WeaponId.DEAGLE -> 1.58f
                    else -> 1.24f
                }
                Mat4.scale(root, scale, scale, scale)
                val glb = glbWeapons[wId]?.takeIf { it.isLoaded }
                if (glb != null) {
                    glb.draw(root, skin, pbr, dc)
                } else {
                    val parts = WeaponBlueprintFactory.weaponParts[wId].orEmpty()
                    RendererDrawHelpers.drawModelParts(parts, root, skin, prims, tex, pbr, dc)
                }
            }
            return
        }

        // Main Lobby: High-detail Ghost Tactical Operator standing on turntable stage
        val stageX = 0.02f
        val stageY = -1.16f
        val stageZ = -3.35f
        drawTurntableDisc(stageX, stageY, stageZ, 1.08f, prims, tex, pbr, dc)

        val bodyRoot = FloatArray(16)
        Mat4.makeTranslation(bodyRoot, stageX, stageY + 0.04f, stageZ)
        Mat4.rotateY(bodyRoot, GameEngine.lobbyAnchorYaw, dc.tmpMat, dc.scratch)

        val heroStyle = OperatorVisualStyle(
            suitTex = tex.urbanCamo,
            vestTex = tex.molleVestBlue,
            headTex = tex.ghostMask,
            helmetR = 0.44f, helmetG = 0.50f, helmetB = 0.58f,
            accentR = 0.94f, accentG = 0.72f, accentB = 0.24f,
            hasNvg = true,
            vestTintR = 0.86f, vestTintG = 0.90f, vestTintB = 0.96f
        )
        // Build weapon local transform in upperRoot space FIRST so 2-bone IK grips the selected weapon cleanly
        val wepLocal = FloatArray(16)
        Mat4.identity(wepLocal)
        val rightHandIk = FloatArray(3)
        val leftHandIk = FloatArray(3)

        if (showMelee) {
            val mId = GameEngine.selectedMelee
            val isKatana = mId == MeleeId.KATANA
            val meleeScale = if (isKatana) 0.85f else 1f
            if (isKatana) {
                Mat4.translate(wepLocal, -0.06f, 0.25f, 0.30f)
                Mat4.applyEulerXYZ(wepLocal, -0.62f, 0.36f, -0.42f, dc.tmpMat, dc.scratch)
            } else {
                Mat4.translate(wepLocal, -0.22f, 0.24f, 0.31f)
                Mat4.applyEulerXYZ(wepLocal, -0.74f, 0.22f, -0.26f, dc.tmpMat, dc.scratch)
            }
            Mat4.rotateY(wepLocal, PI.toFloat(), dc.tmpMat, dc.scratch)
            if (meleeScale != 1f) {
                Mat4.scale(wepLocal, meleeScale, meleeScale, meleeScale)
            }
            val mount = WeaponMounts.MELEE_MOUNTS.getValue(mId)
            OperatorRenderer.transformPoint(
                wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, rightHandIk
            )
            if (isKatana) {
                OperatorRenderer.transformPoint(
                    wepLocal, mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z, leftHandIk
                )
            } else {
                // Relaxed confident left hand resting near chest rig belt
                leftHandIk[0] = 0.22f
                leftHandIk[1] = 0.14f
                leftHandIk[2] = 0.20f
            }
        } else {
            val wId = GameEngine.selectedWeapon
            val isPistol = wId == WeaponId.DEAGLE
            if (isPistol) {
                // Tactical high-ready pistol angle across upper chest
                Mat4.translate(wepLocal, -0.06f, 0.31f, 0.35f)
                Mat4.applyEulerXYZ(wepLocal, -0.22f, -2.55f, 0.08f, dc.tmpMat, dc.scratch)
            } else {
                // Low-ready rifle held across front chest angled slightly forward-left so it never clips vest
                val xOff = if (wId == WeaponId.SHOTGUN) 0.02f else -0.01f
                Mat4.translate(wepLocal, xOff, 0.255f, 0.305f)
                Mat4.applyEulerXYZ(wepLocal, 0.14f, -1.82f, -0.10f, dc.tmpMat, dc.scratch)
            }
            val mount = WeaponMounts.WEAPON_MOUNTS.getValue(wId)
            OperatorRenderer.transformPoint(
                wepLocal, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, rightHandIk
            )
            OperatorRenderer.transformPoint(
                wepLocal, mount.leftHandRestPos.x, mount.leftHandRestPos.y, mount.leftHandRestPos.z, leftHandIk
            )
        }

        val heroPose = OperatorRenderer.buildLobbyHeroPose(
            timeSec = timeSec,
            holdingMelee = showMelee,
            rightHandTarget = rightHandIk,
            leftHandTarget = leftHandIk
        )
        val upperRoot = FloatArray(16)
        OperatorRenderer.drawOperator(
            bodyRoot = bodyRoot,
            outUpperRoot = upperRoot,
            style = heroStyle,
            pose = heroPose,
            prims = prims,
            tex = tex,
            pbr = pbr,
            shadowProg = null,
            dc = dc,
            shadowPass = false
        )

        val wepRoot = FloatArray(16)
        Mat4.multiply(wepRoot, upperRoot, wepLocal, dc.scratch)
        if (showMelee) {
            val mId = GameEngine.selectedMelee
            val mGlb = glbMelees[mId]?.takeIf { it.isLoaded }
            if (mGlb != null) {
                mGlb.draw(wepRoot, skin, pbr, dc)
            } else {
                val mParts = WeaponBlueprintFactory.meleeParts[mId].orEmpty()
                RendererDrawHelpers.drawModelParts(mParts, wepRoot, skin, prims, tex, pbr, dc)
            }
        } else {
            val wId = GameEngine.selectedWeapon
            val glb = glbWeapons[wId]?.takeIf { it.isLoaded }
            if (glb != null) {
                glb.draw(wepRoot, skin, pbr, dc)
            } else {
                val wParts = WeaponBlueprintFactory.weaponParts[wId].orEmpty()
                RendererDrawHelpers.drawModelParts(wParts, wepRoot, skin, prims, tex, pbr, dc)
            }
        }
    }

    private fun drawTurntableDisc(
        x: Float, y: Float, z: Float, radius: Float,
        prims: PrimitiveLibrary, tex: TextureStore, pbr: PbrProgram, dc: DrawContext
    ) {
        Mat4.makeTranslation(dc.model, x, y, z)
        Mat4.scale(dc.model, radius * 2f, 0.08f, radius * 2f)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, tex.darkSteel.albedoTexId, tex.darkSteel.pbrTexId,
            tintR = 0.72f, tintG = 0.78f, tintB = 0.9f, metalness = 0.8f, roughness = 0.32f
        )
        prims.get(PrimitiveShape.CYLINDER).draw()

        Mat4.makeTranslation(dc.model, x, y + 0.042f, z)
        Mat4.rotateX(dc.model, PI.toFloat() * 0.5f, dc.tmpMat, dc.scratch)
        Mat4.scale(dc.model, radius * 2.02f, radius * 2.02f, 0.06f)
        Mat4.computeNormalMatrix3x3(dc.normalMat3, dc.model)
        pbr.setObject(
            dc.model, dc.normalMat3, tex.brass.albedoTexId, tex.brass.pbrTexId,
            emissiveR = 0.42f, emissiveG = 0.28f, emissiveB = 0.05f, metalness = 0.9f, roughness = 0.2f
        )
        prims.get(PrimitiveShape.RING).draw()
    }

    fun renderFirstPersonViewModel(
        aspect: Float,
        vm: ViewModelAnimState,
        prims: PrimitiveLibrary,
        tex: TextureStore,
        glbWeapons: Map<WeaponId, GlbWeaponModel>,
        glbMelees: Map<MeleeId, GlbWeaponModel>,
        pbr: PbrProgram,
        dc: DrawContext,
        timeSec: Float
    ) {
        if (!vm.visible) return

        Matrix.perspectiveM(overlayProj, 0, max(32f, GameEngine.cameraFov * 0.85f), max(0.5f, aspect), 0.02f, 6f)

        val mIntensity = GameEngine.muzzleLightIntensity
        val mColR = if (GameEngine.muzzleLightMythic) 0.55f * mIntensity else 1.0f * mIntensity
        val mColG = if (GameEngine.muzzleLightMythic) 0.38f * mIntensity else 0.72f * mIntensity
        val mColB = if (GameEngine.muzzleLightMythic) 1.0f * mIntensity else 0.35f * mIntensity

        pbr.beginFrame(
            vp = overlayProj,
            lightSpace = overlayIdentity,
            camX = 0f, camY = 0f, camZ = 0f,
            sunDirX = 0.48f, sunDirY = 0.76f, sunDirZ = 0.42f,
            sunR = 1.12f, sunG = 1.08f, sunB = 0.98f,
            skyR = 0.42f, skyG = 0.5f, skyB = 0.62f,
            gndR = 0.22f, gndG = 0.2f, gndB = 0.18f,
            fogR = 0f, fogG = 0f, fogB = 0f,
            fogDensity = 0f,
            shadowsEnabled = false,
            shadowTexId = tex.whiteTexId,
            timeSec = timeSec,
            muzzleX = vm.posX, muzzleY = vm.posY + 0.05f, muzzleZ = vm.posZ - 0.55f,
            muzzleR = mColR, muzzleG = mColG, muzzleB = mColB
        )

        val wepRoot = FloatArray(16)
        Mat4.makeTranslation(wepRoot, vm.posX, vm.posY, vm.posZ)
        Mat4.applyEulerXYZ(wepRoot, vm.rotX, vm.rotY, vm.rotZ, dc.tmpMat, dc.scratch)

        // Anchor shoulders to the player's actual chest/shoulder position in camera space (behind the eye)
        // so melee lunges, heavy slashes, and reloads never pull the arm ends forward into mid-air.
        fun camToWepLocal(cx: Float, cy: Float, cz: Float, out: FloatArray) {
            val dx = cx - wepRoot[12]
            val dy = cy - wepRoot[13]
            val dz = cz - wepRoot[14]
            out[0] = wepRoot[0] * dx + wepRoot[1] * dy + wepRoot[2] * dz
            out[1] = wepRoot[4] * dx + wepRoot[5] * dy + wepRoot[6] * dz
            out[2] = wepRoot[8] * dx + wepRoot[9] * dy + wepRoot[10] * dz
        }
        val rightSh = FloatArray(3)
        val leftSh = FloatArray(3)
        camToWepLocal(0.25f, -0.26f, 0.08f, rightSh)
        camToWepLocal(-0.25f, -0.26f, 0.08f, leftSh)

        val skin = GameEngine.selectedSkin

        when (vm.slot) {
            3 -> {
                RendererDrawHelpers.drawModelParts(WeaponBlueprintFactory.medkitParts, wepRoot, skin, prims, tex, pbr, dc)
                FirstPersonHandRenderer.drawArticulatedArm(
                    shoulderX = leftSh[0], shoulderY = leftSh[1], shoulderZ = leftSh[2],
                    handX = -0.055f, handY = -0.015f, handZ = 0.025f,
                    isLeft = true, hasWatch = true,
                    gripStyle = HandGripStyle.MEDKIT_CRADLE,
                    prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                )
                FirstPersonHandRenderer.drawArticulatedArm(
                    shoulderX = rightSh[0], shoulderY = rightSh[1], shoulderZ = rightSh[2],
                    handX = 0.055f, handY = -0.015f, handZ = 0.025f,
                    isLeft = false, hasWatch = false,
                    gripStyle = HandGripStyle.MEDKIT_CRADLE,
                    prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                )
            }
            2 -> {
                val mount = WeaponMounts.MELEE_MOUNTS.getValue(vm.meleeId)
                val glb = glbMelees[vm.meleeId]?.takeIf { it.isLoaded }
                if (glb != null) {
                    glb.draw(wepRoot, skin, pbr, dc)
                } else {
                    val parts = WeaponBlueprintFactory.meleeParts[vm.meleeId].orEmpty()
                    RendererDrawHelpers.drawModelParts(parts, wepRoot, skin, prims, tex, pbr, dc)
                }

                val rightGripStyle = when (vm.meleeId) {
                    MeleeId.KNIFE -> HandGripStyle.MELEE_KNIFE_RIGHT
                    MeleeId.WRENCH -> HandGripStyle.MELEE_WRENCH_RIGHT
                    MeleeId.KATANA -> HandGripStyle.MELEE_KATANA_RIGHT
                }
                FirstPersonHandRenderer.drawArticulatedArm(
                    shoulderX = rightSh[0], shoulderY = rightSh[1], shoulderZ = rightSh[2],
                    handX = mount.rightGripPos.x, handY = mount.rightGripPos.y, handZ = mount.rightGripPos.z,
                    isLeft = false, hasWatch = false,
                    gripStyle = rightGripStyle,
                    prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                )
                if (vm.meleeId == MeleeId.KATANA) {
                    FirstPersonHandRenderer.drawArticulatedArm(
                        shoulderX = leftSh[0], shoulderY = leftSh[1], shoulderZ = leftSh[2],
                        handX = vm.leftHandX, handY = vm.leftHandY, handZ = vm.leftHandZ,
                        isLeft = true, hasWatch = true,
                        gripStyle = HandGripStyle.MELEE_KATANA_LEFT,
                        prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                    )
                } else {
                    // Render 1-handed melee left guard hand in camera space so it counter-balances naturally
                    // instead of rigidly orbiting with the swinging knife or wrench.
                    FirstPersonHandRenderer.drawArticulatedArm(
                        shoulderX = -0.25f, shoulderY = -0.26f, shoulderZ = 0.08f,
                        handX = vm.leftHandX, handY = vm.leftHandY, handZ = vm.leftHandZ,
                        isLeft = true, hasWatch = true,
                        gripStyle = HandGripStyle.MELEE_GUARD_LEFT,
                        prims = prims, tex = tex, pbr = pbr, dc = dc, parent = overlayIdentity
                    )
                }
            }
            else -> {
                val mount = WeaponMounts.WEAPON_MOUNTS.getValue(vm.weaponId)
                val glb = glbWeapons[vm.weaponId]?.takeIf { it.isLoaded }
                if (glb != null) {
                    glb.draw(
                        rootMat = wepRoot,
                        skin = skin,
                        pbr = pbr,
                        dc = dc,
                        anim = vm,
                        chargingRestZ = mount.chargingRestZ,
                        magRestX = mount.magRestPos.x,
                        magRestY = mount.magRestPos.y,
                        magRestZ = mount.magRestPos.z
                    )
                } else {
                    val parts = WeaponBlueprintFactory.weaponParts[vm.weaponId].orEmpty()
                    RendererDrawHelpers.drawPartSubtleCharging(
                        parts = parts,
                        rootMat = wepRoot,
                        skin = skin,
                        prims = prims,
                        tex = tex,
                        pbr = pbr,
                        dc = dc,
                        anim = vm,
                        chargingRestZ = mount.chargingRestZ,
                        magRestX = mount.magRestPos.x,
                        magRestY = mount.magRestPos.y,
                        magRestZ = mount.magRestPos.z
                    )
                }

                if (vm.shellVisible) {
                    val shellRoot = FloatArray(16)
                    Mat4.copy(shellRoot, wepRoot)
                    Mat4.translate(shellRoot, vm.shellX, vm.shellY, vm.shellZ)
                    Mat4.rotateX(shellRoot, vm.shellRotX, dc.tmpMat, dc.scratch)
                    RendererDrawHelpers.drawModelParts(WeaponBlueprintFactory.shotgunShellParts, shellRoot, skin, prims, tex, pbr, dc)
                }

                // Right articulated trigger hand with animated index finger trigger pull
                FirstPersonHandRenderer.drawArticulatedArm(
                    shoulderX = rightSh[0], shoulderY = rightSh[1], shoulderZ = rightSh[2],
                    handX = mount.rightGripPos.x, handY = mount.rightGripPos.y, handZ = mount.rightGripPos.z,
                    isLeft = false, hasWatch = false,
                    gripStyle = HandGripStyle.FIREARM_TRIGGER,
                    triggerPull = vm.triggerPull,
                    prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                )
                // Left dynamic articulated hand (support / mag pinch / charging hook + tactical watch)
                val leftGrip = when (vm.leftHandGrip) {
                    LeftHandGripPose.MAG_PINCH -> HandGripStyle.MAG_PINCH
                    LeftHandGripPose.CHARGING_HOOK -> HandGripStyle.CHARGING_HOOK
                    LeftHandGripPose.KATANA_TWO_HAND -> HandGripStyle.MELEE_KATANA_LEFT
                    LeftHandGripPose.MELEE_GUARD -> HandGripStyle.MELEE_GUARD_LEFT
                    LeftHandGripPose.MEDKIT_CRADLE -> HandGripStyle.MEDKIT_CRADLE
                    LeftHandGripPose.SUPPORT -> HandGripStyle.FIREARM_SUPPORT
                }
                FirstPersonHandRenderer.drawArticulatedArm(
                    shoulderX = leftSh[0], shoulderY = leftSh[1], shoulderZ = leftSh[2],
                    handX = vm.leftHandX, handY = vm.leftHandY, handZ = vm.leftHandZ,
                    isLeft = true, hasWatch = true,
                    gripStyle = leftGrip,
                    prims = prims, tex = tex, pbr = pbr, dc = dc, parent = wepRoot
                )
            }
        }
    }
}
