package pl.sebastiankuzyk.playshelf.ui.pulpit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.domain.SaleHit
import pl.sebastiankuzyk.playshelf.domain.formatMoney
import pl.sebastiankuzyk.playshelf.domain.formatPln
import pl.sebastiankuzyk.playshelf.ui.LocalPlnRate
import pl.sebastiankuzyk.playshelf.domain.formatSavings
import pl.sebastiankuzyk.playshelf.domain.formatUsd
import pl.sebastiankuzyk.playshelf.domain.steamCovers
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors

@Composable
fun SaleBell(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.size(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(ShelfColors.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.cd_sales),
                tint = ShelfColors.text
            )
        }
        if (count > 0) {
            val label = if (count > 99) "99+" else count.toString()
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                    .clip(CircleShape)
                    .background(ShelfColors.accent)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = ShelfColors.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SaleDialog(
    state: SaleUi,
    onClose: () -> Unit,
    onRefresh: () -> Unit,
    onOpenGame: (Long) -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(ShelfColors.bg)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.sales_title),
                        color = ShelfColors.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                    Text(
                        stringResource(R.string.sales_body),
                        color = ShelfColors.muted,
                        fontSize = 13.sp
                    )
                    Text(
                        stringResource(R.string.sales_no_end),
                        color = ShelfColors.muted,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = ShelfColors.text
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = ShelfColors.text
                    )
                }
            }
            when {
                state.loading && state.hits.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CenteredProgress()
                }
                state.failed && state.hits.isEmpty() -> Text(
                    stringResource(R.string.sales_failed),
                    color = ShelfColors.muted,
                    modifier = Modifier.padding(16.dp)
                )
                state.hits.isEmpty() -> Text(
                    stringResource(R.string.sales_empty),
                    color = ShelfColors.muted,
                    modifier = Modifier.padding(16.dp)
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(state.hits, key = { it.gameId }) { hit ->
                        SaleRow(hit) { onOpenGame(hit.gameId) }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SaleRow(hit: SaleHit, onClick: () -> Unit) {
    val rate = LocalPlnRate.current
    val (portrait, fallback) = steamCovers(hit.gameId, hit.coverUrl)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PosterFill(
            title = hit.title,
            coverUrl = portrait,
            fallbackUrl = fallback,
            modifier = Modifier
                .width(72.dp)
                .height(108.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                hit.title,
                color = ShelfColors.text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(hit.storeName, color = ShelfColors.muted, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    formatMoney(hit.salePriceUsd, rate),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (hit.normalPriceUsd > hit.salePriceUsd) {
                    Text(
                        formatMoney(hit.normalPriceUsd, rate),
                        color = ShelfColors.muted,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            hit.cheapestEverUsd?.let { ever ->
                Text(
                    stringResource(R.string.sales_low, formatMoney(ever, rate)),
                    color = ShelfColors.muted,
                    fontSize = 12.sp
                )
            }
            when {
                hit.belowAlert -> Text(
                    stringResource(R.string.sales_below),
                    color = ShelfColors.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                hit.alertMaxPln != null -> Text(
                    stringResource(R.string.sales_threshold, formatPln(hit.alertMaxPln)),
                    color = ShelfColors.muted,
                    fontSize = 12.sp
                )
            }
        }
        Text(
            formatSavings(hit.savingsPercent),
            color = if (hit.salePriceUsd <= 0.0) ShelfColors.success else ShelfColors.accent,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}
