package com.vextrainer.android.presentation.ui.lessons.viewer

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.style.BackgroundColorSpan
import android.text.style.LeadingMarginSpan
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vextrainer.android.R
import com.vextrainer.android.domain.model.lesson.TopicDetails
import com.vextrainer.android.presentation.components.ErrorCard
import com.vextrainer.android.presentation.components.LoadingOverlay
import com.vextrainer.android.presentation.components.VexTopAppBar
import io.noties.markwon.Markwon
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.Prism4jThemeDefault
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.prism4j.Prism4j
import io.noties.markwon.image.picasso.PicassoImagesPlugin

@Composable
fun TopicViewerScreen(
    onPrevious: (topicId: Int) -> Unit,
    onNext: (topicId: Int) -> Unit,
    onBack: () -> Unit,         // retained for NavGraph compat; VexTopAppBar ignores it
    onHomeClick: () -> Unit,
    viewModel: TopicViewerViewModel = hiltViewModel()
) {
    val uiState = viewModel.uiState.collectAsStateWithLifecycle()
    val state   by uiState
    val context  = LocalContext.current
    val isDark   = isSystemInDarkTheme()

    val markwon = remember(context, isDark) {
        val prism4j = Prism4j(object : io.noties.prism4j.GrammarLocator {
            override fun grammar(prism4j: Prism4j, language: String) = null
            override fun languages(): MutableSet<String> = mutableSetOf()
        })
        val codeTheme = if (isDark) Prism4jThemeDarkula.create() else Prism4jThemeDefault.create()
        Markwon.builder(context)
            .usePlugin(PicassoImagesPlugin.create(context))
            .usePlugin(SyntaxHighlightPlugin.create(prism4j, codeTheme))
            .usePlugin(TablePlugin.create(context))
            .build()
    }

    Scaffold(
        topBar = {
            VexTopAppBar(
                title       = state.topic?.topicTitle ?: "",
                onLogoClick = onHomeClick,
                actions     = {
                    if (state.isRead) {
                        Icon(
                            imageVector        = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.topic_read_label),
                            tint               = Color(0xFF2E7D32),
                            modifier           = Modifier.padding(end = 12.dp)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                state.isLoadingMeta -> LoadingOverlay()

                state.metaError != null -> ErrorCard(
                    message = state.metaError!!.asString(),
                    onRetry = viewModel::retryMeta
                )

                state.topic != null -> TopicContent(
                    topic            = state.topic!!,
                    markdownContent  = state.markdownContent,
                    isLoadingContent = state.isLoadingContent,
                    contentError     = state.contentError?.asString(),
                    isRead           = state.isRead,
                    isMarkingRead      = state.isMarkingRead,
                    isBookmarked       = state.isBookmarked,
                    isTogglingBookmark = state.isTogglingBookmark,
                    markwon            = markwon,
                    isDark           = isDark,
                    onMarkRead         = viewModel::markAsRead,
                    onToggleBookmark   = viewModel::toggleBookmark,
                    onPrevious         = { state.topic?.previousTopicId?.let(onPrevious) },
                    onNext           = { state.topic?.nextTopicId?.let(onNext) },
                    onRetryContent   = { viewModel.retryContent() }
                )
            }
        }
    }
}

@Composable
private fun TopicContent(
    topic: TopicDetails,
    markdownContent: String,
    isLoadingContent: Boolean,
    contentError: String?,
    isRead: Boolean,
    isMarkingRead: Boolean,
    isBookmarked: Boolean,
    isTogglingBookmark: Boolean,
    markwon: Markwon,
    isDark: Boolean,
    onMarkRead: () -> Unit,
    onToggleBookmark: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRetryContent: () -> Unit
) {
    val textColorInt  = MaterialTheme.colorScheme.onBackground.toArgb()
    val bgColorInt    = MaterialTheme.colorScheme.background.toArgb()
    val codeBlockBgInt   = if (isDark) 0xFF1E1E1E.toInt() else 0xFFF5F5F5.toInt()
    val codeBlockTextInt = if (isDark) 0xFFD4D4D4.toInt() else 0xFF212121.toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text  = "${topic.moduleName}  ›  ${topic.lessonTitle}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        when {
            isLoadingContent -> {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            }
            contentError != null -> {
                Text(text = contentError,
                     style = MaterialTheme.typography.bodyMedium,
                     color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRetryContent) {
                    Text(stringResource(R.string.action_retry))
                }
            }
            markdownContent.isNotBlank() -> {
                val blocks          = remember(markdownContent) { parseMarkdownBlocks(markdownContent) }
                // Plain map, not Compose state: toggling updates the views directly, and this
                // only restores what was open when the content is rebuilt (e.g. after Mark as Read).
                val expandedDetails = remember(markdownContent) { mutableMapOf<Int, Boolean>() }
                val style = MarkdownViewStyle(
                    textColor      = textColorInt,
                    background     = bgColorInt,
                    codeBackground = codeBlockBgInt,
                    codeText       = codeBlockTextInt
                )
                AndroidView(
                    factory = { ctx ->
                        LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                        }
                    },
                    update = { container ->
                        container.removeAllViews()
                        renderMarkdownBlocks(container, blocks, markwon, style, expandedDetails)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Previous · Mark as Read · Next — all in one row
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            // Previous
            if (topic.previousTopicId != null) {
                OutlinedButton(
                    onClick  = onPrevious,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector        = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.topic_prev_button),
                        modifier           = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Read status — single icon button replaces text button
            // RadioButtonUnchecked (primary) = unread/tappable
            // CheckCircle (green)            = read/done
            IconButton(
                onClick  = { if (!isRead) onMarkRead() },
                enabled  = !isRead && !isMarkingRead,
                modifier = Modifier.size(48.dp)
                ) {
                when {
                    isMarkingRead -> CircularProgressIndicator(
                        modifier    = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color       = MaterialTheme.colorScheme.primary
                        )
                    isRead -> Icon(
                        imageVector        = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.topic_marked_read),
                        tint               = Color(0xFF2E7D32),
                        modifier           = Modifier.size(28.dp)
                    )
                    else -> Icon(
                        imageVector        = Icons.Default.RadioButtonUnchecked,
                        contentDescription = stringResource(R.string.topic_mark_read_button),
                        tint               = MaterialTheme.colorScheme.primary,
                        modifier           = Modifier.size(28.dp)
                    )
                }
            }

            // Bookmark toggle
            IconButton(
                onClick = onToggleBookmark,
                enabled = !isTogglingBookmark
            ) {
                Icon(
                    imageVector        = if (isBookmarked) Icons.Default.Bookmark
                                         else              Icons.Default.BookmarkBorder,
                    contentDescription = stringResource(R.string.topic_bookmark_button),
                    tint               = if (isBookmarked) MaterialTheme.colorScheme.primary
                                         else              MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier           = Modifier.size(24.dp)
                )
            }

            // Next
            if (topic.nextTopicId != null) {
                Button(
                    onClick  = onNext,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector        = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.topic_next_button),
                        modifier           = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

private class MarkdownViewStyle(
    val textColor: Int,
    val background: Int,
    val codeBackground: Int,
    val codeText: Int
)

private fun renderMarkdownBlocks(
    container: LinearLayout,
    blocks: List<MarkdownBlock>,
    markwon: Markwon,
    style: MarkdownViewStyle,
    expandedDetails: MutableMap<Int, Boolean>
) {
    val ctx = container.context
    blocks.forEach { block ->
        when (block) {
            is MarkdownBlock.Code -> {
                val scrollView = HorizontalScrollView(ctx).apply {
                    isHorizontalScrollBarEnabled = true
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).also { it.setMargins(0, 16, 0, 16) }
                    setBackgroundColor(style.codeBackground)
                    setPadding(24, 20, 24, 20)
                }
                val codeView = TextView(ctx).apply {
                    textSize = 13f
                    typeface = Typeface.MONOSPACE
                    setTextColor(style.codeText)
                    setBackgroundColor(style.codeBackground)
                    setSingleLine(false)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }
                markwon.setMarkdown(codeView, block.text)
                scrollView.addView(codeView)
                container.addView(scrollView)
            }
            is MarkdownBlock.Text -> {
                val textView = TextView(ctx).apply {
                    textSize = 16f
                    setTextColor(style.textColor)
                    setBackgroundColor(style.background)
                    setLineSpacing(0f, 1.4f)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).also { it.setMargins(0, 4, 0, 4) }
                }
                markwon.setMarkdown(textView, block.text)
                container.addView(textView)
            }
            is MarkdownBlock.Details -> renderDetails(container, block, markwon, style, expandedDetails)
        }
    }
}

/** HTML `<details>`: a "▶ summary" row that shows/hides its content, like a browser does. */
private fun renderDetails(
    container: LinearLayout,
    block: MarkdownBlock.Details,
    markwon: Markwon,
    style: MarkdownViewStyle,
    expandedDetails: MutableMap<Int, Boolean>
) {
    val ctx  = container.context
    val body = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }
    renderMarkdownBlocks(body, block.children, markwon, style, expandedDetails)

    val summary = markwon.toMarkdown(block.summary)
    val header  = TextView(ctx).apply {
        textSize = 16f
        setTextColor(style.textColor)
        gravity   = Gravity.CENTER_VERTICAL
        minHeight = (48 * resources.displayMetrics.density).toInt()   // touch target
        val ripple = TypedValue()
        ctx.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
        setBackgroundResource(ripple.resourceId)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    fun show(expanded: Boolean) {
        // ︎ keeps the triangles as text glyphs instead of emoji on some devices
        header.text = SpannableStringBuilder(if (expanded) "▼︎  " else "▶︎  ")
            .append(summary)
        body.visibility = if (expanded) View.VISIBLE else View.GONE
        ViewCompat.setStateDescription(
            header,
            ctx.getString(if (expanded) R.string.details_expanded else R.string.details_collapsed)
        )
    }

    show(expandedDetails[block.id] ?: block.initiallyOpen)
    header.setOnClickListener {
        val expanded = !(expandedDetails[block.id] ?: block.initiallyOpen)
        expandedDetails[block.id] = expanded
        show(expanded)
    }

    container.addView(header)
    container.addView(body)
}
