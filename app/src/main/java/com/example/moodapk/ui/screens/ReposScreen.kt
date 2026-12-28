package com.example.moodapk.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.moodapk.model.GitHubRepoItem
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.ForgeBg
import com.example.ui.theme.ForgeBorder
import com.example.ui.theme.ForgeCyan
import com.example.ui.theme.ForgeEmerald
import com.example.ui.theme.ForgeMonoFamily
import com.example.ui.theme.ForgeSurface
import com.example.ui.theme.ForgeTextSecondary

@Composable
fun ReposScreen(
    githubConnected: Boolean,
    repos: List<GitHubRepoItem>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onRebuildRepo: (GitHubRepoItem) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenAccount: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!githubConnected) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ForgeSurface,
                    border = BorderStroke(1.dp, ForgeAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("اربط حساب GitHub لعرض مستودعاتك", style = MaterialTheme.typography.titleMedium, color = ForgeAmber)
                        Button(
                            onClick = onOpenAccount,
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber, contentColor = ForgeBg),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("فتح إعدادات الحساب", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@LazyColumn
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مستودعات GitHub (${repos.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    border = BorderStroke(1.dp, ForgeCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("refresh_repos_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ForgeCyan)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = ForgeCyan, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث", color = ForgeCyan)
                }
            }
        }

        if (repos.isEmpty() && !isLoading) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ForgeSurface,
                    border = BorderStroke(1.dp, ForgeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "اضغط «تحديث» لجلب مستودعات حسابك، أو أنشئ مستودعاً جديداً من تبويب «بناء».",
                        style = MaterialTheme.typography.bodySmall,
                        color = ForgeTextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(repos, key = { it.fullName }) { repo ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ForgeSurface,
                border = BorderStroke(1.dp, ForgeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (repo.isPrivate) Icons.Outlined.Lock else Icons.Outlined.Public,
                            contentDescription = if (repo.isPrivate) "خاص" else "عام",
                            tint = if (repo.isPrivate) ForgeAmber else ForgeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(repo.fullName, fontFamily = ForgeMonoFamily, fontSize = 13.sp, color = Color.White, modifier = Modifier.weight(1f))
                        }
                        Text(repo.updatedAt, style = MaterialTheme.typography.labelSmall, color = ForgeTextSecondary)
                    }
                    if (repo.description.isNotBlank()) {
                        Text(repo.description, style = MaterialTheme.typography.bodySmall, color = ForgeTextSecondary, maxLines = 2)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRebuildRepo(repo) },
                            colors = ButtonDefaults.buttonColors(containerColor = ForgeEmerald, contentColor = ForgeBg),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("بناء APK", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl(repo.htmlUrl) },
                            border = BorderStroke(1.dp, ForgeBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.9f)
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
