@file:OptIn(ExperimentalMaterial3Api::class)

package app.sonyremote.tv.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.sonyremote.tv.R
import app.sonyremote.tv.SonyKey
import app.sonyremote.tv.TransportMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

private const val REPEAT_DELAY_MS = 450L
private const val REPEAT_INTERVAL_MS = 160L

@Composable
fun RemoteApp(viewModel: RemoteViewModel = viewModel()) {
    val pal = LocalRemotePalette.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    // Opening (or coming back to) the app wakes the TV if it is in standby
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.wakeIfStandby() }

    Scaffold(
        containerColor = pal.background,
        topBar = {
            RemoteTopBar(
                title = state.settings.name.ifBlank { stringResource(R.string.default_tv_name) },
                onSettings = viewModel::openSettings,
            )
        },
        bottomBar = {
            RemoteTabs(selected = pagerState.currentPage) { page ->
                scope.launch { pagerState.animateScrollToPage(page) }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding(),
        ) {
            StatusLine(
                text = state.status,
                tone = state.tone,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) { page ->
                val scroll = rememberScrollState()
                val scrollable = page != 0
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (scrollable) Modifier.verticalScroll(scroll) else Modifier),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (page == 0) {
                        RemotePage(
                            onKey = viewModel::press,
                            onSendText = viewModel::sendText,
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxSize()
                                .padding(horizontal = 20.dp)
                                .padding(vertical = 12.dp),
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 16.dp),
                        ) {
                            NumbersPage(onKey = viewModel::press)
                        }
                    }
                }
            }
        }
    }

    if (state.showSettings) {
        SettingsSheet(state = state, viewModel = viewModel)
    }
}

@Composable
private fun RemoteTopBar(title: String, onSettings: () -> Unit) {
    val pal = LocalRemotePalette.current
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = {
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.cd_settings))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = pal.brand,
            titleContentColor = Color.White,
            actionIconContentColor = Color.White,
        ),
    )
}

@Composable
private fun RemoteTabs(selected: Int, onSelect: (Int) -> Unit) {
    val pal = LocalRemotePalette.current
    NavigationBar(containerColor = pal.surface) {
        NavigationBarItem(
            selected = selected == 0,
            onClick = { onSelect(0) },
            icon = { Icon(Icons.Filled.SettingsRemote, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_remote)) },
        )
        NavigationBarItem(
            selected = selected == 1,
            onClick = { onSelect(1) },
            icon = { Icon(Icons.Filled.Dialpad, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_numbers)) },
        )
    }
}

@Composable
private fun StatusLine(text: String, tone: Tone, modifier: Modifier = Modifier) {
    val pal = LocalRemotePalette.current
    val color = when (tone) {
        Tone.IDLE -> pal.muted
        Tone.OK -> pal.good
        Tone.WARN -> pal.warning
        Tone.ERROR -> pal.bad
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(text, color = pal.muted, fontSize = 13.sp)
    }
}

// ---------------------------------------------------------------- pages

@Composable
private fun RemotePage(
    onKey: (SonyKey) -> Unit,
    onSendText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = LocalRemotePalette.current
    var touchpadMode by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyButton(
                onPress = { onKey(SonyKey.INPUT) },
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.key_input),
            )
            KeyButton(
                onPress = { onKey(SonyKey.HOME) },
                modifier = Modifier.weight(1f),
                label = "Home",
                container = pal.accent,
                content = Color.White,
            )
            KeyButton(
                onPress = { onKey(SonyKey.SEN) },
                modifier = Modifier.weight(1f),
                label = "SEN",
                container = pal.accent,
                content = Color.White,
            )
            KeyButton(
                onPress = { onKey(SonyKey.POWER) },
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.PowerSettingsNew,
                description = stringResource(R.string.key_power),
                container = pal.powerRed,
                content = Color.White,
            )
        }

        NavModeToggle(touchpad = touchpadMode, onChange = { touchpadMode = it })

        // The navigation area grows to fill the free height so the remote is not squeezed
        // into the top third of tall screens
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (touchpadMode) {
                Touchpad(onKey = onKey, modifier = Modifier.fillMaxSize())
            } else {
                DPad(onKey)
            }
        }

        AudioRow(onKey)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyButton(onPress = { onKey(SonyKey.OPTIONS) }, modifier = Modifier.weight(1f), label = stringResource(R.string.key_options))
            KeyButton(onPress = { onKey(SonyKey.BACK) }, modifier = Modifier.weight(1f), label = stringResource(R.string.key_back))
            KeyButton(onPress = { onKey(SonyKey.EXIT) }, modifier = Modifier.weight(1f), label = stringResource(R.string.key_exit))
            KeyButton(onPress = { onKey(SonyKey.JUMP) }, modifier = Modifier.weight(1f), label = stringResource(R.string.key_jump))
        }

        TextInputBar(onSend = onSendText)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NavModeToggle(touchpad: Boolean, onChange: (Boolean) -> Unit) {
    // Material 3 Expressive connected toggle group: the buttons morph/squish on press
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        ToggleButton(
            checked = !touchpad,
            onCheckedChange = { onChange(false) },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
        ) {
            Text(stringResource(R.string.nav_dpad))
        }
        ToggleButton(
            checked = touchpad,
            onCheckedChange = { onChange(true) },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
        ) {
            Text(stringResource(R.string.nav_touchpad))
        }
    }
}

