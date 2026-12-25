package com.amine.anvil.ui.prs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.PrRow
import com.amine.anvil.domain.formatKg
import com.amine.anvil.ui.common.formatDate
import kotlin.math.roundToInt

@Composable
fun PrScreen(
    state: PrState,
    detail: PrDetail?,
    onSelect: (String?) -> Unit,
    header: @Composable () -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { header() }
        if (state.pinned.isNotEmpty()) {
            item {
                Text(
                    text = "Tracked lifts",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            items(state.pinned, key = { it.exerciseId }) { lift ->
                PinnedRecordCard(lift, onClick = { onSelect(lift.exerciseId) })
            }
        }

        if (state.others.isNotEmpty()) {
            item {
                Text(
                    text = "Everything else",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 20.dp, start = 4.dp),
                )
            }
            items(state.others, key = { it.exerciseId }) { pr ->
                CompactRecordRow(pr, onClick = { onSelect(pr.exerciseId) })
            }
        }
    }

    detail?.let { PrDetailSheet(it, onDismiss = { onSelect(null) }) }
}

/**
 * The hero treatment for the four lifts being tracked: e1RM as the headline,
 * with the actual set that produced it underneath so the estimate stays honest.
 */
@Composable
private fun PinnedRecordCard(lift: PinnedLift, onClick: () -> Unit) {
    val pr = lift.record
    Surface(
        onClick = onClick,
        enabled = pr != null,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = lift.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (pr == null) {
                // No record yet, so the card stays a slim prompt rather than
                // reserving hero space for a number that is not there.
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Not logged yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = pr.e1rm.roundToInt().toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "kg e1RM",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Text(
                    text = "from ${pr.weightKg.formatKg()} kg x ${pr.reps}" +
                        (if (pr.perHand) " per hand" else "") +
                        "  -  ${formatDate(pr.performedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompactRecordRow(pr: PrRow, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = pr.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${pr.weightKg.formatKg()} kg x ${pr.reps} - ${formatDate(pr.performedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "${pr.e1rm.roundToInt()}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrDetailSheet(detail: PrDetail, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 40.dp)) {
            Text(detail.record.name, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = detail.record.e1rm.roundToInt().toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "kg e1RM",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Text(
                text = "Best set: ${detail.record.weightKg.formatKg()} kg x ${detail.record.reps}" +
                    (if (detail.record.perHand) " per hand" else "") +
                    " on ${formatDate(detail.record.performedAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(24.dp))
            Text(
                text = "PROGRESS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            E1rmChart(points = detail.points)

            if (detail.points.size >= 2) {
                val first = detail.points.first().e1rm
                val last = detail.points.last().e1rm
                val delta = last - first
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (delta >= 0) "+${delta.formatKg()} kg since ${formatDate(detail.points.first().performedAt)}"
                    else "${delta.formatKg()} kg since ${formatDate(detail.points.first().performedAt)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
