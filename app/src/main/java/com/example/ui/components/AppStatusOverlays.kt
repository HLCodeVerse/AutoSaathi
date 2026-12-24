package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.PlanConfigEntity
import com.example.domain.IntentHelpers
import com.example.ui.theme.LocalSchoolAutoColors

@Composable
fun LiveAnnouncementBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val c = LocalSchoolAutoColors.current
    if (text.isBlank()) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = c.blueBg,
        border = BorderStroke(1.dp, c.blue.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_announcement_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(c.blue.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Announcement",
                    tint = c.blue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text.trim(),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = c.blue,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MaintenanceModeScreen(
    planConfig: PlanConfigEntity,
    onRetry: () -> Unit,
    onLogout: (() -> Unit)? = null
) {
    val c = LocalSchoolAutoColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(c.amberBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Build,
                    contentDescription = "Maintenance mode",
                    tint = c.amber,
                    modifier = Modifier.size(40.dp)
                )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = c.amberBg) {
                Text(
                    text = "SCHEDULED MAINTENANCE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.amber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "We'll Be Back Shortly",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
            Text(
                text = planConfig.maintenanceMessage.ifBlank {
                    "AutoSaathi is undergoing brief maintenance to improve your experience. Your data is completely safe."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            BigPrimaryButton(
                text = "Check Again",
                icon = Icons.Rounded.Refresh,
                onClick = onRetry,
                modifier = Modifier.testTag("maintenance_retry_button")
            )
            SupportContactRow(planConfig = planConfig)
            if (onLogout != null) {
                TextButton(
                    onClick = onLogout,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
fun ForceUpdateScreen(
    planConfig: PlanConfigEntity,
    currentVersionCode: Int,
    onCheckUpdate: () -> Unit,
    onRetryStatus: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = "Update required",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }
            Surface(shape = RoundedCornerShape(999.dp), color = c.redBg) {
                Text(
                    text = "UPDATE REQUIRED",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = c.red,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
            Text(
                text = "New Version Available",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Please update AutoSaathi to continue. Your current app build (v$currentVersionCode) is below the required build (v${planConfig.minAppVersionCode}).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            BigPrimaryButton(
                text = "Check for Update",
                icon = Icons.Rounded.SystemUpdate,
                onClick = onCheckUpdate,
                modifier = Modifier.testTag("force_update_check_button")
            )
            OutlinedButton(
                onClick = onRetryStatus,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Refresh Status")
            }
            SupportContactRow(planConfig = planConfig)
        }
    }
}

@Composable
private fun SupportContactRow(planConfig: PlanConfigEntity) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hasAny = planConfig.ownerPhone.isNotBlank() ||
        planConfig.supportWhatsapp.isNotBlank() ||
        planConfig.ownerEmail.isNotBlank()
    if (!hasAny) return

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = buildString {
                append("Need help? Contact ${planConfig.ownerName.ifBlank { "Support" }}")
                if (planConfig.supportHours.isNotBlank()) append(" • ${planConfig.supportHours}")
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (planConfig.ownerPhone.isNotBlank()) {
                OutlinedButton(
                    onClick = { IntentHelpers.openDialer(context, planConfig.ownerPhone) },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call", maxLines = 1)
                }
            }
            if (planConfig.supportWhatsapp.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        IntentHelpers.openWhatsAppDraft(
                            context,
                            planConfig.supportWhatsapp,
                            "Hello ${planConfig.ownerName.ifBlank { "AutoSaathi" }}, I need help with the app."
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", maxLines = 1)
                }
            }
            if (planConfig.ownerEmail.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${planConfig.ownerEmail}"))
                            )
                        }.onFailure {
                            clipboard.setText(AnnotatedString(planConfig.ownerEmail))
                            Toast.makeText(context, "Email copied: ${planConfig.ownerEmail}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Email", maxLines = 1)
                }
            }
        }
    }
}
