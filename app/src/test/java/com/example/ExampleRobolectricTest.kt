package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.SharedPrefsAdminAccessStore
import com.example.ui.components.AppLogoCache
import com.example.ui.components.LauncherIconManager
import com.example.ui.components.LauncherIconPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    assertEquals("FUTSALHG", appName)
  }

  @Test
  fun `admin access store locks and unlocks with salted pin per user`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val adminStore = SharedPrefsAdminAccessStore(context, "admin_uid_1")
    val otherStore = SharedPrefsAdminAccessStore(context, "admin_uid_2")

    assertFalse(adminStore.hasPin())
    assertFalse(adminStore.isLocked())

    adminStore.savePin("2026")
    adminStore.setLocked(true)

    assertTrue(adminStore.hasPin())
    assertTrue(adminStore.isLocked())
    assertFalse(adminStore.verifyPin("0000"))
    assertTrue(adminStore.verifyPin("2026"))
    assertFalse(otherStore.hasPin())

    adminStore.setLocked(false)
    assertFalse(adminStore.isLocked())

    adminStore.clearPin()
    assertFalse(adminStore.hasPin())
  }

  @Test
  fun `launcher icon preset defaults to official emerald and persists selection`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals(LauncherIconPreset.DEFAULT, LauncherIconManager.getCurrentPreset(context))

    AppLogoCache.saveIconPreset(context, LauncherIconPreset.BLUE.id)
    assertEquals(LauncherIconPreset.BLUE.id, AppLogoCache.loadIconPreset(context))
    assertEquals(LauncherIconPreset.BLUE, LauncherIconPreset.fromId(AppLogoCache.loadIconPreset(context)))
  }

  @Test
  fun `custom launcher shortcut builds adaptive bitmap with safe zone and stable id`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val source = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
    val safeRect = LauncherIconManager.calculateAdaptiveSafeRect(120, 80)
    assertTrue(safeRect.left >= 34f)
    assertTrue(safeRect.right <= 182f)
    assertTrue(safeRect.top > 34f)
    assertTrue(safeRect.bottom < 182f)

    val adaptive = LauncherIconManager.createAdaptiveShortcutBitmap(source, Color.WHITE)
    assertEquals(216, adaptive.width)
    assertEquals(216, adaptive.height)

    val shortcut = LauncherIconManager.buildCustomLauncherShortcut(
      context = context,
      logoBase64 = "",
      preset = LauncherIconPreset.GOLD
    )
    assertNotNull(shortcut)
    assertEquals(LauncherIconManager.CUSTOM_SHORTCUT_ID, shortcut?.id)
    assertEquals("FUTSALHG", shortcut?.shortLabel?.toString())
  }

  @Test
  fun `app display name persists in cache and updates custom launcher shortcut label`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("FUTSALHG", AppLogoCache.loadAppName(context))

    AppLogoCache.saveAppName(context, "Copa Barrio Norte")
    assertEquals("Copa Barrio Norte", AppLogoCache.loadAppName(context))

    val renamedShortcut = LauncherIconManager.buildCustomLauncherShortcut(
      context = context,
      logoBase64 = "",
      preset = LauncherIconPreset.DEFAULT,
      appName = "Copa Barrio Norte"
    )
    assertNotNull(renamedShortcut)
    assertEquals("Copa Barrio Norte", renamedShortcut?.shortLabel?.toString())
    assertEquals("Copa Barrio Norte", renamedShortcut?.longLabel?.toString())
  }
}
