package com.mrboomdev.awery.ui.screens.media

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mrboomdev.awery.core.Awery
import com.mrboomdev.awery.core.Platform
import com.mrboomdev.awery.core.utils.toCalendar
import com.mrboomdev.awery.extension.sdk.Media
import com.mrboomdev.awery.resources.*
import com.mrboomdev.awery.ui.navigation.Routes
import com.mrboomdev.awery.ui.components.LocalToaster
import com.mrboomdev.awery.ui.components.toast
import com.mrboomdev.awery.ui.popups.BookmarkMediaDialog
import com.mrboomdev.awery.ui.utils.formatAsCountry
import com.mrboomdev.awery.ui.utils.thenIf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColumnScope.MediaScreenActions(
    destination: Routes.Media,
    viewModel: MediaScreenViewModel,
    alignAtCenter: Boolean,
    stretchButtons: Boolean,
    onWatch: () -> Unit
) {
    val media by viewModel.media.collectAsState()

    var showBookmarkDialog by remember { mutableStateOf(false) }

    SelectionContainer {
        Text(
            modifier = Modifier.fillMaxWidth(),
            textAlign = if(alignAtCenter) TextAlign.Center else TextAlign.Start,
            maxLines = 5,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            text = media.title
        )
    }

    listOfNotNull(
        destination.extensionName ?: viewModel.extension.collectAsState().value?.name,
        media.ageRating,
        media.releaseDate?.takeIf { it > 0L }?.toCalendar()?.get(Calendar.YEAR),
        media.country?.formatAsCountry(),

        media.episodes?.let { episodes ->
            pluralStringResource(when(media.type) {
                Media.Type.WATCHABLE -> Res.plurals.episodes
                Media.Type.READABLE -> Res.plurals.chapters
            }, episodes, episodes)
        },

        media.tags?.takeIf { it.isNotEmpty() }?.joinToString(", ")
    ).joinToString(" • ").takeIf { it.isNotBlank() }?.also { meta ->
        Spacer(Modifier.height(8.dp))

        SelectionContainer {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .thenIf(alignAtCenter) { padding(horizontal = 16.dp) },
                textAlign = if(alignAtCenter) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                text = meta
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),

        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            modifier = Modifier.thenIf(stretchButtons) { weight(1f) },
            onClick = onWatch
        ) {
            Icon(
                modifier = Modifier.size(26.dp),
                contentDescription = null,
                painter = painterResource(when(media.type) {
                    Media.Type.WATCHABLE -> Res.drawable.ic_play_filled
                    Media.Type.READABLE -> Res.drawable.ic_book_filled
                })
            )

            Text(
                modifier = Modifier.padding(start = 8.dp, end = 12.dp),
                text = stringResource(when(media.type) {
                    Media.Type.WATCHABLE -> Res.string.watch_now
                    Media.Type.READABLE -> Res.string.read_now
                })
            )
        }

        FilledTonalButton(
            modifier = Modifier.thenIf(stretchButtons) { weight(1f) },
            onClick = { showBookmarkDialog = true }
        ) {
            Icon(
                modifier = Modifier.size(22.dp),
                painter = painterResource(Res.drawable.ic_bookmark_filled),
                contentDescription = null
            )

            Text(
                modifier = Modifier.padding(start = 8.dp, end = 8.dp),
                text = stringResource(Res.string.bookmark)
            )
        }

        media.url?.also { url ->
            if(Awery.platform != Platform.DESKTOP) return@also
            val toaster = LocalToaster.current

            FilledTonalIconButton(
                onClick = {
                    Awery.copyToClipboard(url)
                    toaster.toast("Link copied to the clipboard!")
                }
            ) {
                Icon(
                    modifier = Modifier.size(22.dp),
                    painter = painterResource(Res.drawable.ic_link),
                    contentDescription = null
                )
            }
        }
    }

    if(showBookmarkDialog) {
        BookmarkMediaDialog(
            extensionId = destination.extensionId,
            media = media
        ) { showBookmarkDialog = false }
    }
}
