package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DhikrEntity
import com.example.ui.components.ConfirmationDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ArabicDisplayStyle
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMid
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAntique
import com.example.ui.theme.GoldLuminous
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.SuccessJade
import com.example.ui.viewmodel.TasbihUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    uiState: TasbihUiState,
    strings: AppStrings,
    onIncrement: () -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onSetTarget: (Int) -> Unit,
    onSelectDhikr: (DhikrEntity) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSetFullScreen: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showCustomTargetDialog by remember { mutableStateOf(false) }
    var showDhikrSheet by remember { mutableStateOf(false) }

    if (uiState.isFullScreen) {
        BackHandler { onSetFullScreen(false) }
    }

    val activeDhikr = uiState.activeDhikr
    val targetPresets = listOf(33, 99, 100, 1000)
    val isTargetReached = uiState.activeCount >= uiState.activeTarget && uiState.activeTarget > 0

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (uiState.isFullScreen) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(EmeraldDeep, Color(0xFF031913))
                        )
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        val dialSize = (maxWidth * 0.72f).coerceIn(224.dp, 310.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = if (uiState.isFullScreen) 24.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Controls Row: Dhikr picker + Fullscreen / Sound / Vibrate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (uiState.isFullScreen) {
                        Color.White.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = if (uiState.isFullScreen) 0.dp else 1.dp,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable { showDhikrSheet = true }
                        .testTag("tasbih_select_dhikr_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activeDhikr?.transliteration ?: strings.selectDhikrLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (uiState.isFullScreen) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = strings.selectDhikrLabel,
                            tint = if (uiState.isFullScreen) GoldLuminous else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleSound(!uiState.settings.soundEnabled) },
                        modifier = Modifier.testTag("tasbih_toggle_sound")
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = strings.soundLabel,
                            tint = if (uiState.isFullScreen) {
                                if (uiState.settings.soundEnabled) GoldLuminous else Color.White.copy(alpha = 0.5f)
                            } else {
                                if (uiState.settings.soundEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = { onToggleVibration(!uiState.settings.vibrationEnabled) },
                        modifier = Modifier.testTag("tasbih_toggle_vibration")
                    ) {
                        Icon(
                            imageVector = if (uiState.settings.vibrationEnabled) {
                                Icons.Filled.Vibration
                            } else {
                                Icons.Outlined.Vibration
                            },
                            contentDescription = strings.vibrationLabel,
                            tint = if (uiState.isFullScreen) {
                                if (uiState.settings.vibrationEnabled) GoldLuminous else Color.White.copy(alpha = 0.5f)
                            } else {
                                if (uiState.settings.vibrationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = { onSetFullScreen(!uiState.isFullScreen) },
                        modifier = Modifier.testTag("tasbih_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isFullScreen) {
                                Icons.Filled.CloseFullscreen
                            } else {
                                Icons.Filled.OpenInFull
                            },
                            contentDescription = if (uiState.isFullScreen) {
                                strings.exitFullScreenLabel
                            } else {
                                strings.fullScreenLabel
                            },
                            tint = if (uiState.isFullScreen) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Active Dhikr Arabic Text & Translation
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activeDhikr != null) {
                    Text(
                        text = activeDhikr.arabicText,
                        style = ArabicDisplayStyle,
                        color = if (uiState.isFullScreen) GoldLuminous else MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (strings.languageCode == "en" && activeDhikr.translationEn.isNotBlank()) {
                            activeDhikr.translationEn
                        } else {
                            activeDhikr.translationMs
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (uiState.isFullScreen) {
                            Color.White.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center
                    )
                }

                AnimatedVisibility(
                    visible = isTargetReached,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (uiState.isFullScreen) GoldAntique.copy(alpha = 0.25f) else SuccessJade.copy(alpha = 0.14f),
                        modifier = Modifier.padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = if (uiState.isFullScreen) GoldLuminous else SuccessJade,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.targetReachedBanner,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.isFullScreen) GoldLuminous else SuccessJade
                            )
                        }
                    }
                }
            }

            // Centerpiece Tactile Tasbih Bead Ring + Counter Dome
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                label = "tap_scale"
            )
            val animatedProgress by animateFloatAsState(
                targetValue = uiState.counterProgressFraction,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 240f),
                label = "arc_progress"
            )

            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(dialSize),
                contentAlignment = Alignment.Center
            ) {
                // Outer animated progress arc + decorative bead markers
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val beadOrbitRadius = (size.minDimension / 2f) - 2.dp.toPx()
                    val arcInset = 18.dp.toPx()
                    val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // 33 subtle bead markers around the outer rim
                    val totalBeads = 33
                    val litBeads = (animatedProgress * totalBeads).toInt()
                    for (i in 0 until totalBeads) {
                        val angleRad = ((i.toFloat() / totalBeads) * 360f - 90f) * (PI / 180.0)
                        val bx = center.x + beadOrbitRadius * cos(angleRad).toFloat()
                        val by = center.y + beadOrbitRadius * sin(angleRad).toFloat()
                        drawCircle(
                            color = if (i < litBeads) {
                                GoldLuminous
                            } else {
                                if (uiState.isFullScreen) {
                                    Color.White.copy(alpha = 0.16f)
                                } else {
                                    GoldAntique.copy(alpha = 0.22f)
                                }
                            },
                            radius = if (i < litBeads) 3.8.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(bx, by)
                        )
                    }

                    // Inner track ring
                    drawArc(
                        color = if (uiState.isFullScreen) {
                            Color.White.copy(alpha = 0.12f)
                        } else {
                            EmeraldPrimary.copy(alpha = 0.12f)
                        },
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Active gold sweep arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(GoldAntique, GoldLuminous, GoldAntique)
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(arcInset, arcInset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                // Tappable Emerald Dome Button
                Box(
                    modifier = Modifier
                        .size(dialSize - 56.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(EmeraldMid, EmeraldPrimary, EmeraldDeep)
                            )
                        )
                        .border(
                            width = 2.dp,
                            color = GoldLuminous.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true, color = GoldLuminous.copy(alpha = 0.45f)),
                            onClick = onIncrement
                        )
                        .testTag("tasbih_main_counter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${uiState.activeCount}",
                            fontFamily = PlayfairFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (uiState.activeCount >= 1000) 48.sp else 64.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${strings.roundLabel} ${uiState.activeTarget}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldLuminous
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.tapToCount,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            // Bottom Action Bar: Undo & Reset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onUndo,
                    enabled = uiState.activeCount > 0 || uiState.canUndo,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("tasbih_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = strings.undoLabel,
                        modifier = Modifier.size(18.dp),
                        tint = if (uiState.isFullScreen) GoldLuminous else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.undoLabel,
                        color = if (uiState.isFullScreen) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                FilledTonalIconButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("tasbih_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = strings.resetLabel
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.testTag("tasbih_reset_text_button")
                ) {
                    Text(
                        text = strings.resetLabel,
                        color = if (uiState.isFullScreen) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.error
                    )
                }
            }

            // Target Selector Chips (hidden only in distraction-free full screen? Keep accessible as subtle chips or hide for pure focus)
            if (!uiState.isFullScreen) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    targetPresets.forEach { preset ->
                        val selected = uiState.activeTarget == preset
                        FilterChip(
                            selected = selected,
                            onClick = { onSetTarget(preset) },
                            label = { Text("$preset") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("tasbih_target_chip_$preset")
                        )
                    }
                    val isCustomSelected = uiState.activeTarget !in targetPresets
                    FilterChip(
                        selected = isCustomSelected,
                        onClick = { showCustomTargetDialog = true },
                        label = {
                            Text(if (isCustomSelected) "${strings.customTargetLabel} (${uiState.activeTarget})" else strings.customTargetLabel)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("tasbih_target_chip_custom")
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showResetDialog) {
        ConfirmationDialog(
            title = strings.resetConfirmTitle,
            body = strings.resetConfirmBody,
            confirmLabel = strings.confirmResetLabel,
            cancelLabel = strings.cancelLabel,
            isDestructive = true,
            onConfirm = {
                showResetDialog = false
                onReset()
            },
            onDismiss = { showResetDialog = false }
        )
    }

    if (showCustomTargetDialog) {
        CustomTargetDialog(
            currentTarget = uiState.activeTarget,
            strings = strings,
            onSave = { newTarget ->
                onSetTarget(newTarget)
                showCustomTargetDialog = false
            },
            onDismiss = { showCustomTargetDialog = false }
        )
    }

    if (showDhikrSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showDhikrSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = strings.selectDhikrLabel,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                ) {
                    items(uiState.allDhikr, key = { it.id }) { item ->
                        val isSelected = item.id == uiState.activeDhikrId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectDhikr(item)
                                    showDhikrSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.transliteration,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${strings.roundLabel}: ${item.suggestedTarget}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun CustomTargetDialog(
    currentTarget: Int,
    strings: AppStrings,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf(currentTarget.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.customTargetDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() }.take(6)
                        error = null
                    },
                    label = { Text(strings.enterTargetHint) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_target_input")
                )
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = input.toIntOrNull()
                    if (value == null || value <= 0) {
                        error = strings.validationPositiveNumber
                    } else {
                        onSave(value)
                    }
                },
                modifier = Modifier.testTag("custom_target_save_button")
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelLabel)
            }
        }
    )
}
