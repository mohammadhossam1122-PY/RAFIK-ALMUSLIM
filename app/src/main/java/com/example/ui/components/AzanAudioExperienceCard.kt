package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.AzanAudioPlayer
import com.example.service.AzanSound
import com.example.ui.theme.IslamicGold

@Composable
fun AzanAudioExperienceCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var selectedSound by remember {
        mutableStateOf(AzanAudioPlayer.getSelectedAzanSound(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            AzanAudioPlayer.stopAzan()
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, IslamicGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .testTag("azan_audio_experience_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(IslamicGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = IslamicGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "صوت الأذان للتنبيه للصلاة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "المؤذن المعتمد: ${selectedSound.titleAr}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = IslamicGold
                        )
                    }
                }

                Button(
                    onClick = { showDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("اختيار المؤذن", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDialog) {
        MuezzinSelectorDialog(
            currentSelected = selectedSound,
            onDismiss = {
                AzanAudioPlayer.stopAzan()
                showDialog = false
            },
            onSoundSelected = { sound ->
                AzanAudioPlayer.setSelectedAzanSound(context, sound)
                selectedSound = sound
                Toast.makeText(
                    context,
                    "تم اعتماد ${sound.titleAr} لصوت تنبيه الصلاة",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

/**
 * Popup dialog to listen to Adhan and select the preferred Muezzin.
 */
@Composable
fun MuezzinSelectorDialog(
    currentSelected: AzanSound,
    onDismiss: () -> Unit,
    onSoundSelected: (AzanSound) -> Unit
) {
    val context = LocalContext.current
    val isPlaying by AzanAudioPlayer.isPlaying.collectAsStateWithLifecycle()
    val activeSound by AzanAudioPlayer.activeSound.collectAsStateWithLifecycle()

    var selectedForAlert by remember { mutableStateOf(currentSelected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = null,
                    tint = IslamicGold,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "اختيار المؤذن والاستماع للأذان",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(AzanSound.entries) { sound ->
                    val isThisSoundPlaying = isPlaying && activeSound == sound
                    val isSelected = selectedForAlert == sound

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                IslamicGold.copy(alpha = 0.15f)
                            } else if (isThisSoundPlaying) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ),
                        border = if (isSelected) {
                            BorderStroke(1.4.dp, IslamicGold)
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedForAlert = sound
                                onSoundSelected(sound)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            selectedForAlert = sound
                                            onSoundSelected(sound)
                                        }
                                    )
                                    Column {
                                        Text(
                                            text = sound.titleAr,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        )
                                        Text(
                                            text = sound.muezzinAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Preview / Listen button
                                FilledTonalButton(
                                    onClick = {
                                        if (isThisSoundPlaying) {
                                            AzanAudioPlayer.stopAzan()
                                        } else {
                                            AzanAudioPlayer.playAzan(context, sound)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (isThisSoundPlaying) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (isThisSoundPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isThisSoundPlaying) "إيقاف" else "استماع", fontSize = 12.sp)
                                }
                            }

                            if (isSelected) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = IslamicGold.copy(alpha = 0.2f),
                                    modifier = Modifier.padding(start = 40.dp)
                                ) {
                                    Text(
                                        text = "المؤذن المعتمد للتنبيه للصلاة ✓",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IslamicGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("تم")
            }
        }
    )
}
