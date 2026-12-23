package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriverEntity
import com.example.data.remote.UpdateUiState
import com.example.domain.SubscriptionEvaluation
import com.example.domain.SyncStatusState
import com.example.ui.components.AutoSaathiCard
import com.example.ui.components.DriverProfileEditDialog
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.SyncStatusBanner
import com.example.ui.theme.LocalSchoolAutoColors
import com.example.ui.theme.LocalStrings

@Composable
fun MoreScreen(
    driver: DriverEntity?,
    syncStatus: SyncStatusState,
    subscriptionEval: SubscriptionEvaluation,
    updateState: UpdateUiState,
    onSyncNow: () -> Unit,
    onSaveProfile: (name: String, phone: String, vehicleNo: String, upiId: String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSchools: () -> Unit = {},
    onOpenExpenses: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenConflicts: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRouteMap: () -> Unit = {},
    onReplayWalkthrough: () -> Unit = {}
) {
    val s = LocalStrings.current
    val c = LocalSchoolAutoColors.current
    var showEditProfile by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact Driver Header
            item {
                StaggeredReveal(index = 0) {
                    AutoSaathiCard(
                        onClick = { showEditProfile = true },
                        containerColor = c.accent,
                        cornerRadius = 24.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(c.onAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_driver_avatar_1797938752188),
                                    contentDescription = s.profileTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = driver?.name?.ifBlank { s.appName } ?: s.appName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = c.onAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    driver?.vehicleNo?.takeIf { it.isNotBlank() },
                                    driver?.phone?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.onAccent.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = s.edit, tint = c.onAccent)
                        }
                    }
                }
            }

            item {
                SyncStatusBanner(syncState = syncStatus, onSyncNow = onSyncNow, showOnlyOnFailure = true)
            }

            if (updateState is UpdateUiState.Available || updateState is UpdateUiState.ReadyToInstall) {
                item {
                    val label = when (updateState) {
                        is UpdateUiState.Available -> "v${updateState.info.versionName}"
                        is UpdateUiState.ReadyToInstall -> "v${updateState.info.versionName}"
                        else -> ""
                    }
                    AutoSaathiCard(
                        onClick = onCheckUpdates,
                        containerColor = c.greenBg,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GroupRowItem(
                            title = label,
                            icon = Icons.Rounded.SystemUpdate,
                            tint = c.green,
                            tintBg = Color.White.copy(alpha = 0.7f),
                            badgeCount = 1,
                            onClick = onCheckUpdates
                        )
                    }
                }
            }

            // Group 1: Account (Profile, Subscription)
            item {
                StaggeredReveal(index = 1) {
                    GroupedSection(title = s.groupAccount) {
                        GroupRowItem(
                            title = s.profileTitle,
                            icon = Icons.Rounded.Person,
                            tint = c.onAccent,
                            tintBg = c.accent,
                            onClick = { showEditProfile = true }
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.subscription,
                            subtitle = if (subscriptionEval.isReadOnly) s.statusPending else s.planDaysLeftFmt.format(subscriptionEval.daysRemaining.coerceAtLeast(0)),
                            icon = Icons.Rounded.WorkspacePremium,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            badgeCount = if (subscriptionEval.expiresSoon) 1 else 0,
                            onClick = onOpenSubscription
                        )
                    }
                }
            }

            // Group 2: Tools (Templates, Reports, Expenses, Schools, Reminders, Conflicts)
            item {
                StaggeredReveal(index = 2) {
                    GroupedSection(title = s.groupTools) {
                        GroupRowItem(
                            title = s.routeMapTitle,
                            icon = Icons.Rounded.Map,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onOpenRouteMap
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.templates,
                            icon = Icons.Rounded.EditNote,
                            tint = c.green,
                            tintBg = c.greenBg,
                            onClick = onOpenTemplates
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.reports,
                            icon = Icons.Rounded.Assessment,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onOpenReports
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.expensesAndProfit,
                            icon = Icons.Rounded.LocalGasStation,
                            tint = c.red,
                            tintBg = c.redBg,
                            onClick = onOpenExpenses
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.schools,
                            icon = Icons.Rounded.School,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            tintBg = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onOpenSchools
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.reminders,
                            icon = Icons.Rounded.NotificationsActive,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            onClick = onOpenReminders
                        )
                        if (syncStatus.conflictCount > 0) {
                            SectionDivider()
                            GroupRowItem(
                                title = s.conflicts,
                                icon = Icons.Rounded.SyncProblem,
                                tint = c.red,
                                tintBg = c.redBg,
                                badgeCount = syncStatus.conflictCount,
                                onClick = onOpenConflicts
                            )
                        }
                    }
                }
            }

            // Group 3: Preferences (Backup, Language, Theme)
            item {
                StaggeredReveal(index = 3) {
                    GroupedSection(title = s.groupPreferences) {
                        GroupRowItem(
                            title = s.backupRestore,
                            icon = Icons.Rounded.Backup,
                            tint = c.blue,
                            tintBg = c.blueBg,
                            onClick = onOpenSettings
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.language,
                            icon = Icons.Rounded.Language,
                            tint = c.green,
                            tintBg = c.greenBg,
                            onClick = onOpenSettings
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.theme,
                            icon = Icons.Rounded.Palette,
                            tint = c.amber,
                            tintBg = c.amberBg,
                            onClick = onOpenSettings
                        )
                        SectionDivider()
                        GroupRowItem(
                            title = s.replayWalkthrough,
                            icon = Icons.Rounded.Explore,
                            tint = c.onAccent,
                            tintBg = c.accent,
                            onClick = onReplayWalkthrough
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showEditProfile) {
        DriverProfileEditDialog(
            currentName = driver?.name.orEmpty(),
            currentPhone = driver?.phone.orEmpty(),
            currentVehicleNo = driver?.vehicleNo.orEmpty(),
            currentUpiId = driver?.upiId.orEmpty(),
            onDismiss = { showEditProfile = false },
            onSave = onSaveProfile
        )
    }
}

@Composable
private fun GroupedSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        AutoSaathiCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 70.dp, end = 16.dp),
        thickness = 0.8.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun GroupRowItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    tintBg: Color,
    subtitle: String? = null,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val c = LocalSchoolAutoColors.current
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tintBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badgeCount > 0) {
                Surface(shape = RoundedCornerShape(999.dp), color = c.red) {
                    Text(
                        text = "$badgeCount",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
