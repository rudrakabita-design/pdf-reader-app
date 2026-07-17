package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PdfDocument
import com.example.data.PdfViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: PdfViewModel,
    onPdfSelected: (PdfDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val pdfs by viewModel.filteredPdfs.collectAsState()
    val allPdfsUnfiltered by viewModel.allPdfs.collectAsState()
    val bookmarkedPdfs by viewModel.bookmarkedPdfs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val userEmail by viewModel.userEmail.collectAsState()
    val context = LocalContext.current
    val localFiles by viewModel.localDirectoryFiles.collectAsState()
    var customPathInput by remember { mutableStateOf("") }

    // 0 = All Files, 1 = Bookmarks (Starred)
    var selectedTab by remember { mutableStateOf(0) }
    var showDeleteConfirmationByPdf by remember { mutableStateOf<PdfDocument?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    // Find the most recently read PDF (the first item in unfiltered list because it's sorted by lastOpened DESC)
    val recentlyReadPdf = remember(allPdfsUnfiltered) {
        allPdfsUnfiltered.firstOrNull()
    }

    // Launcher for system document picker
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importPdf(uri) { importedPdf ->
                onPdfSelected(importedPdf)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8F9FF))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PDF Reader",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1B1F),
                                letterSpacing = (-0.5).sp
                            )
                        )
                        Text(
                            text = "${allPdfsUnfiltered.size} documents available",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF49454F),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Import round button header (M3 theme accent)
                        IconButton(
                            onClick = { documentPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color(0xFFFFDAD7), CircleShape)
                                .testTag("import_pdf_button_header"),
                            colors = IconButtonDefaults.iconButtonColors(contentColor = Color(0xFF410002))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Import PDF",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Avatar placeholder badge (Interactive profile settings)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFC00010))
                                .clickable { showProfileDialog = true }
                                .testTag("user_avatar_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = getInitials(userName, userEmail),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Modern Search Bar matching Bento Grid Design Guidelines
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                    placeholder = {
                        Text(
                            text = "Search documents...",
                            color = Color(0xFF49454F).copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF1C1B1F)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = Color(0xFF1C1B1F)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF1C1B1F),
                        unfocusedTextColor = Color(0xFF1C1B1F),
                        focusedBorderColor = Color(0xFFC00010),
                        unfocusedBorderColor = Color(0xFFCAC4D0),
                        cursorColor = Color(0xFFC00010),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }
        },
        floatingActionButton = {
            // High contrast floating action button
            ExtendedFloatingActionButton(
                onClick = { documentPickerLauncher.launch(arrayOf("application/pdf")) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("import_pdf_button"),
                containerColor = Color(0xFFC00010),
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                text = { Text("Open PDF File") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFAFBFC))
        ) {
            // Error Notification banner
            error?.let { err ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = err,
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: BENTO HERO CARD ("Continue Reading")
                item {
                    if (recentlyReadPdf != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color(0xFFFFDAD7))
                                .clickable { onPdfSelected(recentlyReadPdf) }
                                .padding(20.dp)
                        ) {
                            // Large Background Deco Icon with opacity
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = Color(0xFFBA1A1A).copy(alpha = 0.08f),
                                modifier = Modifier
                                    .size(120.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 16.dp, y = 16.dp)
                            )

                            Column(
                                modifier = Modifier.fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    // Header Badge
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                Color.White.copy(alpha = 0.6f),
                                                RoundedCornerShape(100.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "CONTINUE READING",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF410002),
                                                fontSize = 9.sp,
                                                letterSpacing = 1.sp
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = recentlyReadPdf.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF410002),
                                            lineHeight = 24.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = "Page ${recentlyReadPdf.currentPage + 1} of ${recentlyReadPdf.totalPages}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFF410002).copy(alpha = 0.7f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = { onPdfSelected(recentlyReadPdf) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFC00010),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Resume",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Empty Welcome Hero Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Color(0xFFFFDAD7))
                                .clickable { documentPickerLauncher.launch(arrayOf("application/pdf")) }
                                .padding(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "WELCOME TO PDF READER",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF410002),
                                            fontSize = 9.sp,
                                            letterSpacing = 1.sp
                                        )
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "No reading history yet",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF410002)
                                        )
                                    )

                                    Text(
                                        text = "Open a document below to get started.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFF410002).copy(alpha = 0.7f)
                                        )
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = { documentPickerLauncher.launch(arrayOf("application/pdf")) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFFC00010),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open Document")
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 2: BENTO QUICK ACTIONS
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Quick Action Card 1: Import Document Picker
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFFF9DEDC))
                                .clickable { documentPickerLauncher.launch(arrayOf("application/pdf")) }
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudUpload,
                                    contentDescription = "Import Document",
                                    tint = Color(0xFF410002),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Import PDF",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF410002)
                                    )
                                )
                            }
                        }

                        // Quick Action Card 2: Starred Files Toggle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(100.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFFFFDAD7))
                                .clickable {
                                    // Toggle between normal and starred view
                                    selectedTab = if (selectedTab == 0) 1 else 0
                                }
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Starred Document list Toggle",
                                    tint = Color(0xFF410002),
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (selectedTab == 1) "Show All Files" else "Show Starred",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF410002)
                                    )
                                )
                            }
                        }
                    }
                }

                // NEW SECTION: LOCAL FILE INPUT & SANDBOX EXPLORER (File API)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(28.dp))
                            .background(Color.White)
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = Color(0xFFC00010),
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Local Sandboxed Storage",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1C1B1F)
                                    )
                                )
                            }
                            
                            // Simple count badge
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFFFDAD7), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${localFiles.size} Files",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color(0xFF410002),
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Direct Path File Input (Standard File API)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF49454F),
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Text input field with direct local File path open button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customPathInput,
                                onValueChange = { customPathInput = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("file_path_input"),
                                textStyle = MaterialTheme.typography.bodySmall,
                                placeholder = {
                                    Text(
                                        text = "e.g. /sdcard/Documents/file.pdf",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF49454F).copy(alpha = 0.6f)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFC00010),
                                    unfocusedBorderColor = Color(0xFFCAC4D0),
                                    focusedContainerColor = Color(0xFFF8F9FF),
                                    unfocusedContainerColor = Color(0xFFF8F9FF)
                                )
                            )

                            Button(
                                onClick = {
                                    if (customPathInput.isNotBlank()) {
                                        viewModel.openLocalFile(customPathInput) { doc ->
                                            onPdfSelected(doc)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("open_path_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFC00010)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Open Path",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "App's Internal Files Directory (Files API List):",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color(0xFF49454F),
                                fontWeight = FontWeight.SemiBold
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (localFiles.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8F9FF), RoundedCornerShape(12.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "No local files found in filesDir",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF49454F)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = {
                                            com.example.data.SamplePdfGenerator.generateSamplesIfNeeded(context)
                                            viewModel.refreshLocalDirectoryFiles()
                                        }
                                    ) {
                                        Text("Recreate Sample PDFs", color = Color(0xFFC00010))
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF8F9FF), RoundedCornerShape(16.dp))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                localFiles.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewModel.openLocalFile(file.absolutePath) { doc ->
                                                    onPdfSelected(doc)
                                                }
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Description,
                                                contentDescription = null,
                                                tint = Color(0xFFB3261E),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = file.name,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = Color(0xFF1C1B1F)
                                                )
                                                Text(
                                                    text = formatFileSize(file.length()),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF49454F)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.openLocalFile(file.absolutePath) { doc ->
                                                        onPdfSelected(doc)
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = "Open",
                                                    tint = Color(0xFFC00010),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    viewModel.deleteLocalFilePhysical(file)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete from Storage",
                                                    tint = Color(0xFFB3261E),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 3: RECENT / SEARCH RESULTS BENTO GRID CARD CONTAINER
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedTab == 0) "Recent Documents" else "Starred Documents",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1C1B1F)
                            )
                        )

                        // Inline tab selectors to toggle
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TextButton(
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.testTag("all_files_tab"),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = if (selectedTab == 0) Color(0xFFC00010) else Color(0xFF49454F)
                                )
                            ) {
                                Text(
                                    text = "All",
                                    fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            TextButton(
                                onClick = { selectedTab = 1 },
                                modifier = Modifier.testTag("bookmarks_tab"),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = if (selectedTab == 1) Color(0xFFC00010) else Color(0xFF49454F)
                                )
                            ) {
                                Text(
                                    text = "Starred",
                                    fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                val activePdfsList = if (selectedTab == 0) pdfs else bookmarkedPdfs

                if (isLoading && activePdfsList.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFFC00010))
                        }
                    }
                } else if (activePdfsList.isEmpty()) {
                    item {
                        // Empty documents inside bento panel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(28.dp))
                                .background(Color.White)
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .background(
                                            Color(0xFFFFDAD7),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selectedTab == 0) Icons.Default.PictureAsPdf else Icons.Default.StarBorder,
                                        contentDescription = null,
                                        tint = Color(0xFF410002),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = if (selectedTab == 0) "No Documents Found" else "No Starred Files",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF1C1B1F)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = if (selectedTab == 0) {
                                        "Tap the import button to add offline documents."
                                    } else {
                                        "Star items in your library to highlight them here."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF49454F),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // List of files rendered beautifully as items in a Bento block
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(28.dp))
                                .background(Color.White)
                                .padding(8.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                activePdfsList.forEach { pdf ->
                                    PdfItemCard(
                                        pdf = pdf,
                                        onClick = { onPdfSelected(pdf) },
                                        onToggleBookmark = { viewModel.toggleBookmark(pdf) },
                                        onDelete = { showDeleteConfirmationByPdf = pdf },
                                        onShare = { ShareUtils.sharePdf(context, pdf) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Spacing block at the bottom
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Delete Confirmation Dialog
    showDeleteConfirmationByPdf?.let { pdf ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmationByPdf = null },
            title = { Text("Remove from list?") },
            text = { Text("Are you sure you want to remove \"${pdf.title}\" from your library history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePdf(pdf)
                        showDeleteConfirmationByPdf = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmationByPdf = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Profile Settings Dialog
    if (showProfileDialog) {
        var tempName by remember { mutableStateOf(userName) }
        var tempEmail by remember { mutableStateOf(userEmail) }

        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Profile Settings", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Customize your display name and email. The first letter of your name and title (surname) will be used to generate your avatar initials.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    OutlinedTextField(
                        value = tempName,
                        onValueChange = { tempName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFC00010),
                            cursorColor = Color(0xFFC00010)
                        )
                    )
                    
                    OutlinedTextField(
                        value = tempEmail,
                        onValueChange = { tempEmail = it },
                        label = { Text("Email Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_email_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFC00010),
                            cursorColor = Color(0xFFC00010)
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateProfile(tempName, tempEmail)
                        showProfileDialog = false
                    },
                    modifier = Modifier.testTag("profile_save_button")
                ) {
                    Text("Save", color = Color(0xFFC00010), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showProfileDialog = false },
                    modifier = Modifier.testTag("profile_cancel_button")
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.outline)
                }
            }
        )
    }
}

@Composable
fun PdfItemCard(
    pdf: PdfDocument,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("pdf_item_card_${pdf.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Elegant styled PDF Red Icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFF2B8B5), Color(0xFFE28B88))
                        ),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PictureAsPdf,
                    contentDescription = null,
                    tint = Color(0xFF601410),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text Info Panel
            Column(
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = pdf.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color(0xFF1C1B1F)
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formatFileSize(pdf.fileSize),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F)
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F)
                    )
                    Text(
                        text = if (pdf.totalPages > 0) "${pdf.totalPages} pages" else "Reading...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF49454F)
                    )
                }

                // Progress Indicator
                if (pdf.totalPages > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val progress = if (pdf.totalPages > 0) {
                        (pdf.currentPage + 1).toFloat() / pdf.totalPages.toFloat()
                    } else 0f

                    val percentage = (progress * 100).toInt()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                        Text(
                            text = "$percentage%",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onShare,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("share_button_${pdf.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share PDF",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("toggle_bookmark_button_${pdf.id}")
                ) {
                    Icon(
                        imageVector = if (pdf.isBookmarked) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle bookmark",
                        tint = if (pdf.isBookmarked) Color(0xFFFFB300) else Color(0xFF49454F)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_button_${pdf.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove file",
                        tint = Color(0xFFB3261E).copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format("%.2f MB", mb)
    } else {
        String.format("%.1f KB", kb)
    }
}

private fun getInitials(name: String, email: String): String {
    val cleanName = name.trim()
    if (cleanName.isNotEmpty()) {
        val parts = cleanName.split("\\s+".toRegex())
        if (parts.size >= 2) {
            val firstChar = parts[0].firstOrNull()?.uppercaseChar() ?: ' '
            val secondChar = parts[1].firstOrNull()?.uppercaseChar() ?: ' '
            return "$firstChar$secondChar"
        } else if (parts.isNotEmpty()) {
            val part = parts[0]
            if (part.startsWith("rudrakabita", ignoreCase = true)) {
                return "RK"
            }
            if (part.length >= 2) {
                val firstChar = part.firstOrNull()?.uppercaseChar() ?: ' '
                val secondChar = part.find { it.isUpperCase() } ?: part.getOrNull(1)
                val secondCharUpper = secondChar?.uppercaseChar() ?: ' '
                return "$firstChar$secondCharUpper"
            }
            return part.take(1).uppercase()
        }
    }
    
    val cleanEmail = email.trim()
    if (cleanEmail.isNotEmpty()) {
        val username = cleanEmail.substringBefore("@")
        val parts = username.split("[._-]".toRegex())
        if (parts.size >= 2) {
            val firstChar = parts[0].firstOrNull()?.uppercaseChar() ?: ' '
            val secondChar = parts[1].firstOrNull()?.uppercaseChar() ?: ' '
            return "$firstChar$secondChar"
        } else if (username.length >= 2) {
            if (username.startsWith("rudrakabita", ignoreCase = true)) {
                return "RK"
            }
            val firstChar = username[0].uppercaseChar()
            val secondChar = username[1].uppercaseChar()
            return "$firstChar$secondChar"
        }
        return username.take(1).uppercase()
    }
    
    return "JD"
}
