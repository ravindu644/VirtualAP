package com.virtualap.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtualap.app.ui.theme.MonoMedium
import com.virtualap.app.ui.theme.MonoSmall

/** The gap between two rows of a group, through which the screen shows. It is the app's only divider. */
val GroupGap = 2.dp

/**
 * A stack of rows, clipped to the group's outer corners. Every row draws its own background with
 * [groupRow], so rows can come and go and none has to know where it stands. For a group in a
 * dialog or a sheet; on a page use [SettingsGroup], which adds the page's margins.
 */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.largeIncreased),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
        content = content
    )
}

/** A [RowGroup] on a page. It carries the gap under it, so a page never puts a Spacer between groups. */
@Composable
fun SettingsGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    RowGroup(modifier.padding(horizontal = screenGutter()).padding(bottom = 12.dp), content)
}

/** The surface of one row or block. What makes it tappable goes after it, so the ripple stays inside. */
@Composable
fun Modifier.groupRow(): Modifier =
    clip(MaterialTheme.shapes.extraSmall).background(MaterialTheme.colorScheme.surfaceContainer)

/** The label above a group. */
@Composable
fun GroupHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.fillMaxWidth().padding(horizontal = screenGutter() + rowInset(), vertical = 8.dp).semantics { heading() }
    )
}

/** Helper text under a [GroupHeader], above its group. */
@Composable
fun GroupIntro(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = screenGutter() + rowInset()).padding(bottom = 12.dp)
    )
}

/** The icon of a setting: 24dp in a 40dp tinted circle. */
@Composable
fun RowIcon(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // The title is read out already, so the icon stays silent
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(24.dp))
    }
}

/**
 * The inside of every row: a 40dp leading slot, a title over one supporting line, and what stands
 * at the end. [modifier] carries [groupRow] and the click. [endPadding] is [iconButtonInset] for a
 * row that ends in an icon button.
 */
@Composable
fun GroupRow(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    supporting: String? = null,
    enabled: Boolean = true,
    supportingStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    supportingModifier: Modifier = Modifier,
    endPadding: Dp = rowInset(),
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .heightIn(min = if (supporting == null) 56.dp else 72.dp)
            .padding(start = rowInset(), end = endPadding, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(rowInset()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) { leading() }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (supporting != null) {
                Text(supporting, supportingModifier, MaterialTheme.colorScheme.onSurfaceVariant, style = supportingStyle)
            }
        }
        if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

/**
 * A row that leads somewhere, with the setting's current [value] under the title. The chevron means
 * something opens in the app; [external] shows that it leaves the app.
 */
@Composable
fun NavRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    mono: Boolean = false,
    external: Boolean = false,
) {
    GroupRow(
        title = title,
        modifier = modifier.groupRow().clickable(role = Role.Button, onClick = onClick),
        leading = icon?.let { { RowIcon(it) } },
        supporting = value,
        supportingStyle = if (mono) MonoSmall else MaterialTheme.typography.bodyMedium
    ) {
        Icon(
            if (external) Icons.AutoMirrored.Outlined.OpenInNew else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** One option of a list to pick from; the whole row is the target. */
@Composable
fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit) {
    GroupRow(
        title = title,
        modifier = Modifier.groupRow().selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        leading = { RadioButton(selected = selected, onClick = null) }
    )
}

/** One solid block for facts about one thing, with nothing to tap and no gaps inside. */
@Composable
fun GroupBlock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.groupRow().fillMaxWidth().padding(rowInset(), 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

/** A field in a group, with a surface of its own like the rows around it. */
@Composable
fun GroupField(top: Dp = 16.dp, content: @Composable () -> Unit) {
    Column(Modifier.groupRow().fillMaxWidth().padding(start = rowInset(), end = rowInset(), top = top, bottom = 16.dp)) { content() }
}

/** One fact in a [GroupBlock]: the label at the start, the value at the end, or under the label when they do not fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FactLine(label: String, value: String, mono: Boolean = false) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(value, style = if (mono) MonoMedium else MaterialTheme.typography.labelLarge)
    }
}

/**
 * Side margin for screen content. The app runs on flip phones as narrow as
 * 240px, where 16dp a side plus a group's own padding leaves too little room
 * for a field label, so narrow windows get half.
 */
@Composable
fun screenGutter(): Dp = if (isCompactWidth()) 8.dp else 16.dp

/** Side padding inside a row, and the gap after its icon. */
@Composable
fun rowInset(): Dp = if (isCompactWidth()) 12.dp else 16.dp

/** What is left of [rowInset] beside an icon button: its icon stands 12 inside its 48 touch area. */
@Composable
fun iconButtonInset(): Dp = rowInset() - 12.dp

/** True below the width where two fields or two buttons still fit side by side. */
@Composable
fun isCompactWidth(): Boolean = LocalConfiguration.current.screenWidthDp < 320

/**
 * True on a window too short for full-size bars, a 320px-tall flip phone or a
 * phone in landscape with the keyboard up, where a 64dp top bar and a 100dp
 * action bar would leave the content a sliver.
 */
@Composable
fun isShortHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 480
