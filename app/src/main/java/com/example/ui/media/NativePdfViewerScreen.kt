package com.example.ui.media

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.example.data.local.DownloadRecordEntity
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun NativePdfViewerScreen(
    downloadRecord: DownloadRecordEntity,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val rendererLock = remember { Any() }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var fileDescriptor by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var renderedPage by remember { mutableStateOf<ImageBitmap?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    DisposableEffect(downloadRecord.localUri) {
        onDispose {
            synchronized(rendererLock) {
                runCatching { pdfRenderer?.close() }
                runCatching { fileDescriptor?.close() }
                pdfRenderer = null
                fileDescriptor = null
            }
        }
    }

    LaunchedEffect(downloadRecord.localUri) {
        isLoading = true
        errorMessage = null
        val openedResult = withContext(Dispatchers.IO) {
            runCatching {
                val uriStr = downloadRecord.localUri.trim()
                if (uriStr.isEmpty()) {
                    throw IllegalStateException("File URI not available yet.")
                }
                val parsed = Uri.parse(uriStr)
                val pfd = when (parsed.scheme) {
                    "content", "file" -> context.contentResolver.openFileDescriptor(parsed, "r")
                    else -> {
                        val file = File(uriStr)
                        if (file.exists()) {
                            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                        } else {
                            null
                        }
                    }
                } ?: throw IllegalStateException("Unable to open PDF file.")

                val renderer = PdfRenderer(pfd)
                if (renderer.pageCount <= 0) {
                    runCatching { renderer.close() }
                    runCatching { pfd.close() }
                    throw IllegalStateException("PDF document has no readable pages.")
                }
                Pair(pfd, renderer)
            }
        }

        if (!isActive) {
            openedResult.getOrNull()?.let { (pfd, renderer) ->
                synchronized(rendererLock) {
                    runCatching { renderer.close() }
                    runCatching { pfd.close() }
                }
            }
            return@LaunchedEffect
        }

        openedResult.onSuccess { (pfd, renderer) ->
            synchronized(rendererLock) {
                runCatching { pdfRenderer?.close() }
                runCatching { fileDescriptor?.close() }
                fileDescriptor = pfd
                pdfRenderer = renderer
                pageCount = renderer.pageCount
                currentPage = 0
            }
        }.onFailure { err ->
            errorMessage = err.message ?: "Unable to render PDF"
            isLoading = false
        }
    }

    LaunchedEffect(pdfRenderer, currentPage, zoomScale) {
        val renderer = pdfRenderer ?: return@LaunchedEffect
        isLoading = true
        val bitmap = withContext(Dispatchers.IO) {
            synchronized(rendererLock) {
                runCatching {
                    if (!isActive || pdfRenderer !== renderer || currentPage !in 0 until renderer.pageCount) {
                        return@runCatching null
                    }
                    renderer.openPage(currentPage).use { page ->
                        val targetWidth = (page.width * 2f * zoomScale).toInt().coerceIn(480, 2600)
                        val targetHeight = ((page.height.toFloat() / page.width.toFloat()) * targetWidth)
                            .toInt()
                            .coerceIn(480, 3600)
                        Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888).apply {
                            eraseColor(AndroidColor.WHITE)
                            page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }.asImageBitmap()
                    }
                }.getOrNull()
            }
        }
        if (isActive && bitmap != null) {
            renderedPage = bitmap
        }
        if (isActive) {
            isLoading = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TheaterVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("native_pdf_viewer")
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            if (currentPage > 0) {
                                currentPage -= 1
                                true
                            } else {
                                false
                            }
                        }
                        Key.DirectionRight -> {
                            if (currentPage < pageCount - 1) {
                                currentPage += 1
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        val compactPdf = maxWidth < 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Toolbar
            if (compactPdf) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface)
                        .border(1.dp, SubtleBorder)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            borderColor = Color.Transparent,
                            focusedBorderColor = CrispWhite,
                            revealLabel = "Back",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_close_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back from PDF Reader")
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = downloadRecord.fileName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pageCount > 0) "Page ${currentPage + 1} of $pageCount" else "Native PdfRenderer",
                                fontSize = 12.sp,
                                color = GoldAccent
                            )
                        }

                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Close PDF",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_x_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close PDF Reader")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvClickIconButton(
                            onClick = { currentPage = 0 },
                            enabled = currentPage > 0,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "First Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_first_page")
                        ) {
                            Icon(Icons.Default.FirstPage, contentDescription = "First Page")
                        }

                        TvClickIconButton(
                            onClick = { if (currentPage > 0) currentPage -= 1 },
                            enabled = currentPage > 0,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Previous Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Page")
                        }

                        TvClickIconButton(
                            onClick = { if (currentPage < pageCount - 1) currentPage += 1 },
                            enabled = currentPage < pageCount - 1,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Next Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_next_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Page")
                        }

                        TvClickIconButton(
                            onClick = { if (pageCount > 0) currentPage = pageCount - 1 },
                            enabled = pageCount > 0 && currentPage < pageCount - 1,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Last Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_last_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "Last Page")
                        }

                        TvClickButton(
                            onClick = {
                                zoomScale = when (zoomScale) {
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 1.0f
                                }
                            },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = ElectricCyan,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pdf_zoom_button")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" ${zoomScale}x", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface)
                        .border(1.dp, SubtleBorder)
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            borderColor = Color.Transparent,
                            focusedBorderColor = CrispWhite,
                            revealLabel = "Back",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_close_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back from PDF Reader")
                        }

                        Column {
                            Text(
                                text = downloadRecord.fileName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (pageCount > 0) "Page ${currentPage + 1} of $pageCount" else "Native PdfRenderer",
                                fontSize = 13.sp,
                                color = GoldAccent
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvClickIconButton(
                            onClick = { currentPage = 0 },
                            enabled = currentPage > 0,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "First Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_first_page")
                        ) {
                            Icon(Icons.Default.FirstPage, contentDescription = "First Page")
                        }

                        TvClickIconButton(
                            onClick = { if (currentPage > 0) currentPage -= 1 },
                            enabled = currentPage > 0,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Previous Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Page")
                        }

                        TvClickIconButton(
                            onClick = { if (currentPage < pageCount - 1) currentPage += 1 },
                            enabled = currentPage < pageCount - 1,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Next Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_next_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Page")
                        }

                        TvClickIconButton(
                            onClick = { if (pageCount > 0) currentPage = pageCount - 1 },
                            enabled = pageCount > 0 && currentPage < pageCount - 1,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Last Page",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_last_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "Last Page")
                        }

                        TvClickButton(
                            onClick = {
                                zoomScale = when (zoomScale) {
                                    1.0f -> 1.5f
                                    1.5f -> 2.0f
                                    else -> 1.0f
                                }
                            },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = ElectricCyan,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pdf_zoom_button")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" ${zoomScale}x", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }

                        TvClickIconButton(
                            onClick = onClose,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Close PDF",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("pdf_x_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close PDF Reader")
                        }
                    }
                }
            }

            // Document Canvas
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compactPdf) 10.dp else 24.dp),
                contentAlignment = Alignment.Center
            ) {
                    val pageBitmap = renderedPage
                    when {
                        errorMessage != null -> {
                            Box(
                                modifier = Modifier
                                    .background(TheaterSurface, RoundedCornerShape(16.dp))
                                    .border(1.dp, CoralDanger, RoundedCornerShape(16.dp))
                                    .padding(20.dp)
                            ) {
                                TvClickIconButton(
                                    onClick = onClose,
                                    containerColor = TheaterSurfaceElevated,
                                    contentColor = CrispWhite,
                                    focusedContainerColor = CoralDanger,
                                    focusedContentColor = TheaterVoid,
                                    revealLabel = "Close",
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(48.dp)
                                        .testTag("pdf_error_close_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Close PDF Error")
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(top = 12.dp, end = 44.dp)
                                ) {
                                    Text("Could not open PDF", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CoralDanger)
                                    Text(errorMessage.orEmpty(), fontSize = 15.sp, color = MutedSlate)
                                }
                            }
                        }
                        isLoading && pageBitmap == null -> {
                            CircularProgressIndicator(color = ElectricCyan)
                        }
                        pageBitmap != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    bitmap = pageBitmap,
                                    contentDescription = "PDF page ${currentPage + 1}",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .fillMaxWidth(
                                            when {
                                                compactPdf -> 0.98f
                                                zoomScale > 1f -> 0.92f
                                                else -> 0.72f
                                            }
                                        )
                                        .border(2.dp, SubtleBorder, RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
            }
        }
    }
}
