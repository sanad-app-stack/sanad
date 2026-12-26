package app.sanad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.sanad.BuildConfig
import app.sanad.R
import app.sanad.assistant.AssistantEngine
import app.sanad.assistant.OpenAiEngine
import app.sanad.assistant.ProviderAuthException
import app.sanad.assistant.ProviderId
import app.sanad.assistant.QuotaExceededException
import app.sanad.assistant.SettingsStore
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: SettingsStore,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val online = BuildConfig.ONLINE
    var useModel by remember { mutableStateOf(settings.useModel) }

    BackHandler(onBack = onBack)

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
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            if (!online) {
                SettingsCard {
                    Text(
                        text = stringResource(R.string.settings_offline_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_offline_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            } else {
                SettingsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_model_toggle),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.settings_model_toggle_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = useModel,
                            onCheckedChange = {
                                useModel = it
                                settings.useModel = it
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }
                }

                ProviderId.values().forEach { provider ->
                    ProviderCard(provider = provider, settings = settings)
                }

                Text(
                    text = stringResource(R.string.settings_free_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }

            Text(
                text = stringResource(R.string.settings_privacy),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProviderCard(provider: ProviderId, settings: SettingsStore) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(
        when (provider) {
            ProviderId.GROQ -> R.string.provider_groq
            ProviderId.OPENROUTER -> R.string.provider_openrouter
        },
    )

    var key by remember { mutableStateOf(settings.key(provider)) }
    var model by remember { mutableStateOf(settings.model(provider)) }
    var saved by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testOk by remember { mutableStateOf(false) }
    val usage = settings.usageToday(provider)
    val scope = rememberCoroutineScope()
    val okTemplate = stringResource(R.string.settings_test_ok)
    val authFailed = stringResource(R.string.settings_test_auth)
    val quotaFailed = stringResource(R.string.settings_test_quota)
    val netFailed = stringResource(R.string.settings_test_net)

    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.settings_usage, usage, provider.dailyCap),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = key,
            onValueChange = { key = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.settings_key_for, label)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
            ),
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = model,
            onValueChange = { model = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(provider.defaultModel) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
            ),
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (key.isNotBlank()) {
                TextButton(onClick = {
                    settings.clearKey(provider)
                    key = ""
                    saved = false
                }) {
                    Text(
                        text = stringResource(R.string.settings_clear),
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    settings.setKey(provider, key)
                    settings.setModel(provider, model)
                    saved = true
                },
                enabled = key.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
            ) {
                Text(stringResource(R.string.settings_save))
            }
        }

        if (saved) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_saved),
                style = MaterialTheme.typography.labelSmall,
                color = colors.primary,
            )
        }

        Spacer(Modifier.height(6.dp))

        TextButton(
            onClick = {
                settings.setKey(provider, key)
                settings.setModel(provider, model)
                saved = true
                testing = true
                testResult = null
                scope.launch {
                    val engine: AssistantEngine = when (provider) {
                        ProviderId.GROQ -> OpenAiEngine(
                            baseUrl = "https://api.groq.com/openai/v1",
                            settings = settings,
                            provider = provider,
                        )

                        ProviderId.OPENROUTER -> OpenAiEngine(
                            baseUrl = "https://openrouter.ai/api/v1",
                            settings = settings,
                            provider = provider,
                        )
                    }
                    val result = runCatching { engine.reply("قل أهلاً في جملة قصيرة") }
                    testOk = result.isSuccess
                    testResult = result.fold(
                        onSuccess = { okTemplate.format(it) },
                        onFailure = { error ->
                            when (error) {
                                is ProviderAuthException -> authFailed
                                is QuotaExceededException -> quotaFailed
                                else -> netFailed
                            }
                        },
                    )
                    testing = false
                }
            },
            enabled = key.isNotBlank() && !testing,
        ) {
            Text(
                text = stringResource(
                    if (testing) R.string.settings_testing else R.string.settings_test,
                ),
                color = if (key.isNotBlank()) colors.primary else colors.onSurfaceVariant,
            )
        }

        testResult?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = if (testOk) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline.copy(alpha = 0.7f), shape)
            .padding(18.dp),
    ) {
        content()
    }
}
