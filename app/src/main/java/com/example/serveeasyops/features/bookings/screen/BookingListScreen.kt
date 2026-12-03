package com.example.serveeasyops.features.bookings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.serveeasyops.core.component.AppBar
import com.example.serveeasyops.core.ui.statusLabel
import com.example.serveeasyops.core.ui.syncedText
import com.example.serveeasyops.domain.model.BookingStatus
import com.example.serveeasyops.domain.model.DateRange
import com.example.serveeasyops.features.bookings.components.BookingItem
import com.example.serveeasyops.features.bookings.components.ConflictBanner
import com.example.serveeasyops.features.bookings.viewmodel.BookingListViewModel

@Composable
fun BookingListScreen(vm: BookingListViewModel = hiltViewModel(), onOpen: (String) -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.events.collect { snackbar.showSnackbar(it) }
    }

    Scaffold(
        topBar = { AppBar(title = "Bookings") },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::onQueryChange,
                label = { Text("Search customer") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.status == null,
                        onClick = { vm.onStatusChange(null) },
                        label = { Text("All") }
                    )
                }
                items(BookingStatus.entries) { status ->
                    FilterChip(
                        selected = state.status == status,
                        onClick = { vm.onStatusChange(status) },
                        label = { Text(statusLabel(status.name)) }
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DateRange.entries) { range ->
                    FilterChip(
                        selected = state.range == range,
                        onClick = { vm.onRangeChange(range) },
                        label = { Text(range.label) }
                    )
                }
            }
            Text(
                syncedText(state.lastSynced),
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall
            )
            PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = vm::refresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.bookings.isEmpty() && !state.refreshing) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No bookings found")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.conflicts, key = { "conflict-${it.id}" }) { change ->
                            ConflictBanner(change, onDismiss = { vm.dismissConflict(change.id) })
                        }
                        items(state.bookings, key = { it.id }) { booking ->
                            BookingItem(booking, onClick = { onOpen(booking.id) })
                        }
                        if (state.canLoadMore) {
                            item {
                                TextButton(onClick = vm::loadMore, modifier = Modifier.fillMaxWidth()) {
                                    Text("Load more")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
