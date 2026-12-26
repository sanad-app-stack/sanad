package app.sanad.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.sanad.R
import app.sanad.BuildConfig
import app.sanad.assistant.EngineStrings
import app.sanad.assistant.HybridEngine
import app.sanad.assistant.LocalEngine
import app.sanad.assistant.ProviderId
import app.sanad.assistant.ProviderRouter
import app.sanad.assistant.SettingsStore
import app.sanad.reminders.ReminderFormatter
import app.sanad.assistant.Speaker
import app.sanad.reminders.AlarmScheduler
import app.sanad.reminders.ReminderStore
import kotlinx.coroutines.launch
import java.util.Locale

private const val KEY_MIC_DISCLOSURE = "mic_disclosure_seen"

data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    store: ReminderStore,
    scheduler: AlarmScheduler,
    settings: SettingsStore,
    onReminderChanged: () -> Unit,
    initialPrompt: String? = null,
    initialMessages: List<ChatMessage> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val locale = remember(context) { context.resources.configuration.locales[0] }

    val engineStrings = EngineStrings(
        capabilityNote = stringResource(R.string.capability_note),
        reminderCreated = stringResource(R.string.reminder_created),
        allExhausted = stringResource(R.string.engine_all_exhausted),
    )
    val micDenied = stringResource(R.string.mic_permission_denied)
    val micLabel = stringResource(R.string.action_mic)
    val micDisclosure = stringResource(R.string.mic_disclosure)
    val prefs = remember { context.getSharedPreferences("sanad", android.content.Context.MODE_PRIVATE) }
    var disclosureSeen by remember { mutableStateOf(prefs.getBoolean(KEY_MIC_DISCLOSURE, false)) }

    val useModel = remember { mutableStateOf(settings.useModel) }
    val localEngine = remember(engineStrings, locale) {
        LocalEngine(store = store, scheduler = scheduler, strings = engineStrings, locale = locale)
    }
    val hasKey = remember { ProviderId.values().any { settings.key(it).isNotBlank() } }
    val engine = remember(useModel.value, locale, hasKey) {
        val remote = if (BuildConfig.ONLINE && useModel.value && hasKey) {
            ProviderRouter(settings = settings, strings = engineStrings) {
                buildString {
                    append("انت سند، مساعد شخصي على تليفون المستخدم. ")
                    append("اتكلم بالعربي المصري البسيط، ولو المستخدم كتب بلغة تانية رد بنفس لغته. ")
                    append("خلي الردود قصيرة، جملتين أو تلاتة، لأنها بتتقرا بصوت عالي. ")
                    append("متقولش إنك موديل من جوجل ولا تشرح ازاي شغال، ولو مش عارف حاجة قول مش عارف.")
                    val upcoming = store.upcoming().take(5)
                    if (upcoming.isNotEmpty()) {
                        append("\n\nتذكيرات المستخدم الجاية:\n")
                        upcoming.forEach { reminder ->
                            append("- ")
                            append(ReminderFormatter.format(reminder.atMillis, locale))
                            append(": ")
                            append(reminder.title)
                            append("\n")
                        }
                    }
                }
            }
        } else {
            null
        }
        HybridEngine(local = localEngine, remote = remote)
    }

    val speaker = remember { Speaker(context) }
    DisposableEffect(Unit) {
        onDispose { speaker.shutdown() }
    }

    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(initialMessages) } }
    var input by rememberSaveable { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    BackHandler(onBack = onBack)

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || thinking) return
        input = ""
        messages.add(ChatMessage(text = text, fromUser = true))
        thinking = true
        scope.launch {
            val reply = engine.reply(text)
            messages.add(ChatMessage(text = reply, fromUser = false))
            thinking = false
            onReminderChanged()
            speaker.speak(reply, locale)
        }
    }

    val recognizer = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) input = spoken
        }
    }

    fun showDisclosureOnce() {
        if (!disclosureSeen) {
            disclosureSeen = true
            prefs.edit().putBoolean(KEY_MIC_DISCLOSURE, true).apply()
            hint = micDisclosure
        }
    }

    fun listen() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, micLabel)
        }
        runCatching { recognizer.launch(intent) }
            .onFailure { hint = null }
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            listen()
        } else {
            hint = micDenied
        }
    }

    LaunchedEffect(Unit) {
        val prompt = initialPrompt?.trim()
        if (!prompt.isNullOrEmpty() && messages.isEmpty()) {
            messages.add(ChatMessage(text = prompt, fromUser = true))
            thinking = true
            val reply = engine.reply(prompt)
            messages.add(ChatMessage(text = reply, fromUser = false))
            thinking = false
            onReminderChanged()
            speaker.speak(reply, locale)
        }
    }

    LaunchedEffect(messages.size, thinking) {
        val target = messages.lastIndex
        if (target >= 0) listState.animateScrollToItem(target)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.onSurface,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.chat_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SanadMark(size = 56.dp)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = stringResource(R.string.chat_empty_state),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(messages) { _, message ->
                    MessageBubble(message)
                }
            }
        }

        hint?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            TextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = stringResource(R.string.chat_input_hint),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                shape = RoundedCornerShape(22.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    disabledContainerColor = colors.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                ),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = {
                    showDisclosureOnce()
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) listen() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.surfaceVariant,
                    contentColor = colors.primary,
                ),
            ) {
                MicIcon(tint = colors.primary)
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { send() },
                enabled = input.isNotBlank() && !thinking,
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledContainerColor = colors.surfaceVariant,
                    disabledContentColor = colors.onSurfaceVariant,
                ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.action_send),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun MicIcon(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.34f, h * 0.04f),
            size = Size(w * 0.32f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        )
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.22f),
            size = Size(w * 0.68f, h * 0.52f),
            style = Stroke(width = w * 0.09f),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.74f),
            end = Offset(w * 0.5f, h * 0.94f),
            strokeWidth = w * 0.09f,
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage) {
    val colors = MaterialTheme.colorScheme
    val bubbleShape = if (message.fromUser) {
        RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
    } else {
        RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start,
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (message.fromUser) colors.onPrimary else colors.onSurface,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(bubbleShape)
                .background(if (message.fromUser) colors.primary else colors.surface)
                .border(
                    width = 1.dp,
                    color = if (message.fromUser) Color.Transparent else colors.outline.copy(alpha = 0.7f),
                    shape = bubbleShape,
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}
