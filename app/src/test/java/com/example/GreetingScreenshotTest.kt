package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.PdfDocument
import com.example.ui.PdfItemCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val mockPdf = PdfDocument(
        id = 1,
        uri = "content://mock_path/document.pdf",
        title = "User Manual Guide",
        fileSize = 1048576, // 1 MB
        totalPages = 10,
        currentPage = 2,
        isBookmarked = true
    )

    composeTestRule.setContent {
      MyApplicationTheme {
        PdfItemCard(
            pdf = mockPdf,
            onClick = {},
            onToggleBookmark = {},
            onDelete = {}
        )
      }
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
