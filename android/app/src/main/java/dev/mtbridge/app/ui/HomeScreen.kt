package dev.mtbridge.app.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import dev.mtbridge.app.ui.icons.PlayArrow
import dev.mtbridge.app.ui.icons.Refresh
import dev.mtbridge.app.ui.icons.Radar
import dev.mtbridge.app.ui.icons.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.mtbridge.app.core.Account
import dev.mtbridge.app.core.MiniTavernApi
import kotlinx.coroutines.launch

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)
@Composable
fun HomeScreen(
    rootOk: Boolean,
    proxyRunning: Boolean,
    port: Int,
    account: Account?,
    accounts: List<Account>,
    models: List<MiniTavernApi.RemoteModel>,
    modelError: String?,
    onStartProxy: () -> Unit,
    onStopProxy: () -> Unit,
    onSetPort: (Int) -> Unit,
    onRefreshModels: () -> Unit,
    snackbar: SnackbarHostState,
) {
    var showPort by remember { mutableStateOf(false) }
    var portInput by remember { mutableStateOf(port.toString()) }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copyText: (String, String) -> Unit = { text, label ->
        clipboard.setText(AnnotatedString(text))
        scope.launch { snackbar.showSnackbar("已复制$label: $text") }
    }

    Scaffold(
        topBar = {
                TopAppBar(
                    title = { Text("MiniTavern Bridge") },
                    windowInsets = WindowInsets.statusBars,
                )
            },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {

            item {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("运行状态", style = MaterialTheme.typography.labelLarge)
                        StatusRow("root 权限", if (rootOk) "已获取" else "未获取", rootOk)
                        StatusRow(
                            "本地代理",
                            if (proxyRunning) "运行中  127.0.0.1:$port" else "已停止",
                            proxyRunning,
                        )
                        StatusRow("活动账户", account?.displayName ?: "未选择", account != null)
                        StatusRow("模型列表", if (models.isEmpty()) (modelError ?: "未加载") else "${models.size} 个", models.isNotEmpty())

                        Spacer(Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (proxyRunning) {
                                FilledTonalButton(onClick = onStopProxy) {
                                    Icon(Stop, null); Text(" 停止代理")
                                }
                            } else {
                                Button(
                                    onClick = onStartProxy,
                                    enabled = account != null,
                                ) {
                                    Icon(PlayArrow, null); Text(" 启动代理")
                                }
                            }
                            OutlinedButton(onClick = {
                                portInput = port.toString()
                                showPort = true
                            }) { Text("端口") }
                        }
                    }
                }
            }

            item {
                QuotaCard(account = account)
            }

            item {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("可用模型 (${models.size}) · 点击复制", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = onRefreshModels, enabled = account != null) {
                                Icon(Refresh, "刷新")
                            }
                        }
                        if (models.isEmpty()) {
                            Text(
                                modelError ?: "选择一个账户后点右上角刷新",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            // 短 id / 完整模型名分别点击复制，右侧显示配额消耗倍率
                            models.forEach { m ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        m.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .combinedClickable(
                                                onClick = { copyText(m.name, "模型名") },
                                                onLongClick = { copyText(m.name, "模型名") },
                                            ),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "${m.consumeRate}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        m.id,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier
                                            .width(84.dp)
                                            .combinedClickable(
                                                onClick = { copyText(m.id, "模型 ID") },
                                                onLongClick = { copyText(m.id, "模型 ID") },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showPort) {
        AlertDialog(
            onDismissRequest = { showPort = false },
            title = { Text("本地地址与端口") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter(Char::isDigit) },
                        label = { Text("端口") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("在其他客户端中填写（点击可复制）：",
                        style = MaterialTheme.typography.bodySmall)
                    Text(
                        "http://127.0.0.1:$port/v1",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                copyText("http://127.0.0.1:$port/v1", "地址")
                            },
                            onLongClick = {
                                copyText("http://127.0.0.1:$port/v1", "地址")
                            },
                        ),
                    )
                    Text(
                        "改动端口后需重启代理才生效。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val n = portInput.toIntOrNull()
                    if (n != null && n in 1..65535) {
                        onSetPort(n)
                        showPort = false
                    } else {
                        scope.launch { snackbar.showSnackbar("端口需在 1–65535 之间") }
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showPort = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun StatusRow(label: String, value: String, good: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (good) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
            fontFamily = FontFamily.Monospace,
        )
    }
}
