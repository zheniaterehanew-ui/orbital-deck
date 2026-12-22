package com.apexspatial.orbitaldeck.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apexspatial.orbitaldeck.model.HohmannTransfer
import com.apexspatial.orbitaldeck.model.OrbitalPhysics
import com.apexspatial.orbitaldeck.model.OrbitalTelemetry
import com.apexspatial.orbitaldeck.model.SpaceMission
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material
import java.util.Locale

private val PanelBg = Color(0xD90A0E17)
private val CardBg = Color(0xCC121927)
private val CardSelectedBg = Color(0xE616263A)
private val BorderSubtle = Color(0x33FFFFFF)
private val CyanAccent = Color(0xFF38BDF8)
private val EmeraldAccent = Color(0xFF2CE59B)
private val AmberAccent = Color(0xFFF59E0B)
private val TextPrimary = Color(0xFFF1F5F9)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun OrbitalHeaderPanel(
    activeMission: SpaceMission,
    simSeconds: Double,
    timeWarp: Int,
    isPlaying: Boolean,
    burnActive: Boolean,
    burnProgress: Float,
    showGuide: Boolean,
    onToggleGuide: () -> Unit
) {
    val totalMins = (simSeconds / 60.0).toInt()
    val hrs = totalMins / 60
    val mins = totalMins % 60
    val met = String.format(Locale.US, "T+%02d:%02d", hrs, mins)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .backgroundMaterial(true, Material.Regular)
            .background(PanelBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(22.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x2E38BDF8))
                        .border(1.dp, CyanAccent, RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "PICO SPATIAL",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "ORBITAL DECK · 3D MISSION CONTROL",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activeMission.name} (${activeMission.regime}) · MET $met · ${if (isPlaying) "${timeWarp}x WARP" else "PAUSED"}",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (burnActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x33F59E0B))
                            .border(1.dp, AmberAccent, RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "BURN ${(burnProgress * 100).toInt()}%",
                            color = AmberAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Box(
                    modifier = Modifier
                        .semantics { contentDescription = "Mission Guide" }
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showGuide) Color(0x332CE59B) else CardBg)
                        .border(1.dp, if (showGuide) EmeraldAccent else BorderSubtle, RoundedCornerShape(10.dp))
                        .clickable { onToggleGuide() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (showGuide) "Hide Guide" else "Mission Guide",
                        color = if (showGuide) EmeraldAccent else TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showGuide) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "1) Pick a mission on the left wing to highlight its 3D orbit  ·  2) Tune altitude, inclination & time warp live  ·  3) Select a target orbit on the right wing & ignite a Hohmann Transfer burn.",
                color = EmeraldAccent,
                fontSize = 11.5.sp
            )
        }
    }
}

@Composable
fun MissionControlLeftPanel(
    selectedIndex: Int,
    customAltitudeKm: Double,
    customInclinationDeg: Double,
    timeWarp: Int,
    isPlaying: Boolean,
    onSelectMission: (Int) -> Unit,
    onAdjustAltitude: (Double) -> Unit,
    onAdjustInclination: (Double) -> Unit,
    onSelectTimeWarp: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onReset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .backgroundMaterial(true, Material.Regular)
            .background(PanelBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "01 · ORBITAL CATALOG",
                color = CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Active Earth Orbits",
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            OrbitalPhysics.MISSIONS.forEachIndexed { idx, m ->
                val selected = idx == selectedIndex
                val accent = Color(m.colorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) CardSelectedBg else CardBg)
                        .border(1.dp, if (selected) accent else BorderSubtle, RoundedCornerShape(12.dp))
                        .clickable { onSelectMission(idx) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = m.name,
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${m.regime} · ${String.format(Locale.US, "%,.0f", m.altitudeKm)} km · ${m.inclinationDeg}°",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = m.regime,
                            color = accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column {
            Text(
                text = "02 · LIVE ORBITAL TUNING",
                color = EmeraldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))

            StepperControlRow(
                label = "Altitude",
                valueText = "${String.format(Locale.US, "%,.0f", customAltitudeKm)} km",
                onMinus = { onAdjustAltitude(-if (customAltitudeKm > 5000) 2500.0 else 100.0) },
                onPlus = { onAdjustAltitude(if (customAltitudeKm >= 5000) 2500.0 else 100.0) }
            )
            Spacer(modifier = Modifier.height(6.dp))
            StepperControlRow(
                label = "Inclination",
                valueText = String.format(Locale.US, "%.1f°", customInclinationDeg),
                onMinus = { onAdjustInclination(-5.0) },
                onPlus = { onAdjustInclination(5.0) }
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1, 5, 20, 60).forEach { w ->
                    val active = timeWarp == w
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) Color(0x3338BDF8) else CardBg)
                            .border(1.dp, if (active) CyanAccent else BorderSubtle, RoundedCornerShape(9.dp))
                            .clickable { onSelectTimeWarp(w) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${w}x",
                            color = if (active) CyanAccent else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActionButton(
                    text = if (isPlaying) "Pause Sim" else "Resume Sim",
                    accent = EmeraldAccent,
                    filled = true,
                    modifier = Modifier.weight(1f),
                    onClick = onTogglePlay
                )
                ActionButton(
                    text = "Reset",
                    accent = TextMuted,
                    filled = false,
                    modifier = Modifier.weight(0.75f),
                    onClick = onReset
                )
            }
        }
    }
}

