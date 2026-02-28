package com.volodin.cauldron.client.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.volodin.cauldron.client.data.model.ChatDto
import com.volodin.cauldron.client.data.model.ChatType

@Composable
fun ChatListItem(
    chat: ChatDto,
    currentUserId: String?,
    onClick: () -> Unit
) {
    val displayName: String = chat.name ?: when {
        chat.type == ChatType.DIRECT -> "Чат с пользователем"
        else -> "Групповой чат (${chat.memberIds.size})"
    }

    val typeLabel = when (chat.type) {
        ChatType.DIRECT -> "Личный"
        ChatType.GROUP -> "Группа"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = displayName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = typeLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
}
