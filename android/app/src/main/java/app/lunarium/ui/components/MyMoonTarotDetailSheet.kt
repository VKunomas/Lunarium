package app.lunarium.ui.components

import androidx.compose.runtime.Composable
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalDailySynthesis
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotSanctuaryTab
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10bCopy

data class TarotSanctuaryLaunch(
    val initialTab: TarotSanctuaryTab = TarotSanctuaryTab.DAILY,
    val initialSpread: TarotSpreadKind = TarotSpreadKind.MOMENT_PULSE,
    val calibration: LunarCalibrationSnapshot? = null,
)

/**
 * Full-screen Major Arcana detail sheet delegating to the 4-tab [LunarTarotSanctuarySheet].
 * Preserves public signature for existing callers (`MyMoonModalHost`, etc.).
 */
@Composable
fun MyMoonTarotDetailSheet(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    @Suppress("UNUSED_PARAMETER") k10bCopy: MyMoonK10bCopy,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
    lang: AppLanguage = strings.lang,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    activeCalibration: LunarCalibrationSnapshot? = null,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    initialTab: TarotSanctuaryTab = TarotSanctuaryTab.DAILY,
    initialSpread: TarotSpreadKind = TarotSpreadKind.MOMENT_PULSE,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    birthYmd: String? = null,
    launch: TarotSanctuaryLaunch = TarotSanctuaryLaunch(initialTab, initialSpread, activeCalibration),
) {
    if (copy.majorArcana.isEmpty()) return
    LunarTarotSanctuarySheet(
        synthesis = synthesis,
        lang = lang,
        strings = strings,
        onDismiss = onDismiss,
        gender = gender,
        guidanceVoice = guidanceVoice,
        activeCalibration = launch.calibration,
        initialTab = launch.initialTab,
        initialSpread = launch.initialSpread,
        hapticsEnabled = hapticsEnabled,
        reducedMotion = reducedMotion,
        perceptionMode = perceptionMode,
        birthYmd = birthYmd,
    )
}
