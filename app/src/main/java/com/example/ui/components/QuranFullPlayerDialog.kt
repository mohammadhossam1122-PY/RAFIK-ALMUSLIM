package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.QuranAudioState
import com.example.ui.theme.IslamicGold

@Composable
fun QuranFullPlayerDialog(
    audioState: QuranAudioState,
    onTogglePlayPause: () -> Unit,
    onSeekAudio: (Float) -> Unit,
    onSkipForward10s: () -> Unit,
    onSkipBackward10s: () -> Unit,
    onPlayNextSurah: () -> Unit,
    onPlayPreviousSurah: () -> Unit,
    onOpenReciterSelector: () -> Unit,
    onToggleSingleAyahOnly: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val surah = audioState.currentSurah ?: audioState.currentAyah?.let { com.example.data.repository.QuranBuiltinData.findSurahByNumber(it.surahNumber) } ?: return
    val currentAyah = audioState.currentAyah
    val reciter = audioState.reciter

    var isUserDraggingSlider by remember { mutableStateOf(false) }
    var sliderTempFraction by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f)
                .padding(bottom = 16.dp)
                .testTag("dialog_quran_full_player")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_dismiss_full_player")
                    ) {
                        Icon(imageVector = Icons.Filled.KeyboardArrowDown, contentDescription = "إغلاق المشغل")
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (currentAyah != null) "تلاوة الآية الكريمة" else "مشغّل القرآن الكريم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (currentAyah != null) "سورة ${currentAyah.surahNameAr} • الآية ${currentAyah.numberInSurah}" else "تلاوة مباركة مباشرة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Reciter switch shortcut button
                    IconButton(
                        onClick = onOpenReciterSelector,
                        modifier = Modifier.testTag("btn_change_reciter_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = "تغيير القارئ",
                            tint = IslamicGold
                        )
                    }
                }

                // Center Display: Ayah Card if playing Ayah, or Medallion if playing Surah
                if (currentAyah != null) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, IslamicGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "﴿ ${currentAyah.textAr} ﴾",
                                fontSize = 20.sp,
                                lineHeight = 36.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "الآية (${currentAyah.numberInSurah}) • الجزء ${currentAyah.juz} • صفحة ${currentAyah.page}",
                                style = MaterialTheme.typography.labelMedium,
                                color = IslamicGold
                            )
                        }
                    }
                } else {
                    // Decorative Center Medallion
                    Box(
                        modifier = Modifier
                            .size(175.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        IslamicGold.copy(alpha = 0.25f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = 2.dp,
                                brush = Brush.sweepGradient(
                                    listOf(IslamicGold, MaterialTheme.colorScheme.primary, IslamicGold)
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "سورة",
                                style = MaterialTheme.typography.labelMedium,
                                color = IslamicGold
                            )
                            Text(
                                text = surah.nameAr,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "${surah.numberOfAyahs} آيات • ${surah.revelationType.titleAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Reciter Info Chip
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    onClick = onOpenReciterSelector,
                    modifier = Modifier.testTag("chip_reciter_full_player")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = IslamicGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = reciter?.nameAr ?: "اختر القارئ",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Playback Mode Options (الاستماع للآية فقط / تكرار)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = audioState.isSingleAyahOnly,
                        onClick = onToggleSingleAyahOnly,
                        label = { Text("الاستماع للآية فقط") },
                        leadingIcon = {
                            if (audioState.isSingleAyahOnly) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IslamicGold.copy(alpha = 0.2f),
                            selectedLabelColor = IslamicGold
                        )
                    )
                    Spacer(Modifier.width(10.dp))
                    FilterChip(
                        selected = audioState.isRepeatEnabled,
                        onClick = onToggleRepeat,
                        label = { Text("تكرار") },
                        leadingIcon = {
                            Icon(Icons.Filled.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IslamicGold.copy(alpha = 0.2f),
                            selectedLabelColor = IslamicGold
                        )
                    )
                }

                // Error Banner (if any)
                audioState.errorMessage?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Seekbar & Time Indicators
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Slider(
                        value = if (isUserDraggingSlider) sliderTempFraction else audioState.progressFraction,
                        onValueChange = {
                            isUserDraggingSlider = true
                            sliderTempFraction = it
                        },
                        onValueChangeFinished = {
                            onSeekAudio(sliderTempFraction)
                            isUserDraggingSlider = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = IslamicGold,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("slider_audio_seek")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = audioState.formattedCurrentPosition,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = audioState.formattedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Playback Control Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous Surah
                    IconButton(
                        onClick = onPlayPreviousSurah,
                        modifier = Modifier.size(48.dp).testTag("btn_player_prev_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "السورة السابقة",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Replay 10s
                    IconButton(
                        onClick = onSkipBackward10s,
                        modifier = Modifier.size(48.dp).testTag("btn_player_replay_10")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay10,
                            contentDescription = "تراجع 10 ثواني",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Main Big Play/Pause Button
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("btn_player_main_play_pause"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        if (audioState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(30.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    // Forward 10s
                    IconButton(
                        onClick = onSkipForward10s,
                        modifier = Modifier.size(48.dp).testTag("btn_player_forward_10")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forward10,
                            contentDescription = "تقديم 10 ثواني",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Next Surah
                    IconButton(
                        onClick = onPlayNextSurah,
                        modifier = Modifier.size(48.dp).testTag("btn_player_next_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "السورة التالية",
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
