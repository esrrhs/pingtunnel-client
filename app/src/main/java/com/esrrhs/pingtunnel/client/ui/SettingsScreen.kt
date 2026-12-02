@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.esrrhs.pingtunnel.client.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import com.esrrhs.pingtunnel.client.BuildConfig
import com.esrrhs.pingtunnel.client.R
import com.esrrhs.pingtunnel.client.data.AppSettings
import com.esrrhs.pingtunnel.client.util.CustomRoutingStore
import com.esrrhs.pingtunnel.client.util.LanguagePackManager
import com.esrrhs.pingtunnel.client.util.WifiNames
import com.esrrhs.pingtunnel.client.vpn.AlwaysOnVpn

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
) {
    // 系统 BACK 回到主界面，与顶栏返回一致
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            ToggleRow(
                title = stringResource(R.string.setting_boot_title),
                subtitle = stringResource(R.string.setting_boot_subtitle),
                checked = settings.bootStart,
                onCheckedChange = { onChange(settings.copy(bootStart = it)) },
            )
            ToggleRow(
                title = stringResource(R.string.setting_reconnect_title),
                subtitle = stringResource(R.string.setting_reconnect_subtitle),
                checked = settings.autoReconnect,
                onCheckedChange = { onChange(settings.copy(autoReconnect = it)) },
            )
            ToggleRow(
                title = stringResource(R.string.setting_failover_title),
                subtitle = stringResource(R.string.setting_failover_subtitle),
                checked = settings.failover,
                onCheckedChange = { onChange(settings.copy(failover = it)) },
            )
            ToggleRow(
                title = stringResource(R.string.setting_bypass_lan_title),
                subtitle = stringResource(R.string.setting_bypass_lan_subtitle),
                checked = settings.defaultBypassLan,
                onCheckedChange = { onChange(settings.copy(defaultBypassLan = it)) },
            )
            LanguageSection(settings = settings, onChange = onChange)

            RoutingRulesSection(settings = settings, onChange = onChange)
            TrustedWifiSection(settings = settings, onChange = onChange)
            AlwaysOnCard()
            AboutVersionSection()
            PrivacyPolicyRow()
        }
    }
}

@Composable
private fun AboutVersionSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.setting_about_title),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VersionInfoRow(
                    label = stringResource(R.string.about_app_version),
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · git ${BuildConfig.GIT_COMMIT_APP}",
                )
                VersionInfoRow(
                    label = stringResource(R.string.about_core_version),
                    value = "git ${BuildConfig.GIT_COMMIT_PINGTUNNEL}",
                )
                VersionInfoRow(
                    label = stringResource(R.string.about_hev_version),
                    value = "git ${BuildConfig.GIT_COMMIT_HEV}",
                )
                VersionInfoRow(
                    label = stringResource(R.string.about_build_time),
                    value = BuildConfig.BUILD_TIME,
                )
            }
        }
    }
}

@Composable
private fun VersionInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PrivacyPolicyRow() {
    val context = LocalContext.current
    val url = stringResource(R.string.privacy_policy_url)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.privacy_policy_title),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = stringResource(R.string.privacy_policy_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(
            onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
        ) {
            Text(stringResource(R.string.privacy_policy_title))
        }
    }
}

@Composable
private fun LanguageSection(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var activePack by remember(settings.languagePackName) {
        mutableStateOf(LanguagePackManager.load(context))
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().decodeToString()
            } ?: error("Empty file")
            LanguagePackManager.importPack(context, text)
        }.onSuccess { pack ->
            activePack = pack
            onChange(settings.copy(languagePackName = pack.name))
            Toast.makeText(
                context,
                context.getString(R.string.toast_language_imported, pack.name, pack.strings.size),
                Toast.LENGTH_LONG,
            ).show()
            LanguagePackManager.recreateActivity(context)
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.toast_language_import_failed, err.message ?: ""),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val exportTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val template = LanguagePackManager.exportTemplate(context)
            context.contentResolver.openOutputStream(uri)?.use {
                it.write(template.toByteArray())
            }
        }.onSuccess {
            Toast.makeText(
                context,
                context.getString(R.string.toast_language_template_exported),
                Toast.LENGTH_SHORT,
            ).show()
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.toast_export_failed, err.message ?: ""),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = stringResource(R.string.setting_language_title), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = stringResource(R.string.setting_language_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = activePack?.let { pack ->
                stringResource(R.string.language_pack_active, pack.name, pack.strings.size)
            } ?: stringResource(R.string.language_builtin_english),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            ) {
                Text(stringResource(R.string.language_import_pack))
            }
            OutlinedButton(
                onClick = { exportTemplateLauncher.launch("pingtunnel-language-template.json") },
            ) {
                Text(stringResource(R.string.language_export_template))
            }
            if (activePack != null) {
                TextButton(
                    onClick = {
                        LanguagePackManager.reset(context)
                        activePack = null
                        onChange(settings.copy(languagePackName = ""))
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_language_reset),
                            Toast.LENGTH_SHORT,
                        ).show()
                        LanguagePackManager.recreateActivity(context)
                    },
                ) {
                    Text(stringResource(R.string.language_reset_english))
                }
            }
        }
    }
}