/**
 * A trackpad surface. A swipe moves the focus (mapped to a D-pad arrow by the dominant
 * axis), a tap confirms (OK), a long press goes back. The TV has no network pointer API,
 * so this drives the same focus navigation the arrows do.
 */
@Composable
private fun Touchpad(onKey: (SonyKey) -> Unit, modifier: Modifier = Modifier) {
    val pal = LocalRemotePalette.current
    val view = LocalView.current
    val threshold = with(LocalDensity.current) { 36.dp.toPx() }
    var acc by remember { mutableStateOf(Offset.Zero) }

    fun haptic() = view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(pal.ring)
            .border(1.dp, pal.line, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { acc = Offset.Zero },
                    onDrag = { change, delta ->
                        acc += delta
                        change.consume()
                    },
                    onDragEnd = {
                        val dx = acc.x
                        val dy = acc.y
                        if (max(abs(dx), abs(dy)) >= threshold) {
                            val key = if (abs(dx) > abs(dy)) {
                                if (dx > 0) SonyKey.RIGHT else SonyKey.LEFT
                            } else {
                                if (dy > 0) SonyKey.DOWN else SonyKey.UP
                            }
                            haptic()
                            onKey(key)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        haptic()
                        onKey(SonyKey.CONFIRM)
                    },
                    onLongPress = {
                        haptic()
                        onKey(SonyKey.BACK)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.touchpad_hint),
            color = pal.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

/**
 * A text bar that types into the focused text field on the TV: paste from the phone
 * clipboard or type, then send via Scalar setTextForm.
 */
@Composable
private fun TextInputBar(onSend: (String) -> Unit) {
    val pal = LocalRemotePalette.current
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.hint_text_field)) },
            singleLine = true,
        )
        IconButton(onClick = { clipboard.getText()?.let { text = it.text } }) {
            Icon(Icons.Filled.ContentPaste, contentDescription = stringResource(R.string.cd_paste), tint = pal.ink)
        }
        IconButton(
            onClick = {
                if (text.isNotBlank()) {
                    onSend(text)
                    text = ""
                }
            },
        ) {
            Icon(Icons.Filled.Send, contentDescription = stringResource(R.string.cd_send_text), tint = pal.accent)
        }
    }
}

@Composable
private fun NumbersPage(onKey: (SonyKey) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { digits ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    digits.forEach { digit ->
                        DigitKey(digit, onKey, Modifier.weight(1f))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyButton(
                    onPress = { onKey(SonyKey.INFO) },
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.key_info),
                    height = 56.dp,
                )
                DigitKey(0, onKey, Modifier.weight(1f))
                KeyButton(
                    onPress = { onKey(SonyKey.BACK) },
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.key_back),
                    height = 56.dp,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ColorKey(SonyKey.RED, stringResource(R.string.color_red), Color(0xFFC0332A), onKey, Modifier.weight(1f))
            ColorKey(SonyKey.GREEN, stringResource(R.string.color_green), Color(0xFF1B7F3B), onKey, Modifier.weight(1f))
            ColorKey(SonyKey.YELLOW, stringResource(R.string.color_yellow), Color(0xFFF2C200), onKey, Modifier.weight(1f))
            ColorKey(SonyKey.BLUE, stringResource(R.string.color_blue), Color(0xFF1A56DB), onKey, Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MediaKey(Icons.Filled.FastRewind, stringResource(R.string.media_rewind), SonyKey.REWIND, onKey, Modifier.weight(1f))
            MediaKey(Icons.Filled.PlayArrow, stringResource(R.string.media_play), SonyKey.PLAY, onKey, Modifier.weight(1f))
            MediaKey(Icons.Filled.Pause, stringResource(R.string.media_pause), SonyKey.PAUSE, onKey, Modifier.weight(1f))
            MediaKey(Icons.Filled.Stop, stringResource(R.string.media_stop), SonyKey.STOP, onKey, Modifier.weight(1f))
            MediaKey(Icons.Filled.FastForward, stringResource(R.string.media_forward), SonyKey.FORWARD, onKey, Modifier.weight(1f))
        }

        AudioRow(onKey)
    }
}

