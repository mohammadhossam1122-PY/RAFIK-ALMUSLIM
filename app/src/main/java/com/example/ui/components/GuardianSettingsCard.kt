package com.example.ui.components

import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guardian.*
import com.example.ui.theme.IslamicGold

@Composable
fun GuardianSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var isAccessibilityEnabled by remember {
        mutableStateOf(GuardianManager.isAccessibilityServiceEnabled(context))
    }
    var canDrawOverlays by remember {
        mutableStateOf(GuardianManager.canDrawOverlays(context))
    }

    var isGuardianActive by remember {
        mutableStateOf(ContentFilterEngine.isGuardianEnabled(context))
    }
    var isAutoEraseActive by remember {
        mutableStateOf(ContentFilterEngine.isAutoEraseEnabled(context))
    }
    var isClosePageActive by remember {
        mutableStateOf(ContentFilterEngine.isClosePageEnabled(context))
    }
    var isVibrationActive by remember {
        mutableStateOf(ContentFilterEngine.isVibrationEnabled(context))
    }

    var customWords by remember {
        mutableStateOf(ContentFilterEngine.getCustomWords(context))
    }
    var newWordInput by remember { mutableStateOf("") }

    var hasPin by remember {
        mutableStateOf(GuardianManager.hasMasterPin(context))
    }
    var isUnlocked by remember {
        mutableStateOf(!GuardianManager.hasMasterPin(context))
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var isSettingNewPin by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var showLogsDialog by remember { mutableStateOf(false) }
    var incidentsList by remember { mutableStateOf<List<IncidentRecord>>(emptyList()) }

    // Update permission status on resume
    LaunchedEffect(Unit) {
        isAccessibilityEnabled = GuardianManager.isAccessibilityServiceEnabled(context)
        canDrawOverlays = GuardianManager.canDrawOverlays(context)
        customWords = ContentFilterEngine.getCustomWords(context)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with Shield Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IslamicGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = IslamicGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الحارس الرقمي وفلتر الشتائم",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "رصد وتصفية الألفاظ والبحث غير اللائق تلقائياً",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (hasPin) {
                    IconButton(
                        onClick = {
                            if (isUnlocked) {
                                isUnlocked = false
                                Toast.makeText(context, "تم قفل إعدادات الحارس", Toast.LENGTH_SHORT).show()
                            } else {
                                isSettingNewPin = false
                                enteredPin = ""
                                pinError = null
                                showPinDialog = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = "قفل الإعدادات",
                            tint = if (isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Permission status banners
            if (!isAccessibilityEnabled || !canDrawOverlays) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تنبيه: يتطلب الحارس الصلاحيات التالية للعمل في الخلفية:",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )

                        if (!isAccessibilityEnabled) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "1. خدمة إمكانية الوصول (Accessibility)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(
                                        onClick = {
                                            context.startActivity(GuardianManager.createAccessibilitySettingsIntent())
                                        }
                                    ) {
                                        Text("تفعيل الآن", fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Helpful guide for Android 13+ "App was denied access / Restricted Settings"
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Info,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "ظهرت رسالة «App was denied access»؟",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "في أندرويد 13 فما فوق، يفرض النظام حماية على التطبيقات المثبتة خارج المتجر. لفك القيد: اضغط الزر بالأسفل لفتح معلومات التطبيق، ثم اضغط الثلاث نقاط (⋮) في أعلى الشاشة واختر «السماح بالإعدادات المقيدة» (Allow restricted settings).",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                context.startActivity(GuardianManager.createAppDetailsSettingsIntent(context))
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "فتح معلومات التطبيق لفك القيد (⋮)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!canDrawOverlays) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. إذن الظهور فوق التطبيقات (Overlay)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        context.startActivity(GuardianManager.createOverlaySettingsIntent(context))
                                    }
                                ) {
                                    Text("منح الإذن", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Lock Overlay if protected by PIN and not unlocked
            if (hasPin && !isUnlocked) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isSettingNewPin = false
                                enteredPin = ""
                                pinError = null
                                showPinDialog = true
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "الإعدادات محمية برمز PIN (انقر لفتح القفل)",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        Icon(Icons.Filled.ChevronLeft, contentDescription = null)
                    }
                }
            } else {
                // Guardian Configuration Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تشغيل الحارس وفلتر الشتائم",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "رصد الكلمات البذيئة والبحث المحظور في كل التطبيقات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isGuardianActive,
                        onCheckedChange = {
                            isGuardianActive = it
                            ContentFilterEngine.setGuardianEnabled(context, it)
                        }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مسح وتفريغ النص تلقائياً",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "حذف الكلمة النابية فور كتابتها في حقول الدردشة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isAutoEraseActive,
                        onCheckedChange = {
                            isAutoEraseActive = it
                            ContentFilterEngine.setAutoEraseEnabled(context, it)
                        }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "إغلاق الصفحة عند البحث غير اللائق",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "إغلاق صفحة البحث فوراً والرجوع عند محاولة البحث عن محتوى غير لائق",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isClosePageActive,
                        onCheckedChange = {
                            isClosePageActive = it
                            ContentFilterEngine.setClosePageEnabled(context, it)
                        }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "الاهتزاز والتنبيه اللمسي",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "اهتزاز تنبيهي عند رصد أي لفظ غير لائق",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = isVibrationActive,
                        onCheckedChange = {
                            isVibrationActive = it
                            ContentFilterEngine.setVibrationEnabled(context, it)
                        }
                    )
                }

                HorizontalDivider()

                // Custom Banned Words Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الكلمات المحظورة المخصصة (${customWords.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newWordInput,
                            onValueChange = { newWordInput = it },
                            placeholder = { Text("أدخل كلمة لحظرها...", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                if (newWordInput.isNotBlank()) {
                                    ContentFilterEngine.addCustomWord(context, newWordInput.trim())
                                    customWords = ContentFilterEngine.getCustomWords(context)
                                    newWordInput = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("إضافة")
                        }
                    }

                    if (customWords.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(start = 2.dp, end = 28.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            items(customWords.toList().size) { idx ->
                                val w = customWords.toList()[idx]
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        ContentFilterEngine.removeCustomWord(context, w)
                                        customWords = ContentFilterEngine.getCustomWords(context)
                                    },
                                    label = { Text(w) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "حذف",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Buttons: View Logs & PIN management
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            incidentsList = GuardianIncidentLogger.getIncidents(context)
                            showLogsDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("سجل الرصد", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            isSettingNewPin = true
                            enteredPin = ""
                            pinError = null
                            showPinDialog = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasPin) "تغيير الـ PIN" else "إنشاء PIN", fontSize = 12.sp)
                    }
                }
            }
        }
    }

    // PIN Dialog (Unlock or Set)
    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = {
                Text(
                    text = if (isSettingNewPin) "تعيين رمز PIN للحماية" else "أدخل رمز PIN لفتح الإعدادات",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { if (it.length <= 6) enteredPin = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        placeholder = { Text("أدخل 4 أو 6 أرقام") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = pinError != null
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isSettingNewPin) {
                            if (enteredPin.length >= 4) {
                                GuardianManager.setMasterPin(context, enteredPin)
                                hasPin = true
                                isUnlocked = true
                                showPinDialog = false
                                Toast.makeText(context, "تم حفظ رمز الـ PIN بنجاح", Toast.LENGTH_SHORT).show()
                            } else {
                                pinError = "الرمز يجب أن لا يقل عن 4 أرقام"
                            }
                        } else {
                            if (GuardianManager.verifyPin(context, enteredPin)) {
                                isUnlocked = true
                                showPinDialog = false
                            } else {
                                pinError = "رمز PIN غير صحيح"
                            }
                        }
                    }
                ) {
                    Text("تأكيد")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Incident Logs Dialog
    if (showLogsDialog) {
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سجل الكلمات المرصودة", fontWeight = FontWeight.Bold)
                    if (incidentsList.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                GuardianIncidentLogger.clearLogs(context)
                                incidentsList = emptyList()
                            }
                        ) {
                            Text("مسح الكل", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            },
            text = {
                if (incidentsList.isEmpty()) {
                    Text("لا توجد مخالفات مرصودة حتى الآن. بارك الله فيكم.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        incidentsList.forEach { incident ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = incident.category,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = incident.formattedTime,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "الكلمة: «${incident.matchedWord}»",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "التطبيق: ${incident.appPackage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogsDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}
