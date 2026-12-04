package pl.sebastiankuzyk.playshelf.ui.deals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.sebastiankuzyk.playshelf.AppContainer
import pl.sebastiankuzyk.playshelf.R
import pl.sebastiankuzyk.playshelf.data.remote.CheapSharkLinks
import pl.sebastiankuzyk.playshelf.domain.DealItem
import pl.sebastiankuzyk.playshelf.domain.PulpitFilter
import pl.sebastiankuzyk.playshelf.domain.fitsMinScore
import pl.sebastiankuzyk.playshelf.domain.formatMoney
import pl.sebastiankuzyk.playshelf.ui.LocalPlnRate
import pl.sebastiankuzyk.playshelf.domain.formatSavings
import pl.sebastiankuzyk.playshelf.domain.formatUsd
import pl.sebastiankuzyk.playshelf.domain.matches
import pl.sebastiankuzyk.playshelf.ui.components.CenteredProgress
import pl.sebastiankuzyk.playshelf.ui.components.EmptyHint
import pl.sebastiankuzyk.playshelf.ui.components.PosterFill
import pl.sebastiankuzyk.playshelf.ui.components.SectionHeader
import pl.sebastiankuzyk.playshelf.ui.components.loadErrorText
import pl.sebastiankuzyk.playshelf.ui.components.openUrl
import pl.sebastiankuzyk.playshelf.ui.theme.ShelfColors
import kotlin.math.roundToInt

@Composable
fun DealsScreen(
    container: AppContainer,
    onOpenGame: (Long) -> Unit,
    embedded: Boolean = false,
    filter: PulpitFilter = PulpitFilter(),
    modifier: Modifier = Modifier
) {
    val userId = container.auth.currentUserId()
    val viewModel: DealsViewModel = viewModel(
        key = "deals-$userId",
        factory = DealsViewModel.factory(container, userId)
    )
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val wishlist = state.wishlist.filter { it.entry.matches(filter) }
    val free = state.free.filter { fitsMinScore(it.metacritic, filter.minScore) }
    val cuts = state.cuts.filter { fitsMinScore(it.metacritic, filter.minScore) }

    LazyColumn(modifier.fillMaxSize()) {
        if (embedded) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (filter.restrictsOffers) {
                        Text(
                            text = stringResource(R.string.pulpit_offers_filter_note),
                            color = ShelfColors.muted,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp, end = 4.dp)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = ShelfColors.text
                        )
                    }
                }
            }
        }
        if (!embedded) item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.deals_title),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::refresh) {
                    Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = ShelfColors.text)
                }
            }
            Text(
                text = stringResource(R.string.deals_note),
                color = ShelfColors.muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        item {
            SectionHeader(stringResource(R.string.deals_wishlist), modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
        }
        if (state.wishlist.isEmpty() && !state.wishlistLoading) {
            item {
                Text(
                    stringResource(R.string.deals_wishlist_empty),
                    color = ShelfColors.muted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        } else if (wishlist.isEmpty() && !state.wishlistLoading) {
            item {
                Text(
                    stringResource(R.string.pulpit_filter_empty),
                    color = ShelfColors.muted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        items(wishlist, key = { "wish-${it.entry.gameId}" }) { row ->
            val rate = LocalPlnRate.current
            val cheapest = row.quote?.offers?.minByOrNull { it.priceUsd }
            val price = when {
                cheapest != null -> formatMoney(cheapest.priceUsd, rate)
                row.failed -> stringResource(R.string.error_offline)
                row.quote == null && !state.wishlistLoading -> stringResource(R.string.no_offer)
                else -> stringResource(R.string.prices_loading)
            }
            val store = cheapest?.storeName
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenGame(row.entry.gameId) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(row.entry.title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (store != null) "$store · $price" else price,
                    color = ShelfColors.wishlist,
                    fontSize = 13.sp
                )
            }
        }
        if (state.wishlistLoading) {
            item { CenteredProgress() }
        }
        item {
            SectionHeader(stringResource(R.string.deals_free), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        }
        when {
            state.loadingDeals && state.free.isEmpty() && state.cuts.isEmpty() -> item { CenteredProgress() }
            state.dealsError != null && state.free.isEmpty() && state.cuts.isEmpty() -> item {
                EmptyHint(
                    title = stringResource(R.string.deals_title),
                    body = loadErrorText(state.dealsError!!),
                    action = stringResource(R.string.retry),
                    onAction = viewModel::refresh
                )
            }
            free.isEmpty() && !state.loadingDeals -> item {
                Text(
                    stringResource(if (state.free.isEmpty()) R.string.deals_empty else R.string.pulpit_filter_empty),
                    color = ShelfColors.muted,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            else -> items(free, key = { it.dealId }) { deal ->
                DealRow(deal) { context.openUrl(CheapSharkLinks.redirect(deal.dealId)) }
            }
        }
        item {
            SectionHeader(stringResource(R.string.deals_cuts), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
        }
        if (cuts.isEmpty() && !state.loadingDeals && state.dealsError == null) {
            item {
                Text(
                    stringResource(if (state.cuts.isEmpty()) R.string.deals_empty else R.string.pulpit_filter_empty),
                    color = ShelfColors.muted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
        items(cuts, key = { "cut-${it.dealId}" }) { deal ->
            DealRow(deal) { context.openUrl(CheapSharkLinks.redirect(deal.dealId)) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun DealRow(deal: DealItem, onClick: () -> Unit) {
    val rate = LocalPlnRate.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PosterFill(
            title = deal.title,
            coverUrl = deal.thumbUrl,
            modifier = Modifier
                .size(width = 112.dp, height = 52.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(deal.title, color = ShelfColors.text, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(deal.storeName, color = ShelfColors.muted, fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (deal.salePriceUsd <= 0.0) stringResource(R.string.free) else formatMoney(deal.salePriceUsd, rate),
                    color = ShelfColors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                if (deal.normalPriceUsd > deal.salePriceUsd) {
                    Text(
                        text = formatMoney(deal.normalPriceUsd, rate),
                        color = ShelfColors.muted,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.LineThrough,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.savings_badge, deal.savingsPercent.roundToInt()),
            color = if (deal.salePriceUsd <= 0.0) ShelfColors.success else ShelfColors.accent,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
