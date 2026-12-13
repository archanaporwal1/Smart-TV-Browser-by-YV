package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OmniboxSuggestion
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.SuggestionSource
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid

private val DomainShortcuts = listOf(".com", ".in", ".org", ".net")

@Composable
fun VoiceSmartOmnibox(
    query: String,
    activeEngine: SearchEngine,
    isVoiceListening: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onVoiceClick: () -> Unit,
    onOpenEnginePicker: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    suggestions: List<OmniboxSuggestion> = emptyList(),
    onSelectSuggestion: (OmniboxSuggestion) -> Unit = {}
) {
    var inputFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = when {
            isVoiceListening -> CoralDanger
            inputFocused -> ElectricCyan
            else -> SubtleBorder
        },
        label = "omniboxBorder"
    )
    val barHeight = if (compact) 56.dp else 58.dp

    BoxWithConstraints(modifier = modifier) {
        val narrow = maxWidth < 400.dp
        val gap = if (narrow) 4.dp else 8.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .background(TheaterSurface, RoundedCornerShape(14.dp))
                    .border(if (inputFocused || isVoiceListening) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = if (narrow) 4.dp else 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                TvRevealIconButton(
                    label = "Search Engine: ${activeEngine.displayName}",
                    onClick = onOpenEnginePicker,
                    shape = RoundedCornerShape(10.dp),
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    borderColor = SubtleBorder,
                    focusedBorderColor = CrispWhite,
                    revealPlacement = RevealPlacement.Below,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("omnibox_engine_button")
                ) {
                    SearchEngineBrandLogo(
                        engine = activeEngine,
                        size = 24.dp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (narrow) 4.dp else 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = when {
                                isVoiceListening -> "Listening..."
                                narrow -> "Search or enter URL"
                                else -> "Search ${activeEngine.displayName} or type website URL..."
                            },
                            color = if (isVoiceListening) CoralDanger else MutedSlate,
                            fontSize = if (compact || narrow) 14.sp else 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = CrispWhite,
                            fontSize = if (compact || narrow) 15.sp else 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(ElectricCyan),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { inputFocused = it.isFocused }
                            .testTag("omnibox_input")
                    )
                }

                if (query.isNotEmpty()) {
                    TvClickIconButton(
                        onClick = { onQueryChange("") },
                        containerColor = TheaterSurfaceElevated,
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        revealLabel = "Clear",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("omnibox_clear_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search text", modifier = Modifier.size(18.dp))
                    }
                }

                TvClickIconButton(
                    onClick = onVoiceClick,
                    containerColor = if (isVoiceListening) CoralDanger else TheaterSurfaceElevated,
                    contentColor = if (isVoiceListening) TheaterVoid else GoldAccent,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    focusedBorderColor = CrispWhite,
                    revealLabel = if (isVoiceListening) "Stop Voice Search" else "Voice Search",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("omnibox_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = if (isVoiceListening) "Stop voice search" else "Voice search",
                        modifier = Modifier.size(20.dp)
                    )
                }

                TvClickIconButton(
                    onClick = onSubmit,
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    focusedBorderColor = ElectricCyan,
                    revealLabel = "Go",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("omnibox_go_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Go to URL or search",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (query.isNotBlank() && suggestions.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface, RoundedCornerShape(12.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .padding(6.dp)
                        .testTag("omnibox_suggestions_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    suggestions.take(4).forEachIndexed { idx, suggestion ->
                        val sourceIcon = when (suggestion.source) {
                            SuggestionSource.QUICKLINK -> Icons.Default.Star
                            SuggestionSource.BOOKMARK -> Icons.Default.Bookmark
                            SuggestionSource.HISTORY -> Icons.Default.History
                        }
                        val sourceColor = when (suggestion.source) {
                            SuggestionSource.QUICKLINK -> GoldAccent
                            SuggestionSource.BOOKMARK -> GoldAccent
                            SuggestionSource.HISTORY -> ElectricCyan
                        }
                        TvClickSurface(
                            onClick = { onSelectSuggestion(suggestion) },
                            shape = RoundedCornerShape(8.dp),
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            borderColor = SubtleBorder,
                            focusedBorderColor = CrispWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("omnibox_suggestion_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = sourceIcon,
                                    contentDescription = suggestion.source.label,
                                    tint = sourceColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = suggestion.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = SmartOmniboxResolver.extractHost(suggestion.url).ifBlank { suggestion.url },
                                    fontSize = 12.sp,
                                    color = LocalContentColor.current.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (!compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick append:", fontSize = 12.sp, color = MutedSlate)
                    DomainShortcuts.forEach { suffix ->
                        TvClickSurface(
                            onClick = {
                                val trimmed = query.trimEnd()
                                if (!trimmed.endsWith(suffix, ignoreCase = true)) {
                                    onQueryChange("$trimmed$suffix")
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(suffix, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
