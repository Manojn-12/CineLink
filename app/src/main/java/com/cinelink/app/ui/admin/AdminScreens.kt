package com.cinelink.app.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    navController: NavController,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val pending by viewModel.pendingTheatres.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val reconciliationResult by viewModel.reconciliationResult.collectAsState()

    var tabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Approvals", "Settings", "Ledger")

    Scaffold(
        topBar = { TopAppBar(title = { Text("Admin Console") }) }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = tabIndex) {
                tabs.forEachIndexed { index, title ->
                    Tab(selected = tabIndex == index, onClick = { tabIndex = index }, text = { Text(title) })
                }
            }

            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

            when (tabIndex) {
                0 -> ApprovalsTab(pending, onApprove = { viewModel.approveTheatre(it) })
                1 -> SettingsTab(settings)
                2 -> LedgerTab(
                    onRun = { viewModel.runReconciliationJob() },
                    result = reconciliationResult,
                    loading = loading
                )
            }
        }
    }
}

@Composable
fun ApprovalsTab(theatres: List<com.cinelink.app.data.model.Theatre>, onApprove: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        item { Text("Pending Theatres", style = MaterialTheme.typography.titleMedium) }
        if (theatres.isEmpty()) item { Text("No pending approvals.") }

        items(theatres) { t ->
            Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(
                    Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(t.name, style = MaterialTheme.typography.titleMedium)
                        Text(t.address.city, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(onClick = { onApprove(t.theatreId) }) {
                        Text("Approve")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsTab(settings: com.cinelink.app.data.model.AdminSettings) {
    Column(Modifier.padding(16.dp)) {
        Text("Global MLM Settings", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Text("Referral Pool: ${settings.referralPoolPercent}%")
        Text("Service Fee: ${settings.serviceFeePercent}%")
        Spacer(Modifier.height(16.dp))
        Text("Level Distribution:", style = MaterialTheme.typography.labelLarge)
        settings.referralDistribution.forEachIndexed { i, pct ->
            Text("Level ${i+1}: $pct%")
        }
    }
}

@Composable
fun LedgerTab(
    onRun: () -> Unit,
    result: Map<String, Any>?,
    loading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Financial Integrity Check", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Scans all wallets to ensure Balance matches Transaction History.",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onRun,
            enabled = !loading
        ) {
            Text(if (loading) "Scanning..." else "Run Reconciliation")
        }

        Spacer(Modifier.height(24.dp))

        if (result != null) {
            val scanned = result["scanned"] ?: 0
            val mismatchCount = result["mismatchCount"] ?: 0

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (mismatchCount.toString() == "0") Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Scan Complete", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Wallets Scanned: $scanned")
                    Text("Mismatches Found: $mismatchCount", color = if (mismatchCount.toString() == "0") Color.Black else Color.Red)

                    if (mismatchCount.toString() != "0") {
                        Spacer(Modifier.height(8.dp))
                        Text("See 'admin_alerts' collection for details.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}