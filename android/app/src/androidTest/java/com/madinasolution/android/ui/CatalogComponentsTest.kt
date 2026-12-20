package com.madinasolution.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CatalogComponentsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptySearchStateOffersClearAction() {
        var cleared = false
        composeRule.setContent {
            MaterialTheme {
                CatalogEmptyState(query = "stiker", onClear = { cleared = true })
            }
        }

        composeRule.onNodeWithText("Belum ada hasil yang cocok").assertExists()
        composeRule.onNodeWithText("Hapus pencarian").performClick()
        composeRule.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun emptyCatalogStateExplainsRecovery() {
        composeRule.setContent {
            MaterialTheme {
                CatalogEmptyState(query = "", onClear = {})
            }
        }

        composeRule.onNodeWithText("Katalog belum tersedia").assertExists()
        composeRule.onNodeWithText("Silakan coba lagi sebentar lagi.").assertExists()
    }
}
