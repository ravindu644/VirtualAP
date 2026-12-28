package com.virtualap.app.ui.component

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.virtualap.app.R
import com.virtualap.app.ui.theme.MonoSmall
import com.virtualap.app.util.ApClient
import com.virtualap.app.util.copyText

/**
 * A device in a group, measured like a [GroupRow]. The whole row copies the MAC, whose own line is
 * too small to hit. The [action] at its end keeps its tap to itself.
 */
@Composable
fun DeviceRow(client: ApClient, icon: ImageVector, action: @Composable RowScope.() -> Unit) {
    val context = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .groupRow()
            .clickable(onClickLabel = stringResource(R.string.mac_copy)) {
                context.copyText(context.getString(R.string.mac_label), client.mac)
                Toast.makeText(context, R.string.mac_copied, Toast.LENGTH_SHORT).show()
            }
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            // A text button has 12dp of its own beside its word, like an icon button beside its icon
            .padding(start = rowInset(), end = iconButtonInset(), top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(rowInset()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // On a 240dp screen the addresses need its room
        if (!isCompactWidth()) {
            Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = muted)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                client.name ?: stringResource(R.string.client_unnamed),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            // A line each: beside the action, the two do not fit on one on a phone
            client.ip?.let { Text(it, style = MonoSmall, color = muted) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(client.mac, Modifier.weight(1f, fill = false), style = MonoSmall, color = muted)
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = muted, modifier = Modifier.size(16.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = action)
    }
}

/** A word at the end of a [DeviceRow]. [description] names the device too, for a screen reader. */
@Composable
fun DeviceTextAction(label: String, description: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(label, maxLines = 1)
    }
}

@Composable
fun DeviceRemoveAction(description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Outlined.Delete, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** What stands in a list's group when nobody is on the list. */
@Composable
fun EmptyRow(text: String) {
    GroupBlock {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
