package app.lunarium.ui.welcome

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.welcomeAndModeCopyFor
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.abs

private const val MIN_BIRTH_YEAR = 1920
private val WHEEL_ITEM_HEIGHT = 40.dp

private enum class PickerMode { WHEELS, MANUAL }

@Composable
fun HybridBirthDatePicker(
    initialYmd: String?,
    lang: AppLanguage,
    onValidYmdChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onInputReadyChange: (Boolean) -> Unit = {},
    onInputFocusChanged: (Boolean) -> Unit = {},
) {
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val copy = remember(lang) { welcomeAndModeCopyFor(lang) }
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR).coerceAtLeast(MIN_BIRTH_YEAR) }
    val initialDate = remember { parseInitialDate(initialYmd, currentYear) }

    var mode by remember { mutableStateOf(PickerMode.MANUAL) }
    var hasInteractedWithWheels by remember { mutableStateOf(false) }
    var selectedYear by remember { mutableIntStateOf(initialDate.first) }
    var selectedMonth by remember { mutableIntStateOf(initialDate.second) }
    var selectedDay by remember { mutableIntStateOf(initialDate.third) }
    var dayField by remember { mutableStateOf(TextFieldValue("")) }
    var monthField by remember { mutableStateOf(TextFieldValue("")) }
    var yearField by remember { mutableStateOf(TextFieldValue("")) }
    var manualInvalid by remember { mutableStateOf(false) }
    var dayFocused by remember { mutableStateOf(false) }
    var monthFocused by remember { mutableStateOf(false) }
    var yearFocused by remember { mutableStateOf(false) }
    var isDismissingManual by remember { mutableStateOf(false) }
    var tapFocusTick by remember { mutableIntStateOf(0) }

    val dayFocus = remember { FocusRequester() }
    val monthFocus = remember { FocusRequester() }
    val yearFocus = remember { FocusRequester() }

    val maxDay = remember(selectedYear, selectedMonth) { daysInMonth(selectedYear, selectedMonth) }
    if (selectedDay > maxDay) selectedDay = maxDay
    val dayItems = remember(maxDay) { (1..maxDay).map { String.format(Locale.US, "%02d", it) } }
    val yearItems = remember(currentYear) { (MIN_BIRTH_YEAR..currentYear).map { it.toString() } }

    fun emitSelection(y: Int, m: Int, d: Int) {
        val safeD = d.coerceIn(1, daysInMonth(y, m))
        selectedYear = y; selectedMonth = m; selectedDay = safeD
        onValidYmdChange(String.format(Locale.US, "%04d-%02d-%02d", y, m, safeD))
    }

    fun isValidManualDate(dStr: String, mStr: String, yStr: String): Triple<Int, Int, Int>? {
        if (dStr.length != 2 || mStr.length != 2 || yStr.length != 4) return null
        val d = dStr.toIntOrNull(); val m = mStr.toIntOrNull(); val y = yStr.toIntOrNull()
        return if (d != null && m != null && y != null &&
            y in MIN_BIRTH_YEAR..currentYear && LunarCalendarMath.birthNoonMillis(y, m, d) != null
        ) Triple(y, m, d) else null
    }

    fun validateManualSlots(dStr: String, mStr: String, yStr: String) {
        if (dStr.length == 2 && mStr.length == 2 && yStr.length == 4) {
            val parsed = isValidManualDate(dStr, mStr, yStr)
            if (parsed != null) { manualInvalid = false; emitSelection(parsed.first, parsed.second, parsed.third) }
            else manualInvalid = true
        } else {
            manualInvalid = false
        }
    }

    val manualReady = remember(dayField.text, monthField.text, yearField.text, currentYear) {
        isValidManualDate(dayField.text, monthField.text, yearField.text) != null
    }
    val inputReady = (mode == PickerMode.MANUAL && manualReady) || (mode == PickerMode.WHEELS && hasInteractedWithWheels)
    val currentOnInputReadyChange by rememberUpdatedState(onInputReadyChange)
    val currentOnInputFocusChanged by rememberUpdatedState(onInputFocusChanged)
    val anySlotFocused = mode == PickerMode.MANUAL && (dayFocused || monthFocused || yearFocused)
    val notifySlotTap: () -> Unit = { isDismissingManual = false; tapFocusTick += 1; currentOnInputFocusChanged(true) }
    val dismissManualFocus: () -> Unit = { isDismissingManual = true; currentOnInputFocusChanged(false); focusManager.clearFocus(); keyboardController?.hide() }
    LaunchedEffect(inputReady) { currentOnInputReadyChange(inputReady) }
    LaunchedEffect(anySlotFocused, tapFocusTick, isDismissingManual) {
        if (anySlotFocused) { isDismissingManual = false; tapFocusTick = 0; currentOnInputFocusChanged(true) }
        else if (isDismissingManual) currentOnInputFocusChanged(false)
        else { kotlinx.coroutines.delay(if (tapFocusTick > 0) 260L else 80L); currentOnInputFocusChanged(false) }
    }
    var prevManualReady by remember { mutableStateOf(false) }
    LaunchedEffect(mode, manualReady) {
        val nowManualReady = mode == PickerMode.MANUAL && manualReady
        if (nowManualReady && !prevManualReady) {
            kotlinx.coroutines.delay(240L)
            LunariumHaptics.tickLensDetent(view)
            dismissManualFocus()
        }
        prevManualReady = nowManualReady
    }
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PickerModeSegmentedToggle(mode, copy.wheelsLabel, copy.manualLabel) { next ->
            if (next == mode) return@PickerModeSegmentedToggle
            LunariumHaptics.tickSoftTap(view)
            if (next == PickerMode.MANUAL) {
                dayField = TextFieldValue(""); monthField = TextFieldValue(""); yearField = TextFieldValue(""); manualInvalid = false
            } else {
                dismissManualFocus()
            }
            mode = next
        }
        Spacer(Modifier.height(10.dp))

        if (mode == PickerMode.WHEELS) {
            Surface(color = Color(0x5216161E), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth().height(WHEEL_ITEM_HEIGHT * 3)) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.align(Alignment.Center).fillMaxWidth().height(WHEEL_ITEM_HEIGHT).background(LunariumColors.AccentGold.copy(alpha = 0.08f))) {
                        HorizontalDivider(Modifier.align(Alignment.TopCenter), color = LunariumColors.AccentGold.copy(alpha = 0.42f))
                        HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = LunariumColors.AccentGold.copy(alpha = 0.42f))
                    }
                    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        WheelColumn(dayItems, (selectedDay - 1).coerceIn(0, dayItems.lastIndex), copy.dayColCd, Modifier.weight(0.9f), { hasInteractedWithWheels = true }) { idx ->
                            hasInteractedWithWheels = true
                            if (idx + 1 != selectedDay) { LunariumHaptics.tickSoftTap(view); emitSelection(selectedYear, selectedMonth, idx + 1) }
                        }
                        WheelColumn(copy.monthsShort, (selectedMonth - 1).coerceIn(0, 11), copy.monthColCd, Modifier.weight(1.2f), { hasInteractedWithWheels = true }) { idx ->
                            hasInteractedWithWheels = true
                            if (idx + 1 != selectedMonth) { LunariumHaptics.tickSoftTap(view); emitSelection(selectedYear, idx + 1, selectedDay) }
                        }
                        WheelColumn(yearItems, (selectedYear - MIN_BIRTH_YEAR).coerceIn(0, yearItems.lastIndex), copy.yearColCd, Modifier.weight(1.1f), { hasInteractedWithWheels = true }) { idx ->
                            hasInteractedWithWheels = true
                            val y = MIN_BIRTH_YEAR + idx
                            if (y != selectedYear) { LunariumHaptics.tickSoftTap(view); emitSelection(y, selectedMonth, selectedDay) }
                        }
                    }
                }
            }
        } else {
            Surface(color = Color(0x5216161E), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, if (manualInvalid) LunariumColors.ScrubGold.copy(alpha = 0.65f) else LunariumColors.Border), modifier = Modifier.fillMaxWidth().height(WHEEL_ITEM_HEIGHT * 3)) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DigitSlotField(
                            dayField, copy.dayPlaceholder, 2, 54.dp, dayFocus, ImeAction.Next, manualInvalid, copy.dayColCd,
                            onImeAction = { monthFocus.requestFocus() },
                            onClear = { dayField = TextFieldValue(""); validateManualSlots("", monthField.text, yearField.text) },
                            onTap = notifySlotTap, onFocusStateChange = { dayFocused = it },
                        ) { next, grew ->
                            dayField = next; validateManualSlots(next.text, monthField.text, yearField.text)
                            if (grew && (next.text.toIntOrNull() in 1..31)) monthFocus.requestFocus()
                        }
                        Text("·", color = LunariumColors.Muted.copy(alpha = 0.65f), fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp))
                        DigitSlotField(
                            monthField, copy.monthPlaceholder, 2, 54.dp, monthFocus, ImeAction.Next, manualInvalid, copy.monthColCd,
                            onImeAction = { yearFocus.requestFocus() },
                            onBackspaceWhenEmpty = { dayFocus.requestFocus() },
                            onClear = { monthField = TextFieldValue(""); validateManualSlots(dayField.text, "", yearField.text) },
                            onTap = notifySlotTap, onFocusStateChange = { monthFocused = it },
                        ) { next, grew ->
                            monthField = next; validateManualSlots(dayField.text, next.text, yearField.text)
                            if (grew && (next.text.toIntOrNull() in 1..12)) yearFocus.requestFocus()
                        }
                        Text("·", color = LunariumColors.Muted.copy(alpha = 0.65f), fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp))
                        DigitSlotField(
                            yearField, copy.yearPlaceholder, 4, 84.dp, yearFocus, ImeAction.Done, manualInvalid, copy.yearColCd,
                            onImeAction = dismissManualFocus,
                            onBackspaceWhenEmpty = { monthFocus.requestFocus() },
                            onClear = { yearField = TextFieldValue(""); validateManualSlots(dayField.text, monthField.text, "") },
                            onTap = notifySlotTap, onFocusStateChange = { yearFocused = it },
                        ) { next, _ ->
                            yearField = next; validateManualSlots(dayField.text, monthField.text, next.text)
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(18.dp).graphicsLayer { alpha = if (manualInvalid) 1f else 0f },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(copy.invalidDateHint, color = LunariumColors.ScrubGold, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitSlotField(
    value: TextFieldValue,
    placeholder: String,
    maxLength: Int,
    width: Dp,
    focusRequester: FocusRequester,
    imeAction: ImeAction,
    isError: Boolean,
    contentDescription: String,
    onImeAction: () -> Unit,
    onBackspaceWhenEmpty: (() -> Unit)? = null,
    onClear: () -> Unit,
    onTap: () -> Unit = {},
    onFocusStateChange: (Boolean) -> Unit = {},
    onDigitsChange: (TextFieldValue, Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val currentValue by rememberUpdatedState(value)
    val currentOnClear by rememberUpdatedState(onClear)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnFocusStateChange by rememberUpdatedState(onFocusStateChange)
    val currentOnBackspace by rememberUpdatedState(onBackspaceWhenEmpty)
    var suppressedTextAfterClear by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(value.text) {
        if (value.text.isEmpty()) suppressedTextAfterClear = null
    }

    val lineColor = if (isError) LunariumColors.ScrubGold else if (focused) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.34f)
    Column(
        modifier = Modifier.width(width).heightIn(min = 44.dp)
            .pointerInput(maxLength) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    currentOnTap()
                    if (currentValue.text.length >= maxLength) {
                        suppressedTextAfterClear = currentValue.text
                        currentOnClear()
                    }
                }
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { currentOnTap(); focusRequester.requestFocus() }
            .semantics { this.contentDescription = contentDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom,
    ) {
        BasicTextField(
            value = value,
            onValueChange = { incoming ->
                if (suppressedTextAfterClear != null && incoming.text == suppressedTextAfterClear) return@BasicTextField
                val digits = incoming.text.filter { it.isDigit() }.take(maxLength)
                val sanitized = if (digits == incoming.text) incoming else TextFieldValue(digits, TextRange(digits.length))
                onDigitsChange(sanitized, currentValue.text.length < maxLength && digits.length == maxLength)
            },
            singleLine = true,
            cursorBrush = SolidColor(LunariumColors.AccentGold),
            textStyle = TextStyle(color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, letterSpacing = 1.2.sp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
            keyboardActions = KeyboardActions(onNext = { onImeAction() }, onDone = { onImeAction() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                .onFocusChanged { state ->
                    val gained = state.isFocused && !focused
                    focused = state.isFocused
                    currentOnFocusStateChange(state.isFocused)
                    if (gained && currentValue.text.isNotEmpty()) {
                        suppressedTextAfterClear = currentValue.text
                        currentOnClear()
                    }
                }
                .onPreviewKeyEvent { event ->
                    val back = currentOnBackspace
                    if (back != null && event.type == KeyEventType.KeyDown && event.key == Key.Backspace && currentValue.text.isEmpty()) {
                        back(); true
                    } else false
                },
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    if (value.text.isEmpty()) Text(placeholder, color = LunariumColors.Muted.copy(alpha = 0.50f), fontSize = 17.sp, textAlign = TextAlign.Center)
                    innerTextField()
                }
            },
        )
        Box(Modifier.fillMaxWidth().height(1.5.dp).graphicsLayer { scaleY = if (focused) 1f else 0.67f }.background(lineColor))
    }
}

@Composable
private fun PickerModeSegmentedToggle(mode: PickerMode, wheelsLabel: String, manualLabel: String, onModeChange: (PickerMode) -> Unit) {
    Surface(color = Color(0x4214141C), shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, LunariumColors.Border)) {
        Row(Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(PickerMode.WHEELS to wheelsLabel, PickerMode.MANUAL to manualLabel).forEach { (item, label) ->
                val selected = mode == item
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(999.dp))
                        .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable(role = Role.Tab) { onModeChange(item) }.padding(horizontal = 16.dp, vertical = 6.dp),
                ) { Text(label, color = if (selected) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium) }
            }
        }
    }
}