@Composable
private fun DigitKey(digit: Int, onKey: (SonyKey) -> Unit, modifier: Modifier) {
    KeyButton(
        onPress = { onKey(SonyKey.valueOf("NUM$digit")) },
        modifier = modifier,
        label = digit.toString(),
        height = 56.dp,
        fontSize = 20.sp,
    )
}

@Composable
private fun ColorKey(key: SonyKey, description: String, color: Color, onKey: (SonyKey) -> Unit, modifier: Modifier) {
    KeyButton(
        onPress = { onKey(key) },
        modifier = modifier,
        description = description,
        container = color,
        outline = false,
    )
}

@Composable
private fun MediaKey(icon: ImageVector, description: String, key: SonyKey, onKey: (SonyKey) -> Unit, modifier: Modifier) {
    KeyButton(
        onPress = { onKey(key) },
        modifier = modifier,
        icon = icon,
        description = description,
    )
}

@Composable
private fun DPad(onKey: (SonyKey) -> Unit) {
    val pal = LocalRemotePalette.current
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .clip(CircleShape)
                .background(pal.ring)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ArrowKey(Icons.Filled.KeyboardArrowUp, stringResource(R.string.key_up), SonyKey.UP, onKey)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArrowKey(Icons.Filled.KeyboardArrowLeft, stringResource(R.string.key_left), SonyKey.LEFT, onKey)
                KeyButton(
                    onPress = { onKey(SonyKey.CONFIRM) },
                    modifier = Modifier.width(64.dp),
                    label = "OK",
                    description = stringResource(R.string.key_confirm),
                    container = pal.okKey,
                    content = Color.White,
                    shape = CircleShape,
                    height = 64.dp,
                    fontSize = 16.sp,
                    outline = false,
                )
                ArrowKey(Icons.Filled.KeyboardArrowRight, stringResource(R.string.key_right), SonyKey.RIGHT, onKey)
            }
            ArrowKey(Icons.Filled.KeyboardArrowDown, stringResource(R.string.key_down), SonyKey.DOWN, onKey)
        }
    }
}

@Composable
private fun ArrowKey(icon: ImageVector, description: String, key: SonyKey, onKey: (SonyKey) -> Unit) {
    KeyButton(
        onPress = { onKey(key) },
        modifier = Modifier.width(64.dp),
        icon = icon,
        description = description,
        shape = CircleShape,
        height = 64.dp,
        repeat = true,
    )
}

@Composable
private fun AudioRow(onKey: (SonyKey) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Spacer(Modifier.height(16.dp))
            KeyButton(
                onPress = { onKey(SonyKey.MUTE) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.VolumeOff,
                description = stringResource(R.string.key_mute),
            )
        }
        RockerGroup(
            label = "VOL",
            downDescription = stringResource(R.string.key_vol_down),
            upDescription = stringResource(R.string.key_vol_up),
            down = SonyKey.VOLUME_DOWN,
            up = SonyKey.VOLUME_UP,
            onKey = onKey,
            modifier = Modifier.weight(2f),
        )
        RockerGroup(
            label = "CH",
            downDescription = stringResource(R.string.key_ch_down),
            upDescription = stringResource(R.string.key_ch_up),
            down = SonyKey.CHANNEL_DOWN,
            up = SonyKey.CHANNEL_UP,
            onKey = onKey,
            modifier = Modifier.weight(2f),
        )
    }
}

@Composable
private fun RockerGroup(
    label: String,
    downDescription: String,
    upDescription: String,
    down: SonyKey,
    up: SonyKey,
    onKey: (SonyKey) -> Unit,
    modifier: Modifier,
) {
    val pal = LocalRemotePalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            textAlign = TextAlign.Center,
            color = pal.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            KeyButton(
                onPress = { onKey(down) },
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Remove,
                description = downDescription,
                repeat = true,
            )
            KeyButton(
                onPress = { onKey(up) },
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Add,
                description = upDescription,
                repeat = true,
            )
        }
    }
}

// ---------------------------------------------------------------- key button

/**
 * A remote key. A tap fires on release, so a swipe that starts on a key (the pager takes
 * the gesture over) never presses it. With [repeat], holding the key keeps firing it.
 */
