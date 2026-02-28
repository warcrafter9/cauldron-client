package com.volodin.cauldron.client.ui.screen.chatlist

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.volodin.cauldron.client.data.model.UserDto
import com.volodin.cauldron.client.ui.component.ChatListItem
import com.volodin.cauldron.client.viewmodel.ChatListUiState
import com.volodin.cauldron.client.viewmodel.ChatListViewModel
import com.volodin.cauldron.client.viewmodel.CreateChatDialog
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen() {
    val viewModel: ChatListViewModel = koinInject()
    DisposableEffect(Unit) { onDispose { viewModel.clear() } }

    val uiState by viewModel.uiState.collectAsState()
    val dialog by viewModel.createDialog.collectAsState()
    var fabMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cauldron") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Выйти")
                    }
                }
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { fabMenuExpanded = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Создать чат")
                }
                DropdownMenu(
                    expanded = fabMenuExpanded,
                    onDismissRequest = { fabMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Личный чат") },
                        onClick = {
                            fabMenuExpanded = false
                            viewModel.showDirectChatDialog()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Групповой чат") },
                        onClick = {
                            fabMenuExpanded = false
                            viewModel.showGroupChatDialog()
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is ChatListUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            is ChatListUiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.load() }) { Text("Повторить") }
                }
            }

            is ChatListUiState.Success -> {
                if (state.chats.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(paddingValues),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Нет чатов. Нажмите + чтобы начать.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
                        items(state.chats) { chat ->
                            ChatListItem(
                                chat = chat,
                                currentUserId = state.currentUser?.id,
                                onClick = { viewModel.openChat(chat) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Create direct chat dialog
    when (val d = dialog) {
        is CreateChatDialog.DirectChat -> DirectChatDialog(
            users = d.users,
            onDismiss = { viewModel.dismissDialog() },
            onSelect = { viewModel.createDirectChat(it.id) }
        )
        is CreateChatDialog.GroupChat -> GroupChatDialog(
            users = d.users,
            onDismiss = { viewModel.dismissDialog() },
            onCreate = { name, ids -> viewModel.createGroupChat(name, ids) }
        )
        is CreateChatDialog.None -> Unit
    }
}

@Composable
private fun DirectChatDialog(
    users: List<UserDto>,
    onDismiss: () -> Unit,
    onSelect: (UserDto) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выбрать пользователя") },
        text = {
            LazyColumn {
                items(users) { user ->
                    TextButton(
                        onClick = { onSelect(user) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${user.nickname} (${user.email})")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun GroupChatDialog(
    users: List<UserDto>,
    onDismiss: () -> Unit,
    onCreate: (String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    val selected = remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Создать группу") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название группы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (users.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Участники:", style = MaterialTheme.typography.labelMedium)
                    LazyColumn {
                        items(users) { user ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = user.id in selected.value,
                                    onCheckedChange = { checked ->
                                        selected.value = if (checked) {
                                            selected.value + user.id
                                        } else {
                                            selected.value - user.id
                                        }
                                    }
                                )
                                Text("${user.nickname} (${user.email})")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onCreate(name, selected.value.toList()) },
                enabled = name.isNotBlank()
            ) {
                Text("Создать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