@Composable
private fun RoutingRulesSection(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var importedDomainCount by remember {
        mutableStateOf(CustomRoutingStore.importedDomainCount(context))
    }
    var importedCidrCounts by remember {
        mutableStateOf(CustomRoutingStore.importedCidrCounts(context))
    }

    val importDomainsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().decodeToString()
            } ?: ""
            CustomRoutingStore.saveImportedDomains(context, text)
        }.onSuccess { count ->
            importedDomainCount = count
            if (count > 0) {
                if (!settings.domainDirectEnabled) {
                    onChange(settings.copy(domainDirectEnabled = true))
                }
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_routing_domains_imported, count),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_routing_import_empty),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.toast_import_failed, err.message ?: ""),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    val importCidrsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().decodeToString()
            } ?: ""
            CustomRoutingStore.saveImportedCidrs(context, text)
        }.onSuccess { parsed ->
            importedCidrCounts = parsed
            if (parsed.totalCount > 0) {
                if (!settings.directCidrEnabled) {
                    onChange(settings.copy(directCidrEnabled = true))
                }
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.toast_routing_cidrs_imported,
                        parsed.ipv4.size,
                        parsed.ipv6.size,
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.toast_routing_import_empty),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }.onFailure { err ->
            Toast.makeText(
                context,
                context.getString(R.string.toast_import_failed, err.message ?: ""),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    ToggleRow(
        title = stringResource(R.string.setting_domain_direct_title),
        subtitle = stringResource(R.string.setting_domain_direct_subtitle),
        checked = settings.domainDirectEnabled,
        onCheckedChange = { onChange(settings.copy(domainDirectEnabled = it)) },
    )
    if (settings.domainDirectEnabled) {
        if (importedDomainCount > 0) {
            Text(
                text = stringResource(R.string.routing_imported_domains_count, importedDomainCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        FlowRow(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { importDomainsLauncher.launch(arrayOf("text/plain", "*/*")) }) {
                Text(stringResource(R.string.routing_import_file))
            }
            if (importedDomainCount > 0) {
                TextButton(
                    onClick = {
                        CustomRoutingStore.clearImportedDomains(context)
                        importedDomainCount = 0
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_routing_cleared),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.routing_clear_imported))
                }
            }
        }
        OutlinedTextField(
            value = settings.domainDirectRulesText,
            onValueChange = { onChange(settings.copy(domainDirectRulesText = it)) },
            label = { Text(stringResource(R.string.domain_rules_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            minLines = 3,
            maxLines = 8,
        )
    }

    ToggleRow(
        title = stringResource(R.string.setting_cidr_direct_title),
        subtitle = stringResource(R.string.setting_cidr_direct_subtitle),
        checked = settings.directCidrEnabled,
        onCheckedChange = { onChange(settings.copy(directCidrEnabled = it)) },
    )
    if (settings.directCidrEnabled) {
        if (importedCidrCounts.totalCount > 0) {
            Text(
                text = stringResource(
                    R.string.routing_imported_cidrs_count,
                    importedCidrCounts.ipv4.size,
                    importedCidrCounts.ipv6.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        FlowRow(
            modifier = Modifier.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { importCidrsLauncher.launch(arrayOf("text/plain", "*/*")) }) {
                Text(stringResource(R.string.routing_import_file))
            }
            if (importedCidrCounts.totalCount > 0) {
                TextButton(
                    onClick = {
                        CustomRoutingStore.clearImportedCidrs(context)
                        importedCidrCounts = CustomRoutingStore.ParsedCidrs()
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_routing_cleared),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(stringResource(R.string.routing_clear_imported))
                }
            }
        }
        OutlinedTextField(
            value = settings.directCidrRulesText,
            onValueChange = { onChange(settings.copy(directCidrRulesText = it)) },
            label = { Text(stringResource(R.string.cidr_rules_hint)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            minLines = 3,
            maxLines = 8,
        )
    }
}

@Composable
private fun TrustedWifiSection(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    val context = LocalContext.current
    var newSsid by remember { mutableStateOf("") }

    val locationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            addCurrentWifi(context, settings, onChange)
        } else {
            Toast
                .makeText(context, context.getString(R.string.toast_location_required), Toast.LENGTH_LONG)
                .show()
        }
    }

    ToggleRow(
        title = stringResource(R.string.setting_trusted_title),
        subtitle = stringResource(R.string.setting_trusted_subtitle),
        checked = settings.trustedWifiEnabled,
        onCheckedChange = { onChange(settings.copy(trustedWifiEnabled = it)) },
    )

    if (settings.trustedWifiEnabled) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newSsid,
                onValueChange = { newSsid = it },
                label = { Text(stringResource(R.string.ssid_field_label)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = {
                val name = newSsid.trim()
                if (name.isNotEmpty()) {
                    onChange(settings.copy(trustedWifiSsids = settings.trustedWifiSsids + name))
                    newSsid = ""
                }
            }) { Text(stringResource(R.string.action_add)) }
        }

        OutlinedButton(
            onClick = {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    addCurrentWifi(context, settings, onChange)
                } else {
                    locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            },
            modifier = Modifier.padding(top = 8.dp),
        ) { Text(stringResource(R.string.action_add_current_wifi)) }

        if (settings.trustedWifiSsids.isEmpty()) {
            Text(
                text = stringResource(R.string.trusted_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                settings.trustedWifiSsids.forEach { ssid ->
                    AssistChip(
                        onClick = {
                            onChange(settings.copy(trustedWifiSsids = settings.trustedWifiSsids - ssid))
                        },
                        label = { Text(stringResource(R.string.trusted_chip_remove, ssid)) },
                    )
                }
            }
        }
    }
}

private fun addCurrentWifi(
    context: Context,
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
) {
    val ssid = WifiNames.currentSsid(context)
    if (ssid == null) {
        Toast
            .makeText(context, context.getString(R.string.toast_wifi_unavailable), Toast.LENGTH_LONG)
            .show()
    } else {
        onChange(settings.copy(trustedWifiSsids = settings.trustedWifiSsids + ssid))
        Toast
            .makeText(context, context.getString(R.string.toast_wifi_added, ssid), Toast.LENGTH_SHORT)
            .show()
    }
}

/**
 * Always-on VPN 只能由用户在系统设置中开启，App 无权自行切换；
 * 这里给出步骤说明并提供直达入口（部分 ROM 无 VPN 设置页时回退到无线设置）。
 */
@Composable
private fun AlwaysOnCard() {
    val context = LocalContext.current
    // 从系统设置返回后要重读（用户可能刚开/关），用 ON_RESUME 触发刷新而不是只算一次
    var enabled by remember { mutableStateOf<Boolean?>(null) }
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        val read = {
            enabled = AlwaysOnVpn.isEnabledFor(
                AlwaysOnVpn.configuredApp(context.contentResolver),
                context.packageName,
            )
        }
        read()
        val owner = view.findViewTreeLifecycleOwner()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) read()
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.alwayson_title),
            style = MaterialTheme.typography.bodyLarge,
        )
        enabled?.let { on ->
            Text(
                text = stringResource(
                    if (on) R.string.alwayson_state_on else R.string.alwayson_state_off,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = if (on) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.alwayson_steps),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { openSystemVpnSettings(context) }) {
            Text(stringResource(R.string.action_open_vpn_settings))
        }
    }
}

private fun openSystemVpnSettings(context: Context) {
    val intent = Intent("android.net.vpn.SETTINGS")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
    } else {
        val fallback = Intent(Settings.ACTION_WIRELESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }.onFailure {
            Toast
                .makeText(context, context.getString(R.string.toast_vpn_settings_unavailable), Toast.LENGTH_LONG)
                .show()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
