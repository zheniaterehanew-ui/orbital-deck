package com.apexspatial.orbitaldeck.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import com.apexspatial.orbitaldeck.model.OrbitalPhysics
import com.apexspatial.orbitaldeck.scene.ProceduralTextures
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.TextureResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlinx.coroutines.delay
import kotlin.math.PI

private class OrbitalSceneRig(
    val earthEntity: Entity,
    val orbitRingRoots: List<Entity>,
    val ringBeadEntities: List<List<Entity>>,
    val transferArcBeads: List<Entity>,
    val satelliteEntities: List<Entity>,
    val transferProbeEntity: Entity
)

private fun hexToColor4(hex: Long, alpha: Float = 1f): Color4 {
    val r = ((hex shr 16) and 0xFF) / 255f
    val g = ((hex shr 8) and 0xFF) / 255f
    val b = (hex and 0xFF) / 255f
    return Color4(r, g, b, alpha)
}

@Composable
fun HomeVolume() {
    var selectedMissionIdx by remember { mutableIntStateOf(0) }
    var targetMissionIdx by remember { mutableIntStateOf(3) } // Default ISS -> GEO transfer
    var customAltitudeKm by remember { mutableDoubleStateOf(OrbitalPhysics.MISSIONS[0].altitudeKm) }
    var customInclinationDeg by remember { mutableDoubleStateOf(OrbitalPhysics.MISSIONS[0].inclinationDeg) }
    var timeWarp by remember { mutableIntStateOf(20) }
    var isPlaying by remember { mutableStateOf(true) }
    var showGuide by remember { mutableStateOf(false) }

    var simSeconds by remember { mutableDoubleStateOf(0.0) }
    var earthYawRad by remember { mutableFloatStateOf(0f) }
    var burnActive by remember { mutableStateOf(false) }
    var burnProgress by remember { mutableFloatStateOf(0f) }
    var sceneRig by remember { mutableStateOf<OrbitalSceneRig?>(null) }
    var lastRingSignature by remember { mutableStateOf("") }

    val activeMission = OrbitalPhysics.MISSIONS[selectedMissionIdx]
    val targetMission = OrbitalPhysics.MISSIONS[targetMissionIdx]
    val telemetry = remember(customAltitudeKm) { OrbitalPhysics.computeTelemetry(customAltitudeKm) }
    val transfer = remember(activeMission, customAltitudeKm, targetMission) {
        OrbitalPhysics.computeHohmannTransfer(
            fromName = activeMission.name,
            fromAltitudeKm = customAltitudeKm,
            toName = targetMission.name,
            toAltitudeKm = targetMission.altitudeKm
        )
    }

    // 30 FPS orbital mechanics simulation tick
    LaunchedEffect(isPlaying, timeWarp, burnActive) {
        while (true) {
            delay(33L)
            if (isPlaying) {
                val dt = 0.033
                simSeconds += dt * timeWarp * 4.5
                earthYawRad = ((earthYawRad + dt * 0.22 * (1.0 + timeWarp * 0.04)) % (2.0 * PI)).toFloat()
                if (burnActive) {
                    burnProgress = (burnProgress + (dt * 0.16).toFloat())
                    if (burnProgress >= 1f) {
                        burnProgress = 1f
                        burnActive = false
                    }
                }
            }
        }
    }

    SpatialView(
        Modifier.fillMaxSize(),
        { _, _ ->
            val rig = sceneRig ?: return@SpatialView

            // 1. Spin 3D textured Earth at axial tilt (23.4 deg)
            rig.earthEntity.components.set(
                TransformComponent(
                    position = Vector3(0f, -0.02f, 0f),
                    rotation = EulerAngles(0.18f, earthYawRad, 0.408f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )

            // 2. Update orbital rings & Hohmann transfer ellipse ONLY when selection/altitude/inclination changes
            val customRadius = OrbitalPhysics.altitudeToVisualRadius(customAltitudeKm)
            val ringSignature = "$selectedMissionIdx:$targetMissionIdx:$customAltitudeKm:$customInclinationDeg"
            val ringsDirty = ringSignature != lastRingSignature
            if (ringsDirty) {
                lastRingSignature = ringSignature
            }

            OrbitalPhysics.MISSIONS.forEachIndexed { idx, mission ->
                val isSelected = idx == selectedMissionIdx
                val radius = if (isSelected) customRadius else mission.visualRadiusMeters
                val incDeg = if (isSelected) customInclinationDeg else mission.inclinationDeg

                if (ringsDirty) {
                    val beads = rig.ringBeadEntities[idx]
                    val beadScale = if (isSelected) 1.45f else 0.78f
                    beads.forEachIndexed { bIdx, bead ->
                        val ang = (bIdx.toDouble() / beads.size) * 2.0 * PI
                        val pt = OrbitalPhysics.orbitPoint3D(radius, incDeg, ang, mission.eccentricity)
                        bead.components.set(
                            TransformComponent(
                                position = Vector3(pt.x, pt.y - 0.02f, pt.z),
                                rotation = EulerAngles(0f, 0f, 0f),
                                scale = Vector3(beadScale, beadScale, beadScale)
                            )
                        )
                    }
                }

                // Move spacecraft along its real Keplerian relative angular speed
                val periodFactor = (95.0 / OrbitalPhysics.computeTelemetry(
                    if (isSelected) customAltitudeKm else mission.altitudeKm
                ).periodMinutes).coerceIn(0.08, 1.8)
                val satAngle = (simSeconds * 0.008 * periodFactor + idx * 1.25) % (2.0 * PI)
                val satPt = OrbitalPhysics.orbitPoint3D(radius, incDeg, satAngle, mission.eccentricity)
                val satScale = if (isSelected) 1.75f else 1.25f
                rig.satelliteEntities[idx].components.set(
                    TransformComponent(
                        position = Vector3(satPt.x, satPt.y - 0.02f, satPt.z),
                        rotation = EulerAngles(0f, (-satAngle).toFloat(), 0f),
                        scale = Vector3(satScale, satScale, satScale)
                    )
                )
            }

            // 3. Update glowing golden Hohmann Transfer Ellipse Arc & Probe
            val rStart = customRadius
            val rEnd = targetMission.visualRadiusMeters
            val transferInc = (customInclinationDeg + targetMission.inclinationDeg) * 0.5
            if (ringsDirty) {
                rig.transferArcBeads.forEachIndexed { i, arcBead ->
                    val frac = i.toFloat() / (rig.transferArcBeads.size - 1).coerceAtLeast(1)
                    val pt = OrbitalPhysics.hohmannPoint3D(rStart, rEnd, transferInc, frac)
                    arcBead.components.set(
                        TransformComponent(
                            position = Vector3(pt.x, pt.y - 0.02f, pt.z),
                            rotation = EulerAngles(0f, 0f, 0f),
                            scale = Vector3(1.1f, 1.1f, 1.1f)
                        )
                    )
                }
            }
            if (burnActive || burnProgress > 0.01f) {
                val p = OrbitalPhysics.hohmannPoint3D(rStart, rEnd, transferInc, burnProgress)
                rig.transferProbeEntity.components.set(
                    TransformComponent(
                        position = Vector3(p.x, p.y - 0.02f, p.z),
                        rotation = EulerAngles(0f, (burnProgress * PI).toFloat(), 0f),
                        scale = Vector3(1.85f, 1.85f, 1.85f)
                    )
                )
            } else {
                rig.transferProbeEntity.components.set(
                    TransformComponent(
                        position = Vector3(0f, -0.02f, 0f),
                        rotation = EulerAngles(0f, 0f, 0f),
                        scale = Vector3(0.001f, 0.001f, 0.001f)
                    )
                )
            }
        },
        {
            AttachmentPanel(
                id = "header_panel",
                size = IntSize(1340, 210),
                alignment = AttachmentPanelComponent.Alignment.CENTER
            ) {
                OrbitalHeaderPanel(
                    activeMission = activeMission,
                    simSeconds = simSeconds,
                    timeWarp = timeWarp,
                    isPlaying = isPlaying,
                    burnActive = burnActive,
                    burnProgress = burnProgress,
                    showGuide = showGuide,
                    onToggleGuide = { showGuide = !showGuide }
                )
            }

            AttachmentPanel(
                id = "mission_panel",
                size = IntSize(650, 1080),
                alignment = AttachmentPanelComponent.Alignment.CENTER
            ) {
                MissionControlLeftPanel(
                    selectedIndex = selectedMissionIdx,
                    customAltitudeKm = customAltitudeKm,
                    customInclinationDeg = customInclinationDeg,
                    timeWarp = timeWarp,
                    isPlaying = isPlaying,
                    onSelectMission = { idx ->
                        selectedMissionIdx = idx
                        customAltitudeKm = OrbitalPhysics.MISSIONS[idx].altitudeKm
                        customInclinationDeg = OrbitalPhysics.MISSIONS[idx].inclinationDeg
                        burnActive = false
                        burnProgress = 0f
                    },
                    onAdjustAltitude = { delta ->
                        customAltitudeKm = (customAltitudeKm + delta).coerceIn(200.0, 200000.0)
                    },
                    onAdjustInclination = { delta ->
                        customInclinationDeg = (customInclinationDeg + delta).coerceIn(0.0, 98.0)
                    },
                    onSelectTimeWarp = { w -> timeWarp = w },
                    onTogglePlay = { isPlaying = !isPlaying },
                    onReset = {
                        selectedMissionIdx = 0
                        targetMissionIdx = 3
                        customAltitudeKm = OrbitalPhysics.MISSIONS[0].altitudeKm
                        customInclinationDeg = OrbitalPhysics.MISSIONS[0].inclinationDeg
                        timeWarp = 20
                        isPlaying = true
                        burnActive = false
                        burnProgress = 0f
                    }
                )
            }

            AttachmentPanel(
                id = "transfer_panel",
                size = IntSize(670, 1080),
                alignment = AttachmentPanelComponent.Alignment.CENTER
            ) {
                TransferPlannerRightPanel(
                    activeMission = activeMission,
                    telemetry = telemetry,
                    targetIndex = targetMissionIdx,
                    transfer = transfer,
                    burnActive = burnActive,
                    burnProgress = burnProgress,
                    onSelectTarget = { idx ->
                        targetMissionIdx = idx
                        burnActive = false
                        burnProgress = 0f
                    },
                    onIgniteBurn = {
                        burnProgress = 0f
                        burnActive = true
                        isPlaying = true
                    }
                )
            }
        }
    ) { content, attachments ->
        // Lighting: directional Sun + subtle cool orbital fill
        val sunLight = Entity().apply {
            components.set(DirectionalLightComponent(Color4(1.0f, 0.97f, 0.92f, 1.0f), 2.4f))
            components.set(
                TransformComponent(
                    position = Vector3(1.2f, 0.8f, 1.0f),
                    rotation = EulerAngles(-0.55f, 0.65f, 0f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
        }
        content.addEntity(sunLight)

        val rimLight = Entity().apply {
            components.set(PointLightComponent(Color4(0.35f, 0.72f, 1.0f, 1.0f), 1.6f, 3.0f))
            components.set(
                TransformComponent(
                    position = Vector3(-0.7f, 0.35f, 0.6f),
                    rotation = EulerAngles(0f, 0f, 0f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
        }
        content.addEntity(rimLight)

        // Central 3D Textured Earth + translucent atmospheric shell
        val earthTexture = TextureResource.create(ProceduralTextures.createEarthBitmap(384, 192))
        val earthMaterial = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(1f, 1f, 1f, 1f))
            setBaseColorTexture(earthTexture)
            setRoughness(0.58f)
            setMetallic(0.08f)
        }
        val earthEntity = ModelEntity(MeshResource.createSphere(0.145f), earthMaterial).apply {
            setName("earth_globe")
            components.set(
                TransformComponent(
                    position = Vector3(0f, -0.02f, 0f),
                    rotation = EulerAngles(0.18f, 0f, 0.408f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
        }
        val atmoMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
            setBaseColor(Color4(0.22f, 0.74f, 0.97f, 0.16f))
        }
        ModelEntity(MeshResource.createSphere(0.156f), atmoMat).apply {
            setName("earth_atmosphere")
            setParent(earthEntity)
        }
        content.addEntity(earthEntity)

        // Shared solar-panel material for 3D satellites
        val solarTex = TextureResource.create(ProceduralTextures.createSolarPanelBitmap())
        val solarMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(0.95f, 0.95f, 1f, 1f))
            setBaseColorTexture(solarTex)
            setMetallic(0.75f)
            setRoughness(0.25f)
        }
        val busMat = PhysicallyBasedMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(0.86f, 0.89f, 0.94f, 1f))
            setMetallic(0.85f)
            setRoughness(0.22f)
        }

        val ringRoots = mutableListOf<Entity>()
        val allRingBeads = mutableListOf<List<Entity>>()
        val satellites = mutableListOf<Entity>()

        val beadMesh = MeshResource.createSphere(0.0068f)
        val satBusMesh = MeshResource.createCylinder(0.009f, 0.018f)
        val satWingMesh = MeshResource.createPlane(0.052f, 0.014f, 0.002f)
        val beaconMesh = MeshResource.createSphere(0.0075f)

        OrbitalPhysics.MISSIONS.forEachIndexed { idx, mission ->
            val ringRoot = Entity().apply { setName("ring_${mission.id}") }
            val ringColor = hexToColor4(mission.colorHex, 0.92f)
            val beadMat = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
                setBaseColor(ringColor)
            }

            val beads = (0 until 40).map { bIdx ->
                val ang = (bIdx.toDouble() / 40.0) * 2.0 * PI
                val pt = OrbitalPhysics.orbitPoint3D(
                    mission.visualRadiusMeters,
                    mission.inclinationDeg,
                    ang,
                    mission.eccentricity
                )
                ModelEntity(beadMesh, beadMat).apply {
                    components.set(
                        TransformComponent(
                            position = Vector3(pt.x, pt.y - 0.02f, pt.z),
                            rotation = EulerAngles(0f, 0f, 0f),
                            scale = Vector3(1f, 1f, 1f)
                        )
                    )
                    setParent(ringRoot)
                }
            }
            content.addEntity(ringRoot)
            ringRoots.add(ringRoot)
            allRingBeads.add(beads)

            // 3D Spacecraft assembly (bus + solar wings + colored beacon)
            val satRoot = Entity().apply { setName("sat_${mission.id}") }
            ModelEntity(satBusMesh, busMat).apply { setParent(satRoot) }
            ModelEntity(satWingMesh, solarMat).apply {
                components.set(
                    TransformComponent(
                        position = Vector3(0f, 0f, 0f),
                        rotation = EulerAngles(0.35f, 0f, 0f),
                        scale = Vector3(1f, 1f, 1f)
                    )
                )
                setParent(satRoot)
            }
            val beaconMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
                setBaseColor(hexToColor4(mission.colorHex, 1f))
            }
            ModelEntity(beaconMesh, beaconMat).apply {
                components.set(
                    TransformComponent(
                        position = Vector3(0f, 0.015f, 0f),
                        rotation = EulerAngles(0f, 0f, 0f),
                        scale = Vector3(1f, 1f, 1f)
                    )
                )
                setParent(satRoot)
            }
            content.addEntity(satRoot)
            satellites.add(satRoot)
        }

        // Glowing golden Hohmann Transfer Ellipse Arc (22 luminous markers)
        val transferArcRoot = Entity().apply { setName("hohmann_transfer_arc") }
        val arcMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(0.98f, 0.72f, 0.14f, 1f))
        }
        val arcBeadMesh = MeshResource.createSphere(0.0055f)
        val transferArcBeads = (0 until 22).map { i ->
            val frac = i.toFloat() / 21f
            val pt = OrbitalPhysics.hohmannPoint3D(
                OrbitalPhysics.MISSIONS[0].visualRadiusMeters,
                OrbitalPhysics.MISSIONS[3].visualRadiusMeters,
                26.5,
                frac
            )
            ModelEntity(arcBeadMesh, arcMat).apply {
                components.set(
                    TransformComponent(
                        position = Vector3(pt.x, pt.y - 0.02f, pt.z),
                        rotation = EulerAngles(0f, 0f, 0f),
                        scale = Vector3(1f, 1f, 1f)
                    )
                )
                setParent(transferArcRoot)
            }
        }
        content.addEntity(transferArcRoot)

        // Animated Hohmann Transfer Probe (gold spacecraft + engine glow)
        val probeMat = UnlitMaterial.create(BlendingMode.OPAQUE).apply {
            setBaseColor(Color4(1.0f, 0.78f, 0.18f, 1f))
        }
        val transferProbe = ModelEntity(MeshResource.createCone(0.015f, 0.032f), probeMat).apply {
            setName("hohmann_transfer_probe")
            components.set(
                TransformComponent(
                    position = Vector3(0f, -0.02f, 0f),
                    rotation = EulerAngles(0f, 0f, 0f),
                    scale = Vector3(0.001f, 0.001f, 0.001f)
                )
            )
        }
        content.addEntity(transferProbe)

        // Position 3 Floating Spatial Attachment Panels in a curved ergonomic cockpit arc!
        attachments.entity("header_panel")?.let { header ->
            header.components.set(
                TransformComponent(
                    position = Vector3(0f, 0.42f, 0.02f),
                    rotation = EulerAngles(0.06f, 0f, 0f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
            content.addEntity(header)
        }
        attachments.entity("mission_panel")?.let { left ->
            left.components.set(
                TransformComponent(
                    position = Vector3(-0.56f, -0.03f, 0.12f),
                    rotation = EulerAngles(0f, 0.24f, 0f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
            content.addEntity(left)
        }
        attachments.entity("transfer_panel")?.let { right ->
            right.components.set(
                TransformComponent(
                    position = Vector3(0.56f, -0.03f, 0.12f),
                    rotation = EulerAngles(0f, -0.24f, 0f),
                    scale = Vector3(1f, 1f, 1f)
                )
            )
            content.addEntity(right)
        }

        sceneRig = OrbitalSceneRig(
            earthEntity = earthEntity,
            orbitRingRoots = ringRoots,
            ringBeadEntities = allRingBeads,
            transferArcBeads = transferArcBeads,
            satelliteEntities = satellites,
            transferProbeEntity = transferProbe
        )
    }
}
