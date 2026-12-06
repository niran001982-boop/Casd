package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("CardVault", appName)
  }

  @Test
  fun `sports and one piece partners exist in catalog`() {
    val packs = com.example.data.network.GroundedCatalog.PACKS
    val vaults = com.example.data.network.GroundedCatalog.PARTNER_VAULTS
    org.junit.Assert.assertTrue(packs.any { it.category == "One Piece" })
    org.junit.Assert.assertTrue(packs.any { it.category == "Sports" })
    org.junit.Assert.assertTrue(vaults.any { it.contains("Fanatics Collect") })
    org.junit.Assert.assertTrue(vaults.all { it.length <= 60 })
  }
}
