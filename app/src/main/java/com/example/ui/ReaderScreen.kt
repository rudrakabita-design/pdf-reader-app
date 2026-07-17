package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PdfDocument
import com.example.data.PdfViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class ColorMode(val label: String, val bgHex: Long) {
    LIGHT("Day Light", 0xFFF5F5F5),
    SEPIA("Soft Sepia", 0xFFF4ECD8),
    NIGHT("Night Dark", 0xFF121212)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    pdf: PdfDocument,
    viewModel: PdfViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var colorMode by remember { mutableStateOf(ColorMode.LIGHT) }
    var showJumpDialog by remember { mutableStateOf(false) }

    // Observe active page index to update ViewModel and Slider UI
    val currentViewedPage by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }

    // Auto-scroll to the last read page upon opening the document
    LaunchedEffect(pdf.id) {
        if (pdf.currentPage > 0 && pdf.currentPage < pdf.totalPages) {
            listState.scrollToItem(pdf.currentPage)
        }
    }

    // Reactively update progress in DB as the user scrolls
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { visibleIndex ->
                if (visibleIndex >= 0 && visibleIndex < pdf.totalPages) {
                    viewModel.updateProgress(pdf.id, visibleIndex)
                }
            }
    }

    // Build color filters based on selected mode
    val colorFilter = remember(colorMode) {
        when (colorMode) {
            ColorMode.LIGHT -> null
            ColorMode.SEPIA -> {
                // Classic warm sepia matrix tint
                val sepiaMatrix = ColorMatrix(floatArrayOf(
                    0.94f, 0.0f,  0.0f,  0f, 0f,
                    0.0f,  0.88f, 0.0f,  0f, 0f,
                    0.0f,  0.0f,  0.76f, 0f, 0f,
                    0f,    0f,    0f,    1f, 0f
                ))
                ColorFilter.colorMatrix(sepiaMatrix)
            }
            ColorMode.NIGHT -> {
                // Perfect high-contrast white-on-black inverting color matrix
                val invertMatrix = ColorMatrix(floatArrayOf(
                    -1f,  0f,  0f, 0f, 255f,
                     0f, -1f,  0f, 0f, 255f,
                     0f,  0f, -1f, 0f, 255f,
                     0f,  0f,  0f, 1f, 0f
                ))
                ColorFilter.colorMatrix(invertMatrix)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pdf.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        modifier = Modifier.testTag("reader_pdf_title")
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Share PDF button
                    IconButton(
                        onClick = { ShareUtils.sharePdf(context, pdf) },
                        modifier = Modifier.testTag("reader_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share PDF file"
                        )
                    }

                    // Star/Bookmark button
                    IconButton(
                        onClick = { viewModel.toggleBookmark(pdf) },
                        modifier = Modifier.testTag("reader_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (pdf.isBookmarked) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle star status",
                            tint = if (pdf.isBookmarked) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Cycle color modes button
                    IconButton(
                        onClick = {
                            colorMode = when (colorMode) {
                                ColorMode.LIGHT -> ColorMode.SEPIA
                                ColorMode.SEPIA -> ColorMode.NIGHT
                                ColorMode.NIGHT -> ColorMode.LIGHT
                            }
                        },
                        modifier = Modifier.testTag("reader_theme_cycle_button")
                    ) {
                        Icon(
                            imageVector = when (colorMode) {
                                ColorMode.LIGHT -> Icons.Default.LightMode
                                ColorMode.SEPIA -> Icons.Default.MenuBook
                                ColorMode.NIGHT -> Icons.Default.DarkMode
                            },
                            contentDescription = "Change eye protection mode",
                            tint = when (colorMode) {
                                ColorMode.LIGHT -> Color(0xFFFFB300)
                                ColorMode.SEPIA -> Color(0xFF8D6E63)
                                ColorMode.NIGHT -> Color(0xFF90CAF9)
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = when (colorMode) {
                        ColorMode.LIGHT -> MaterialTheme.colorScheme.surface
                        ColorMode.SEPIA -> Color(ColorMode.SEPIA.bgHex).copy(alpha = 0.9f)
                        ColorMode.NIGHT -> Color(ColorMode.NIGHT.bgHex)
                    },
                    titleContentColor = when (colorMode) {
                        ColorMode.NIGHT -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = when (colorMode) {
                    ColorMode.LIGHT -> MaterialTheme.colorScheme.surface
                    ColorMode.SEPIA -> Color(ColorMode.SEPIA.bgHex)
                    ColorMode.NIGHT -> Color(ColorMode.NIGHT.bgHex)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Slider Seek Scrollbar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colorMode == ColorMode.NIGHT) Color.LightGray else Color.Unspecified
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Slider(
                            value = currentViewedPage.toFloat(),
                            onValueChange = { newPage ->
                                coroutineScope.launch {
                                    listState.scrollToItem(newPage.toInt())
                                }
                            },
                            valueRange = 0f..maxOf(0f, (pdf.totalPages - 1).toFloat()),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_page_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                            )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = pdf.totalPages.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colorMode == ColorMode.NIGHT) Color.LightGray else Color.Unspecified
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Previous/Next page buttons + status text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous Button
                        IconButton(
                            onClick = {
                                if (currentViewedPage > 0) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(currentViewedPage - 1)
                                    }
                                }
                            },
                            enabled = currentViewedPage > 0,
                            modifier = Modifier.testTag("reader_prev_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateBefore,
                                contentDescription = "Previous page",
                                tint = if (colorMode == ColorMode.NIGHT) Color.White else Color.Unspecified
                            )
                        }

                        // Status Info + Jump trigger
                        TextButton(
                            onClick = { showJumpDialog = true },
                            modifier = Modifier.testTag("reader_page_indicator_button")
                        ) {
                            Text(
                                text = "Page ${currentViewedPage + 1} of ${pdf.totalPages}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = when (colorMode) {
                                    ColorMode.NIGHT -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                        }

                        // Next Button
                        IconButton(
                            onClick = {
                                if (currentViewedPage < pdf.totalPages - 1) {
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(currentViewedPage + 1)
                                    }
                                }
                            },
                            enabled = currentViewedPage < pdf.totalPages - 1,
                            modifier = Modifier.testTag("reader_next_page_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NavigateNext,
                                contentDescription = "Next page",
                                tint = if (colorMode == ColorMode.NIGHT) Color.White else Color.Unspecified
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Pinch-to-zoom container wrapping the scrollable PDF views
        ZoomableBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(colorMode.bgHex))
                .testTag("reader_zoomable_container")
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    count = pdf.totalPages,
                    key = { it }
                ) { index ->
                    PdfPage(
                        uriString = pdf.uri,
                        pageIndex = index,
                        colorFilter = colorFilter,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Jump to Page Dialog
    if (showJumpDialog) {
        var pageInput by remember { mutableStateOf("") }
        var isInputError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Jump to Page") },
            text = {
                Column {
                    Text(
                        text = "Enter a page number between 1 and ${pdf.totalPages}:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = {
                            pageInput = it.filter { char -> char.isDigit() }
                            isInputError = false
                        },
                        label = { Text("Page Number") },
                        isError = isInputError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("jump_page_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors()
                    )
                    if (isInputError) {
                        Text(
                            text = "Invalid page number. Please enter a value from 1 to ${pdf.totalPages}.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val selectedPage = pageInput.toIntOrNull()
                        if (selectedPage != null && selectedPage in 1..pdf.totalPages) {
                            coroutineScope.launch {
                                listState.scrollToItem(selectedPage - 1)
                            }
                            showJumpDialog = false
                        } else {
                            isInputError = true
                        }
                    },
                    modifier = Modifier.testTag("jump_page_confirm_button")
                ) {
                    Text("Go")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
