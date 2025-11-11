package com.runanywhere.startup_hackathon20.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.runanywhere.startup_hackathon20.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * AURA History Screen - PRD Section 16.5
 * Comprehensive conversation history view with search, filtering, and session management
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    sessions: List<ConversationSessionWithDetails> = emptyList(),
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    selectedFilter: FilterMode = FilterMode.ALL,
    onFilterChange: (FilterMode) -> Unit = {},
    onSessionClick: (String) -> Unit = {},
    onSessionDelete: (String) -> Unit = {},
    onSessionPin: (String) -> Unit = {},
    onSessionRename: (String, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {},
    onBulkDelete: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isSearchActive by remember { mutableStateOf(false) }
    var selectedSessions by remember { mutableStateOf(setOf<String>()) }
    var showBulkActions by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background) // Jet Black
    ) {
        // AURA Top App Bar
        HistoryTopAppBar(
            searchQuery = searchQuery,
            isSearchActive = isSearchActive,
            onSearchActiveChange = { isSearchActive = it },
            onSearchQueryChange = onSearchQueryChange,
            onBackClick = onBackClick,
            showBulkActions = showBulkActions,
            selectedCount = selectedSessions.size,
            onBulkDelete = {
                onBulkDelete(selectedSessions.toList())
                selectedSessions = emptySet()
                showBulkActions = false
            },
            onClearSelection = {
                selectedSessions = emptySet()
                showBulkActions = false
            }
        )

        // Filter Chips - PRD Section 16.5
        FilterChips(
            selectedFilter = selectedFilter,
            onFilterChange = onFilterChange,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Content
        if (sessions.isEmpty()) {
            EmptyHistoryState(
                onStartNewChat = { /* TODO: Navigate to home */ },
                modifier = Modifier.weight(1f)
            )
        } else {
            HistoryContent(
                sessions = sessions,
                selectedSessions = selectedSessions,
                onSessionSelect = { sessionId, isSelected ->
                    if (isSelected) {
                        selectedSessions = selectedSessions + sessionId
                    } else {
                        selectedSessions = selectedSessions - sessionId
                    }
                    showBulkActions = selectedSessions.isNotEmpty()
                },
                onSessionClick = { sessionId ->
                    if (selectedSessions.isNotEmpty()) {
                        // In selection mode, toggle selection
                        val isSelected = sessionId in selectedSessions
                        if (isSelected) {
                            selectedSessions = selectedSessions - sessionId
                        } else {
                            selectedSessions = selectedSessions + sessionId
                        }
                        showBulkActions = selectedSessions.isNotEmpty()
                    } else {
                        // Normal click - open session
                        onSessionClick(sessionId)
                    }
                },
                onSessionDelete = onSessionDelete,
                onSessionPin = onSessionPin,
                onSessionRename = onSessionRename,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * History Top App Bar with search functionality
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryTopAppBar(
    searchQuery: String,
    isSearchActive: Boolean,
    onSearchActiveChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    showBulkActions: Boolean,
    selectedCount: Int,
    onBulkDelete: () -> Unit,
    onClearSelection: () -> Unit
) {
    TopAppBar(
        title = {
            if (isSearchActive) {
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search conversations...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    singleLine = true
                )
            } else {
                Text(
                    text = if (showBulkActions) "$selectedCount selected" else "Chat History",
                    style = MaterialTheme.typography.titleLarge, // Orbitron Bold
                    color = MaterialTheme.colorScheme.onBackground // Off White
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = if (showBulkActions) onClearSelection else onBackClick) {
                Icon(
                    imageVector = if (showBulkActions) Icons.Default.Clear else Icons.Default.ArrowBack,
                    contentDescription = if (showBulkActions) "Clear Selection" else "Back",
                    tint = MaterialTheme.colorScheme.primary // Golden
                )
            }
        },
        actions = {
            if (showBulkActions) {
                // Bulk actions
                IconButton(onClick = onBulkDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Selected",
                        tint = MaterialTheme.colorScheme.error // Dark Gold
                    )
                }
            } else {
                // Search toggle
                IconButton(onClick = { onSearchActiveChange(!isSearchActive) }) {
                    Icon(
                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (isSearchActive) "Close Search" else "Search",
                        tint = MaterialTheme.colorScheme.primary // Golden
                    )
                }

                // More options
                IconButton(onClick = { /* TODO: More options */ }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More Options",
                        tint = MaterialTheme.colorScheme.primary // Golden
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background // Jet Black
        )
    )
}

/**
 * Filter Chips - PRD Section 16.5
 */
@Composable
private fun FilterChips(
    selectedFilter: FilterMode,
    onFilterChange: (FilterMode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(FilterMode.values()) { filter ->
            FilterChip(
                selected = selectedFilter == filter,
                onClick = { onFilterChange(filter) },
                label = {
                    Text(
                        text = when (filter) {
                            FilterMode.ALL -> "All"
                            FilterMode.TODAY -> "Today"
                            FilterMode.WEEK -> "Week"
                            FilterMode.MONTH -> "Month"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary, // Golden
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary, // Text on Gold
                    containerColor = MaterialTheme.colorScheme.surface, // Charcoal
                    labelColor = MaterialTheme.colorScheme.onSurface // Off White
                )
            )
        }
    }
}

/**
 * History Content - List of conversation sessions
 */
@Composable
private fun HistoryContent(
    sessions: List<ConversationSessionWithDetails>,
    selectedSessions: Set<String>,
    onSessionSelect: (String, Boolean) -> Unit,
    onSessionClick: (String) -> Unit,
    onSessionDelete: (String) -> Unit,
    onSessionPin: (String) -> Unit,
    onSessionRename: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Group sessions by date - PRD Section 16.5
    val groupedSessions = sessions.groupBy { session ->
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = session.session.updatedAt

        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        when {
            calendar.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) &&
                    calendar.get(Calendar.YEAR) == today.get(Calendar.YEAR) -> "Today"

            calendar.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) &&
                    calendar.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) -> "Yesterday"

            else -> SimpleDateFormat(
                "MMMM d, yyyy",
                Locale.getDefault()
            ).format(Date(session.session.updatedAt))
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        groupedSessions.forEach { (dateGroup, groupSessions) ->
            // Date divider - PRD Section 16.5
            item(key = "divider_$dateGroup") {
                DateDivider(
                    text = dateGroup,
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )
            }

            // Session cards for this date
            items(
                items = groupSessions,
                key = { it.session.sessionId }
            ) { sessionDetails ->
                SessionCard(
                    session = sessionDetails,
                    isSelected = sessionDetails.session.sessionId in selectedSessions,
                    onSelect = { isSelected ->
                        onSessionSelect(sessionDetails.session.sessionId, isSelected)
                    },
                    onClick = { onSessionClick(sessionDetails.session.sessionId) },
                    onDelete = { onSessionDelete(sessionDetails.session.sessionId) },
                    onPin = { onSessionPin(sessionDetails.session.sessionId) },
                    onRename = { newTitle ->
                        onSessionRename(sessionDetails.session.sessionId, newTitle)
                    }
                )
            }
        }

        // Bottom padding
        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Date Divider - PRD Section 16.5
 */
@Composable
private fun DateDivider(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Divider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary, // Golden
            modifier = Modifier.padding(horizontal = 16.dp),
            fontWeight = FontWeight.Bold
        )
        Divider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline
        )
    }
}

/**
 * Session Card - PRD Section 16.5
 */
@Composable
private fun SessionCard(
    session: ConversationSessionWithDetails,
    isSelected: Boolean,
    onSelect: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onPin: () -> Unit,
    onRename: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .toggleable(
                value = isSelected,
                onValueChange = onSelect
            )
            .clickable { onClick() }
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface // Charcoal
        ),
        border = if (session.session.isPinned)
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Session icon and title
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Session type icon
                    Text(
                        text = getSessionIcon(session.session.title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        // Session title with pin indicator
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (session.session.isPinned) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Pinned",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(end = 4.dp)
                                )
                            }
                            Text(
                                text = session.session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // First message preview
                        if (session.firstMessagePreview?.isNotEmpty() == true) {
                            Text(
                                text = "\"${session.firstMessagePreview}\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                // Timestamp and menu
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatRelativeTime(session.session.updatedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        SessionMenu(
                            expanded = showMenu,
                            onDismiss = { showMenu = false },
                            isPinned = session.session.isPinned,
                            onPin = {
                                onPin()
                                showMenu = false
                            },
                            onRename = {
                                showRenameDialog = true
                                showMenu = false
                            },
                            onDelete = {
                                onDelete()
                                showMenu = false
                            }
                        )
                    }
                }
            }

            // Metadata row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "📅 ${
                        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(
                            Date(
                                session.session.updatedAt
                            )
                        )
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "• ${session.messageCount} messages",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Rename dialog
    if (showRenameDialog) {
        RenameSessionDialog(
            currentTitle = session.session.title,
            onConfirm = { newTitle ->
                onRename(newTitle)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }
}

/**
 * Session context menu
 */
@Composable
private fun SessionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    isPinned: Boolean,
    onPin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = if (isPinned) "Unpin" else "Pin to top",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            onClick = onPin,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        )

        DropdownMenuItem(
            text = {
                Text(
                    text = "Rename session",
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            onClick = onRename,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )

        Divider(color = MaterialTheme.colorScheme.outline)

        DropdownMenuItem(
            text = {
                Text(
                    text = "Delete conversation",
                    color = MaterialTheme.colorScheme.error
                )
            },
            onClick = onDelete,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            }
        )
    }
}

/**
 * Rename session dialog
 */
@Composable
private fun RenameSessionDialog(
    currentTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newTitle by remember { mutableStateOf(currentTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rename Session",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column {
                Text(
                    text = "Enter a new name for this conversation:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                TextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(newTitle) },
                enabled = newTitle.isNotBlank() && newTitle != currentTitle,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Rename",
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

/**
 * Empty history state - PRD Section 16.5
 */
@Composable
private fun EmptyHistoryState(
    onStartNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "📭",
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Text(
            text = "No conversation history",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Start chatting with AURA to see your conversations appear here",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onStartNewChat,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                text = "💬 Start New Chat",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

// Helper functions and data classes

/**
 * Get session icon based on title/type
 */
private fun getSessionIcon(title: String): String {
    return when {
        title.contains("morning", ignoreCase = true) || title.contains(
            "briefing",
            ignoreCase = true
        ) -> "🌅"

        title.contains("meeting", ignoreCase = true) -> "💼"
        title.contains("task", ignoreCase = true) || title.contains(
            "planning",
            ignoreCase = true
        ) -> "📝"

        title.contains("question", ignoreCase = true) -> "🤔"
        title.contains("research", ignoreCase = true) -> "🔍"
        else -> "💬"
    }
}

/**
 * Format relative time (e.g., "2 hours ago", "Yesterday")
 */
private fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp

    return when {
        diff < 60 * 1000 -> "Just now"
        diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} min ago"
        diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} hours ago"
        diff < 48 * 60 * 60 * 1000 -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
    }
}

// Data classes for History functionality

/**
 * Filter modes for conversation history
 */
enum class FilterMode {
    ALL, TODAY, WEEK, MONTH
}

/**
 * Conversation session with additional details for display
 */
data class ConversationSessionWithDetails(
    val session: ConversationSession,
    val messageCount: Int,
    val firstMessagePreview: String?
)

/**
 * Conversation session entity
 */
data class ConversationSession(
    val sessionId: String,
    val title: String,
    val icon: String? = null,
    val firstMessageId: String,
    val lastMessageId: String,
    val messageCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isPinned: Boolean = false,
    val isArchived: Boolean = false
)