@Composable
fun TransferPlannerRightPanel(
    activeMission: SpaceMission,
    telemetry: OrbitalTelemetry,
    targetIndex: Int,
    transfer: HohmannTransfer,
    burnActive: Boolean,
    burnProgress: Float,
    onSelectTarget: (Int) -> Unit,
    onIgniteBurn: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .backgroundMaterial(true, Material.Regular)
            .background(PanelBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "03 · REAL-TIME TELEMETRY",
                color = CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = activeMission.name,
                color = TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = activeMission.summary,
                color = TextMuted,
                fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "VELOCITY",
                    value = String.format(Locale.US, "%.2f km/s", telemetry.velocityKmPerSec),
                    accent = EmeraldAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "PERIOD",
                    value = if (telemetry.periodMinutes > 180) {
                        String.format(Locale.US, "%.1f hr", telemetry.periodMinutes / 60.0)
                    } else {
                        String.format(Locale.US, "%.1f min", telemetry.periodMinutes)
                    },
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "ORBITS / DAY",
                    value = String.format(Locale.US, "%.2f", telemetry.orbitsPerDay),
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "ESCAPE VEL",
                    value = String.format(Locale.US, "%.2f km/s", telemetry.escapeVelocityKmPerSec),
                    accent = AmberAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column {
            Text(
                text = "04 · HOHMANN TRANSFER PLANNER",
                color = AmberAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Target Destination Orbit",
                color = TextMuted,
                fontSize = 11.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                OrbitalPhysics.MISSIONS.forEachIndexed { idx, m ->
                    val active = idx == targetIndex
                    val accent = Color(m.colorHex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "Target ${m.regime}" }
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accent.copy(alpha = 0.25f) else CardBg)
                            .border(1.dp, if (active) accent else BorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { onSelectTarget(idx) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.regime,
                            color = if (active) accent else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardBg)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransferRow("Burn Δv1 (Injection)", String.format(Locale.US, "%,.0f m/s", transfer.deltaV1MetersPerSec))
                TransferRow("Burn Δv2 (Circularize)", String.format(Locale.US, "%,.0f m/s", transfer.deltaV2MetersPerSec))
                TransferRow("Total Mission Δv", String.format(Locale.US, "%,.0f m/s", transfer.totalDeltaVMetersPerSec), AmberAccent)
                TransferRow("Transfer Time", String.format(Locale.US, "%.2f hr", transfer.transferHours))
                TransferRow("Propellant Fraction (Isp 348s)", String.format(Locale.US, "%.1f%%", transfer.propellantMassFractionPct), EmeraldAccent)
            }

            Spacer(modifier = Modifier.height(10.dp))
            ActionButton(
                text = if (burnActive) "TRANSFER IN PROGRESS · ${(burnProgress * 100).toInt()}%" else "IGNITE HOHMANN BURN",
                accent = AmberAccent,
                filled = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = onIgniteBurn
            )
        }
    }
}

@Composable
private fun StepperControlRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CardBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(text = label, color = TextMuted, fontSize = 11.sp)
            Text(text = valueText, color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .semantics { contentDescription = "$label Minus" }
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x22FFFFFF))
                    .clickable { onMinus() }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(text = "−", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .semantics { contentDescription = "$label Plus" }
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x2238BDF8))
                    .clickable { onPlus() }
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(text = "+", color = CyanAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardBg)
            .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(text = label, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TransferRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = TextMuted, fontSize = 11.5.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionButton(
    text: String,
    accent: Color,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .semantics { contentDescription = text }
            .clip(RoundedCornerShape(11.dp))
            .background(if (filled) accent else CardBg)
            .border(1.dp, accent, RoundedCornerShape(11.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) Color(0xFF061017) else TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