@Composable
private fun WheelColumn(items: List<String>, selectedIndex: Int, contentDescription: String, modifier: Modifier = Modifier, onUserInteract: () -> Unit, onSelectIndex: (Int) -> Unit) {
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(safeIndex)
    val currentOnInteract by rememberUpdatedState(onUserInteract)
    val currentOnSelect by rememberUpdatedState(onSelectIndex)

    LaunchedEffect(safeIndex, items.size) {
        val centered = centeredItemIndex(listState)
        if (centered != safeIndex) {
            if (centered == null || abs(centered - safeIndex) > 10) listState.scrollToItem(safeIndex)
            else listState.animateScrollToItem(safeIndex)
        }
    }
    LaunchedEffect(listState, items.size) {
        snapshotFlow { centeredItemIndex(listState) }.distinctUntilChanged().collectLatest { idx ->
            if (idx != null && idx in items.indices && idx != currentSelected) {
                delay(150L)
                currentOnSelect(idx)
            }
        }
    }

    LazyColumn(
        state = listState, flingBehavior = flingBehavior, contentPadding = PaddingValues(vertical = WHEEL_ITEM_HEIGHT),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    currentOnInteract()
                }
            }
            .semantics { this.contentDescription = contentDescription },
    ) {
        items(items.size) { idx ->
            val selected = idx == safeIndex
            Box(Modifier.fillMaxWidth().height(WHEEL_ITEM_HEIGHT).clickable { currentOnInteract(); scope.launch { listState.animateScrollToItem(idx) } }, contentAlignment = Alignment.Center) {
                Text(items[idx], color = if (selected) LunariumColors.Text else LunariumColors.Muted.copy(alpha = 0.52f), fontSize = if (selected) 16.5.sp else 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

private fun centeredItemIndex(state: LazyListState): Int? {
    val info = state.layoutInfo
    if (info.visibleItemsInfo.isEmpty()) return null
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs((it.offset + it.size / 2) - center) }?.index
}

private fun parseInitialDate(ymd: String?, maxYear: Int): Triple<Int, Int, Int> {
    val parts = ymd?.split('-')
    if (parts?.size == 3) {
        val y = parts[0].toIntOrNull(); val m = parts[1].toIntOrNull(); val d = parts[2].toIntOrNull()
        if (y != null && m != null && d != null && y in MIN_BIRTH_YEAR..maxYear && LunarCalendarMath.birthNoonMillis(y, m, d) != null) {
            return Triple(y, m, d)
        }
    }
    return Triple(1992, 6, 15)
}

private fun daysInMonth(year: Int, month1Based: Int): Int = GregorianCalendar().apply {
    gregorianChange = Date(Long.MIN_VALUE); set(year, month1Based - 1, 1, 12, 0, 0)
}.getActualMaximum(Calendar.DAY_OF_MONTH)
