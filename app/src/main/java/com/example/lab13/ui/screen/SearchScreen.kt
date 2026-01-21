package com.example.lab13.ui.screen

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.lab13.data.model.SearchItem
import com.example.lab13.ui.viewmodel.SearchViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.searchState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(true) {
        viewModel.searchEvents.collectLatest { event ->
            when (event) {
                is SearchViewModel.SearchEvent.NetworkRestored -> {
                    Toast.makeText(context, "Network Restored", Toast.LENGTH_SHORT).show()
                }
                is SearchViewModel.SearchEvent.NetworkLost -> {
                    snackbarHostState.showSnackbar("Network Lost")
                }
                is SearchViewModel.SearchEvent.Error -> {
                    snackbarHostState.showSnackbar("Error: ${event.message}")
                }
                is SearchViewModel.SearchEvent.SearchComplete -> {
                    Toast.makeText(context, "Found ${event.count} new items", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Advanced Search") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearSearch() }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                // History Section
                if (state.searchHistory.isNotEmpty()) {
                    item {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.searchHistory) { historyItem ->
                                SuggestionChip(
                                    onClick = { viewModel.updateSearchQuery(historyItem) },
                                    label = { Text(historyItem) }
                                )
                            }
                        }
                    }
                }

                // Local Results
                if (state.localResults.isNotEmpty()) {
                    item {
                        SectionHeader("Local Results (${state.localResults.size})")
                    }
                    items(state.localResults) { item ->
                        SearchItemRow(item, isLocal = true)
                    }
                }

                // Remote Results
                if (state.remoteResults.isNotEmpty()) {
                    item {
                        SectionHeader("Remote Results (${state.remoteResults.size})")
                    }
                    items(state.remoteResults) { item ->
                        SearchItemRow(item, isLocal = false)
                    }
                    item {
                        Button(
                            onClick = { viewModel.loadMoreResults() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Load More")
                        }
                    }
                }

                // Combined Data
                state.combinedData?.let { combined ->
                    item {
                        SectionHeader("Combined Data Monitor")
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("Local: ${combined.local.joinToString()}")
                                Text("Remote: ${combined.remote.joinToString()}")
                                Text("Cache: ${combined.cached.joinToString()}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
fun SearchItemRow(item: SearchItem, isLocal: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isLocal) {
                    Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text("Local", modifier = Modifier.padding(4.dp))
                    }
                } else {
                    Badge(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text("Web", modifier = Modifier.padding(4.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
