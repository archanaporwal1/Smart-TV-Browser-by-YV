package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.data.model.SearchEngine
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

@OptIn(ExperimentalTvMaterial3Api::class)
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
    compact: Boolean = false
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
    val barHeight = if (compact) 48.dp else 54.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(TheaterSurface, RoundedCornerShape(14.dp))
                .border(if (inputFocused || isVoiceListening) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Search Engine Selector Chip
            Surface(
                onClick = onOpenEnginePicker,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = TheaterSurfaceElevated,
                    contentColor = GoldAccent,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))),
                    focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("omnibox_engine_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Engine: ${activeEngine.displayName}",
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (compact) activeEngine.shortLabel else activeEngine.displayName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Smart URL / Query Input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = if (isVoiceListening) {
                            "Listening for voice search..."
                        } else {
                            "Search ${activeEngine.displayName} or type website URL..."
                        },
                        color = if (isVoiceListening) CoralDanger else MutedSlate,
                        fontSize = if (compact) 14.sp else 16.sp,
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = CrispWhite,
                        fontSize = if (compact) 15.sp else 16.sp,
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
                IconButton(
                    onClick = { onQueryChange("") },
                    colors = IconButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("omnibox_clear_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search text", modifier = Modifier.size(18.dp))
                }
            }

            // Voice Search Mic Button
            IconButton(
                onClick = onVoiceClick,
                colors = IconButtonDefaults.colors(
                    containerColor = if (isVoiceListening) CoralDanger else TheaterSurfaceElevated,
                    contentColor = if (isVoiceListening) TheaterVoid else GoldAccent,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid
                ),
                border = IconButtonDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
                ),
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

            // Go / Submit Button
            IconButton(
                onClick = onSubmit,
                colors = IconButtonDefaults.colors(
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid
                ),
                border = IconButtonDefaults.border(
                    focusedBorder = Border(BorderStroke(2.dp, ElectricCyan))
                ),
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

        if (!compact) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quick append:", fontSize = 12.sp, color = MutedSlate)
                DomainShortcuts.forEach { suffix ->
                    Surface(
                        onClick = {
                            val trimmed = query.trimEnd()
                            if (!trimmed.endsWith(suffix, ignoreCase = true)) {
                                onQueryChange("$trimmed$suffix")
                            }
                        },
                        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                        colors = ClickableSurfaceDefaults.colors(
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid
                        ),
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