@Composable
private fun KeyButton(
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    description: String? = label,
    container: Color = LocalRemotePalette.current.surface,
    content: Color = LocalRemotePalette.current.ink,
    shape: Shape = RoundedCornerShape(24.dp),
    height: Dp = 48.dp,
    fontSize: TextUnit = 13.sp,
    repeat: Boolean = false,
    outline: Boolean = true,
) {
    val pal = LocalRemotePalette.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val currentPress by rememberUpdatedState(onPress)
    var pressed by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }

    fun fire() {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        currentPress()
    }

    Box(
        modifier = modifier
            .height(height)
            .alpha(if (pressed) 0.7f else 1f)
            .shadow(1.dp, shape)
            .clip(shape)
            .background(container)
            .then(if (outline) Modifier.border(1.dp, pal.line, shape) else Modifier)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (description != null) contentDescription = description
                onClick {
                    fire()
                    true
                }
            }
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        held = false
                        val job = if (repeat) {
                            scope.launch {
                                delay(REPEAT_DELAY_MS)
                                held = true
                                while (isActive) {
                                    fire()
                                    delay(REPEAT_INTERVAL_MS)
                                }
                            }
                        } else {
                            null
                        }
                        tryAwaitRelease()
                        job?.cancel()
                        pressed = false
                    },
                    onTap = {
                        if (!held) fire()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content)
        } else if (label != null) {
            Text(
                text = label,
                color = content,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsSheet(state: UiState, viewModel: RemoteViewModel) {
    val pal = LocalRemotePalette.current
    ModalBottomSheet(
        onDismissRequest = viewModel::closeSettings,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = pal.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.title_connection), style = MaterialTheme.typography.titleLarge, color = pal.ink)
            if (state.version.isNotBlank()) {
                Text(stringResource(R.string.version_label, state.version), color = pal.muted, fontSize = 13.sp)
            }
            OutlinedButton(onClick = viewModel::checkUpdate, enabled = !state.checkingUpdate) {
                Text(if (state.checkingUpdate) stringResource(R.string.checking) else stringResource(R.string.check_update))
            }
            state.update?.let { update ->
                Text(update.message, color = pal.ink, fontSize = 13.sp)
                if (update.linkLabel != null && update.linkUrl != null) {
                    val uriHandler = LocalUriHandler.current
                    Button(onClick = { uriHandler.openUri(update.linkUrl) }) { Text(update.linkLabel) }
                }
            }

            OutlinedButton(onClick = viewModel::discover, enabled = !state.discovering) {
                Text(if (state.discovering) stringResource(R.string.searching) else stringResource(R.string.find_tv))
            }
            state.discoverMessage?.let { Text(it, color = pal.muted, fontSize = 13.sp) }

            state.devices.forEach { device ->
                OutlinedButton(
                    onClick = { viewModel.choose(device) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(device.name, fontWeight = FontWeight.SemiBold)
                        if (device.model.isNotBlank()) {
                            Text(device.model, color = pal.muted, fontSize = 12.sp)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.settings.ip,
                    onValueChange = viewModel::setIp,
                    label = { Text(stringResource(R.string.field_ip)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(2f),
                )
                OutlinedTextField(
                    value = state.settings.psk,
                    onValueChange = viewModel::setPsk,
                    label = { Text(stringResource(R.string.field_psk)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = state.settings.mac,
                onValueChange = viewModel::setMac,
                label = { Text(stringResource(R.string.field_mac)) },
                supportingText = { Text(stringResource(R.string.field_mac_help)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(stringResource(R.string.how_to_send), fontWeight = FontWeight.SemiBold, color = pal.ink)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransportMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.mode == mode,
                        onClick = { viewModel.setMode(mode) },
                        enabled = mode != TransportMode.IR || state.irAvailable,
                        label = { Text(stringResource(mode.labelRes)) },
                    )
                }
            }
            if (!state.irAvailable) {
                Text(
                    stringResource(R.string.no_ir),
                    color = pal.muted,
                    fontSize = 13.sp,
                )
            }
            Text(
                stringResource(R.string.tv_setup_hint),
                color = pal.muted,
                fontSize = 13.sp,
            )

            Text(
                stringResource(R.string.recent_commands),
                style = MaterialTheme.typography.titleMedium,
                color = pal.ink,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (state.log.isEmpty()) {
                Text(stringResource(R.string.log_empty), color = pal.muted, fontSize = 13.sp)
            } else {
                state.log.forEach { entry -> LogRow(entry) }
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val pal = LocalRemotePalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(entry.time, color = pal.muted, fontSize = 12.sp, modifier = Modifier.width(64.dp))
        Text(entry.key, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(96.dp))
        Text(
            text = if (entry.ok) {
                stringResource(R.string.log_ok, entry.detail)
            } else {
                stringResource(R.string.log_failed, entry.detail)
            },
            color = if (entry.ok) pal.good else pal.warning,
            fontSize = 12.sp,
        )
    }
}
