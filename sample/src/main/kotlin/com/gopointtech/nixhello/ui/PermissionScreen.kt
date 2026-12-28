package com.gopointtech.nixhello.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gopointtech.nixdistraction.api.PermissionStatus
import com.gopointtech.nixhello.BuildConfig

@Composable
fun PermissionScreen(
    bluetoothStatus: PermissionStatus,
    locationStatus: PermissionStatus,
    notificationStatus: PermissionStatus,
    canContinue: Boolean,
    onRequestBluetooth: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = nixColors()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backgroundTop, colors.backgroundBottom),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(40.dp))
        Icon(
            imageVector = Icons.Filled.Shield,
            contentDescription = null,
            tint = NixPalette.NixCyan,
            modifier = Modifier
                .size(64.dp)
                .padding(bottom = 8.dp),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Setup Permissions",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = colors.primaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Text(
            text = "Grant each permission to enable workplace monitoring",
            fontSize = 16.sp,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 0.dp),
        )
        Spacer(modifier = Modifier.height(36.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StepCard(
                step = 1,
                icon = Icons.Filled.Bluetooth,
                title = "Bluetooth",
                description = "Detects your workplace beacon",
                status = bluetoothStatus,
                locationStyle = false,
                onAllow = onRequestBluetooth,
                onOpenSettings = onOpenSettings,
            )
            StepCard(
                step = 2,
                icon = Icons.Filled.LocationOn,
                title = "Location",
                description = "Monitors workplace regions in the background",
                status = locationStatus,
                locationStyle = true,
                onAllow = onRequestLocation,
                onOpenSettings = onOpenSettings,
            )
            StepCard(
                step = 3,
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                description = "Shows the ongoing workplace monitoring notification",
                status = notificationStatus,
                locationStyle = false,
                onAllow = onRequestNotifications,
                onOpenSettings = onOpenSettings,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        ContinueButton(
            enabled = canContinue,
            onClick = onContinue,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        if (BuildConfig.DEBUG) {
            TextButton(onClick = onContinue) {
                Text(
                    text = "Continue anyway (for lab installs)",
                    color = NixPalette.NixCyan,
                    fontSize = 14.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun ContinueButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = nixColors()
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NixPalette.NixCyan,
            contentColor = Color.White,
            disabledContainerColor = colors.gray.copy(alpha = 0.35f),
            disabledContentColor = Color.White.copy(alpha = 0.85f),
        ),
    ) {
        if (enabled) {
            Text(
                text = "Continue",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(
                text = "Complete Setup Above",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private enum class StepVisual {
    GRANTED,
    WHEN_IN_USE,
    DENIED,
    RESTRICTED,
    NOT_DETERMINED,
}

private fun mapStepVisual(status: PermissionStatus, locationStyle: Boolean): StepVisual =
    when (status) {
        PermissionStatus.AUTHORIZED_ALWAYS,
        PermissionStatus.AUTHORIZED,
        -> StepVisual.GRANTED
        PermissionStatus.AUTHORIZED_WHEN_IN_USE,
        PermissionStatus.WHEN_IN_USE,
        -> if (locationStyle) StepVisual.WHEN_IN_USE else StepVisual.GRANTED
        PermissionStatus.DENIED -> StepVisual.DENIED
        PermissionStatus.RESTRICTED -> StepVisual.RESTRICTED
        PermissionStatus.NOT_DETERMINED -> StepVisual.NOT_DETERMINED
    }

@Composable
private fun StepCard(
    step: Int,
    icon: ImageVector,
    title: String,
    description: String,
    status: PermissionStatus,
    locationStyle: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = nixColors()
    val visual = mapStepVisual(status, locationStyle)
    val circleColor = when (visual) {
        StepVisual.GRANTED -> colors.green
        StepVisual.WHEN_IN_USE -> colors.orange
        StepVisual.DENIED, StepVisual.RESTRICTED -> colors.red
        StepVisual.NOT_DETERMINED -> NixPalette.NixCyan
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = colors.cardShadow)
            .background(colors.card, RoundedCornerShape(16.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(circleColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = step.toString(),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NixPalette.NixCyan,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            if (visual == StepVisual.GRANTED) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Granted",
                    tint = colors.green,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = description,
            fontSize = 15.sp,
            color = colors.secondaryText,
        )

        when (visual) {
            StepVisual.GRANTED -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(colors.green.copy(alpha = 0.10f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✓  Permission Granted",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.green,
                    )
                }
            }
            StepVisual.WHEN_IN_USE -> {
                Text(
                    text = "\"Allow all the time\" lets monitoring restart automatically after a phone reboot — you can do this later",
                    fontSize = 14.sp,
                    color = colors.orange,
                )
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.orange,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "⚙ Open Settings",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            StepVisual.DENIED, StepVisual.RESTRICTED -> {
                Text(
                    text = if (visual == StepVisual.RESTRICTED) {
                        "Permission restricted by system"
                    } else {
                        "Permission denied - enable in Settings"
                    },
                    fontSize = 14.sp,
                    color = colors.red,
                )
                Button(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.red,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "⚙ Open Settings",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            StepVisual.NOT_DETERMINED -> {
                Button(
                    onClick = onAllow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NixPalette.NixCyan,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "Allow $title",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
