package com.cinelink.app.ui.wallet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinelink.app.data.model.enums.TransactionType
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    viewModel: WalletViewModel = hiltViewModel()
) {
    val wallet by viewModel.wallet.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val loading by viewModel.loading.collectAsState()

    Scaffold(
        topBar = { TopAppBar(title = { Text("My Wallet") }) }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Column(Modifier.fillMaxSize()) {
                // Balance Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Available Balance", style = MaterialTheme.typography.labelMedium)
                        Text(
                            "₹${String.format("%.2f", wallet?.balance ?: 0.0)}",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Total Earned: ₹${String.format("%.2f", wallet?.totalEarned ?: 0.0)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Text(
                    "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(transactions) { txn ->
                        ListItem(
                            headlineContent = { Text(txn.description.ifBlank { txn.source }) },
                            supportingContent = {
                                val date = txn.timestamp?.toDate()
                                val str = if (date != null) SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date) else ""
                                Text(str)
                            },
                            trailingContent = {
                                val isCredit = txn.type == TransactionType.CREDIT
                                val color = if (isCredit) Color(0xFF4CAF50) else Color(0xFFF44336)
                                val prefix = if (isCredit) "+" else "-"
                                Text(
                                    "$prefix₹${String.format("%.2f", txn.amount)}",
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Divider()
                    }
                }
            }
        }
    }
}