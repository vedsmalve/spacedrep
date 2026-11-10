package com.spacedrep.app.presentation.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.presentation.TasksViewModel
import com.spacedrep.app.presentation.components.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FsrsSettingsScreen(
    viewModel: TasksViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current

    var retentionSliderValue by remember(settings.requestRetention) {
        mutableFloatStateOf((settings.requestRetention * 100).toFloat())
    }

    var maxIntervalText by rememberSaveable(settings.maximumInterval) {
        mutableStateOf(settings.maximumInterval.toString())
    }

    @Composable
    fun GuideCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Text(
                    text = "How SpacedRep Schedules Revisions",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "SpacedRep uses the FSRS-6 (Free Spaced Repetition Scheduler) algorithm to optimize your study time. It models memory stability and difficulty to schedule revisions right before recall decays.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }

    @Composable
    fun ParametersControls() {
        SettingsGroupHeader(title = "Retention")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Target Retention",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${retentionSliderValue.roundToInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Slider(
                    value = retentionSliderValue,
                    onValueChange = {
                        retentionSliderValue = it
                        viewModel.updateTargetRetention((it.roundToInt() / 100.0))
                    },
                    valueRange = 80f..95f,
                    steps = 14
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Determines the 'risk' of forgetting you are willing to accept. When a topic's retrievability falls to this level, it is scheduled for review.\n\n" +
                        "• Higher (90%+): Results in shorter intervals and stronger memory, but requires more daily reviews.\n" +
                        "• Lower (80-85%): Allows for longer intervals and less study time, but you will forget topics more often.",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))

        SettingsGroupHeader(title = "Limits")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = tokens.cardElevation
        ) {
            Column(modifier = Modifier.padding(tokens.cardPadding)) {
                Text(
                    text = "Maximum Interval (days)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = maxIntervalText,
                    onValueChange = { text ->
                        maxIntervalText = text
                        text.toIntOrNull()?.let { days ->
                            if (days in 1..36500) {
                                viewModel.updateMaxInterval(days)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "The longest time to wait before reviewing a topic again. Example: Set to 365 days to ensure you review every topic at least once a year. Default is 36,500 days (100 years).",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = { Text("Algorithm Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val bottomPad = innerPadding.calculateBottomPadding() + 24.dp
        Box(modifier = Modifier.adaptiveScaffoldContainer(innerPadding, applyBottomPadding = false).imePadding()) {
            if (adaptive.useTwoPane) {
                AdaptiveTwoPane(
                    adaptiveInfo = adaptive,
                    firstWeight = 0.42f,
                    secondWeight = 0.58f,
                    firstPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 8.dp,
                                    bottom = bottomPad
                                )
                        ) {
                            GuideCard()
                        }
                    },
                    secondPane = {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    end = if (adaptive.isVerticalSeparatingHinge) adaptive.horizontalGutter else 0.dp,
                                    top = 8.dp,
                                    bottom = bottomPad
                                )
                        ) {
                            ParametersControls()
                        }
                    }
                )
            } else {
                AdaptiveCenteredColumnBox {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = adaptive.horizontalGutter,
                                end = adaptive.horizontalGutter,
                                top = 8.dp,
                                bottom = bottomPad
                            )
                    ) {
                        GuideCard()
                        Spacer(modifier = Modifier.height(tokens.sectionSpacing + 4.dp))
                        ParametersControls()
                    }
                }
            }
        }
    }
}
