package com.example.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.AegisSoundEffects
import com.example.data.preferences.AegisPreferences
import com.example.data.preferences.RecoveryQrMode
import com.example.ui.components.QrCodeImage
import com.example.ui.theme.AegisCardBorder
import com.example.ui.theme.AegisChampagneGold
import com.example.ui.theme.AegisChampagneSoft
import com.example.ui.theme.AegisDangerRed
import com.example.ui.theme.AegisElectricBlue
import com.example.ui.theme.AegisGoldBorder
import com.example.ui.theme.AegisGoldBright
import com.example.ui.theme.AegisLavenderBorder
import com.example.ui.theme.AegisLavenderLight
import com.example.ui.theme.AegisOnPrimaryWhite
import com.example.ui.theme.AegisPurple
import com.example.ui.theme.AegisTextPrimary
import com.example.ui.theme.AegisTextSecondary
import com.example.ui.theme.AegisWarningAmber
import com.example.ui.theme.ClassicalBodyFont
import com.example.ui.theme.ClassicalDisplayFont
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun EditsPasswordLockGate(
    preferences: AegisPreferences,
    parentalRole: String?,
    pairedParentName: String?,
    guardianEmail: String,
    challengeCode: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var passwordInput by remember { mutableStateOf("") }
    var showPinCharacters by remember { mutableStateOf(false) }
    var recoveryCodeInput by remember { mutableStateOf("") }
    var newPinInput by remember { mutableStateOf("") }
    var showForgotQr by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val shakeOffsetX = remember { Animatable(0f) }
    val triggerErrorShake: () -> Unit = {
        scope.launch {
            shakeOffsetX.snapTo(0f)
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            offsets.forEach { target ->
                shakeOffsetX.animateTo(target, tween(durationMillis = 36))
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "EditsLockCrestMotion")
    val crestPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "EditsLockCrestPulse"
    )

    val submitUnlock: () -> Unit = {
        if (showForgotQr) {
            val cleanPin = newPinInput.trim()
            if (cleanPin.length !in 4..8 || !cleanPin.all { it.isDigit() }) {
                errorMessage = "Enter a new 4–8 digit Guardian PIN"
                triggerErrorShake()
            } else if (!preferences.resetPinWithRecoveryToken(recoveryCodeInput, cleanPin)) {
                errorMessage = "Invalid code for Challenge ID $challengeCode"
                triggerErrorShake()
            } else {
                AegisSoundEffects.playModeOn(context)
                preferences.unlockGuardianSession()
                errorMessage = null
            }
        } else {
            if (passwordInput.isEmpty() || !preferences.verifyGuardianPin(passwordInput)) {
                errorMessage = "Incorrect Guardian PIN"
                passwordInput = ""
                triggerErrorShake()
            } else {
                AegisSoundEffects.playModeOn(context)
                preferences.unlockGuardianSession()
                errorMessage = null
            }
        }
    }

    val accentPrimary = if (showForgotQr) AegisChampagneGold else AegisPurple
    val accentSecondary = if (showForgotQr) AegisWarningAmber else AegisElectricBlue
    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .padding(vertical = 8.dp)
                .offset { IntOffset(shakeOffsetX.value.roundToInt(), 0) }
                .shadow(
                    elevation = 14.dp,
                    shape = cardShape,
                    ambientColor = accentPrimary.copy(alpha = 0.22f),
                    spotColor = accentSecondary.copy(alpha = 0.20f)
                )
                .testTag("edits_lock_gate_card"),
            shape = cardShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        if (showForgotQr) AegisGoldBorder else AegisLavenderBorder,
                        if (showForgotQr) AegisChampagneGold.copy(alpha = 0.65f) else AegisCardBorder
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFCFCFF),
                                if (showForgotQr) AegisChampagneSoft else Color(0xFFF3EEFF),
                                Color(0xFFEAF4FF)
                            )
                        )
                    )
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accentSecondary.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(size.width * 0.18f, size.height * 0.15f),
                                radius = size.width * 0.56f
                            ),
                            radius = size.width * 0.56f,
                            center = Offset(size.width * 0.18f, size.height * 0.15f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(AegisGoldBright.copy(alpha = 0.15f), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.85f),
                                radius = size.width * 0.48f
                            ),
                            radius = size.width * 0.48f,
                            center = Offset(size.width * 0.85f, size.height * 0.85f)
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(AegisElectricBlue, AegisPurple, AegisChampagneGold)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size((56f + 6f * crestPulse).dp)
                                .clip(CircleShape)
                                .background(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentPrimary.copy(alpha = 0.22f + 0.10f * crestPulse),
                                            accentSecondary.copy(alpha = 0.08f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    ambientColor = accentPrimary.copy(alpha = 0.30f),
                                    spotColor = accentSecondary.copy(alpha = 0.28f)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = if (showForgotQr) {
                                            listOf(AegisChampagneGold, AegisGoldBright, AegisWarningAmber)
                                        } else {
                                            listOf(AegisElectricBlue, AegisPurple, AegisLavenderLight)
                                        }
                                    )
                                )
                                .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showForgotQr) Icons.Default.Shield else Icons.Default.Lock,
                                contentDescription = "Edits Locked",
                                tint = AegisOnPrimaryWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (parentalRole == "child") {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AegisChampagneSoft,
                            border = BorderStroke(1.dp, AegisGoldBorder),
                            modifier = Modifier.testTag("edits_child_parent_notice")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupervisorAccount,
                                    contentDescription = "Parent Linked",
                                    tint = AegisChampagneGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Parent-linked • ${pairedParentName?.takeIf { it.isNotBlank() } ?: "Guardian"}",
                                    color = AegisTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = ClassicalBodyFont
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentPrimary.copy(alpha = 0.11f),
                            border = BorderStroke(1.dp, accentPrimary.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = if (showForgotQr) "RECOVERY VERIFICATION" else "GUARDIAN VAULT",
                                color = accentPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                fontFamily = ClassicalBodyFont,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        text = if (showForgotQr) "Parent QR Reset" else "Edits Protected",
                        color = AegisTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ClassicalDisplayFont,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (showForgotQr) {
                            "Enter recovery code from Parent phone to set a new PIN"
                        } else {
                            "Enter your Guardian PIN to customize protection settings"
                        },
                        color = AegisTextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = ClassicalBodyFont,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (showForgotQr) {
                        val qrPayload = remember(challengeCode, guardianEmail) {
                            preferences.buildRecoveryQrUri(RecoveryQrMode.PIN_RESET)
                        }
                        Text(
                            text = "Scan on parent's phone (${guardianEmail.ifBlank { "Guardian Google account" }}) to generate reset code.",
                            color = AegisTextSecondary,
                            fontSize = 11.5.sp,
                            fontFamily = ClassicalBodyFont,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        QrCodeImage(
                            payload = qrPayload,
                            padding = 10.dp,
                            modifier = Modifier
                                .size(156.dp)
                                .border(1.4.dp, AegisGoldBorder, RoundedCornerShape(18.dp)),
                            testTag = "edits_forgot_qr_matrix"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.80f),
                            border = BorderStroke(1.dp, AegisGoldBorder)
                        ) {
                            Text(
                                text = "Challenge ID: $challengeCode",
                                color = AegisTextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = recoveryCodeInput,
                            onValueChange = {
                                recoveryCodeInput = it.uppercase()
                                errorMessage = null
                            },
                            label = { Text("8-Char One-Time Code", fontFamily = ClassicalBodyFont) },
                            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = AegisChampagneGold) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AegisChampagneGold,
                                unfocusedBorderColor = AegisGoldBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White.copy(alpha = 0.88f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edits_recovery_code_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newPinInput,
                            onValueChange = {
                                if (it.length <= 8 && it.all { ch -> ch.isDigit() }) {
                                    newPinInput = it
                                    errorMessage = null
                                }
                            },
                            label = { Text("New Guardian PIN (4–8 digits)", fontFamily = ClassicalBodyFont) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = AegisPurple) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitUnlock() }),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AegisPurple,
                                unfocusedBorderColor = AegisLavenderBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White.copy(alpha = 0.88f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edits_new_pin_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = {
                                if (it.length <= 8 && it.all { ch -> ch.isDigit() }) {
                                    passwordInput = it
                                    errorMessage = null
                                }
                            },
                            label = { Text("Guardian PIN", fontFamily = ClassicalBodyFont) },
                            leadingIcon = {
                                Icon(Icons.Default.Key, contentDescription = null, tint = AegisPurple)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPinCharacters = !showPinCharacters },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showPinCharacters) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPinCharacters) "Hide PIN" else "Show PIN",
                                        tint = AegisTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (showPinCharacters) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitUnlock() }),
                            singleLine = true,
                            isError = errorMessage != null,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AegisPurple,
                                unfocusedBorderColor = AegisLavenderBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White.copy(alpha = 0.90f),
                                focusedTextColor = AegisTextPrimary,
                                unfocusedTextColor = AegisTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { event ->
                                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                                        if (event.type == KeyEventType.KeyDown) submitUnlock()
                                        true
                                    } else false
                                }
                                .testTag("edits_unlock_pin_input")
                        )
                    }

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = AegisDangerRed.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, AegisDangerRed.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AegisDangerRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage!!,
                                    color = AegisDangerRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = ClassicalBodyFont
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = submitUnlock,
                        contentPadding = PaddingValues(0.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = AegisOnPrimaryWhite
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp, pressedElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edits_unlock_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = if (showForgotQr) {
                                            listOf(AegisChampagneGold, AegisWarningAmber)
                                        } else {
                                            listOf(AegisElectricBlue, AegisPurple)
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Default.LockOpen, contentDescription = null, tint = AegisOnPrimaryWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (showForgotQr) "RESET & UNLOCK" else "UNLOCK EDITS",
                                    color = AegisOnPrimaryWhite,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontFamily = ClassicalBodyFont
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = {
                            showForgotQr = !showForgotQr
                            errorMessage = null
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edits_forgot_pin_button")
                    ) {
                        Text(
                            text = if (showForgotQr) "Back to PIN Entry" else "Forgot Password?",
                            color = accentPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ClassicalBodyFont
                        )
                    }
                }
            }
        }
    }
}
