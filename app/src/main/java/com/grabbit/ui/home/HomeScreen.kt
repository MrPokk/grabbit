package com.grabbit.ui.home

import android.webkit.WebView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabbit.R
import com.grabbit.data.search.MediaSearchResult
import com.grabbit.ui.theme.Dimens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    incomingLink: String?,
    onLinkConsumed: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val listState = rememberLazyListState()
    val tiktokVerification by viewModel.tiktokVerification.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val onOpenSearchResult: (MediaSearchResult) -> Unit = { result ->
        focusManager.clearFocus()
        keyboardController?.hide()
        viewModel.openSearchResult(result)
        coroutineScope.launch { listState.animateScrollToItem(0) }
    }

    LaunchedEffect(incomingLink) {
        if (!incomingLink.isNullOrBlank()) {
            viewModel.acceptSharedLink(incomingLink)
            onLinkConsumed()
        }
    }

    LaunchedEffect(state.preview != null, state.media != null) {
        when {
            state.media != null -> viewModel.onPreviewShown(hasMedia = true)
            state.preview != null -> viewModel.onPreviewShown(hasMedia = false)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        TopAppBar(
            title = { Text(stringResource(R.string.home_title)) },
            scrollBehavior = scrollBehavior,
        )

        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .weight(1f)
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding =
                PaddingValues(
                    start = Dimens.screenHorizontal,
                    end = Dimens.screenHorizontal,
                    top = Dimens.xxs,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.sm),
        ) {
            homeMediaContent(
                state = state,
                settings = settings,
                viewModel = viewModel,
                onOpenSearchResult = onOpenSearchResult,
            )
        }

        UrlCard(
            state = state,
            onUrlChange = viewModel::onUrlChange,
            onClear = viewModel::clear,
            onPaste = viewModel::pasteFromClipboard,
            onPlatformClick = viewModel::onPlatformClick,
            onSubmit = viewModel::submit,
            modifier = Modifier.padding(start = Dimens.md, top = Dimens.xs, end = Dimens.md, bottom = Dimens.lg),
        )
    }

    if (tiktokVerification) {
        TikTokVerificationDialog(
            webView = viewModel.tiktokVerificationWebView(),
            onDone = viewModel::onTikTokVerificationDone,
            onDismiss = {
                viewModel.cancelTikTokWebView()
                viewModel.onTikTokVerificationDone()
            },
        )
    }

    val media = state.media
    if (state.showSheet && media != null) {
        FormatSheet(
            media = media,
            defaults = settings,
            onDismiss = viewModel::dismissSheet,
            onConfirm = viewModel::startDownload,
        )
    }
}

/** Shows the TikTok WebView so the user can pass captcha/anti-bot manually; cookies persist. */
@Composable
private fun TikTokVerificationDialog(
    webView: WebView?,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxSize().padding(Dimens.md)) {
            Text(text = stringResource(R.string.tiktok_verification_title))
            Box(Modifier.weight(1f).padding(top = Dimens.xs)) {
                AndroidView(
                    factory = { ctx -> webView ?: WebView(ctx) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Button(onClick = onDone, modifier = Modifier.padding(top = Dimens.xs)) {
                Text(stringResource(R.string.tiktok_verification_done))
            }
        }
    }
}
