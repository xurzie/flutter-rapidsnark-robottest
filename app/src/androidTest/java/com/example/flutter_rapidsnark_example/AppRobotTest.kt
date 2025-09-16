package com.example.flutter_rapidsnark_example

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val PKG = "com.rapidsnark.flutter_rapidsnark_example"
private const val BOOT = 15_000L
private const val SHORT = 800L
private const val PROOF_TIMEOUT = 3 * 60_000L

@RunWith(AndroidJUnit4::class)
class AppRobotTest {

    private lateinit var device: UiDevice

    @Before
    fun setUp() {
        val inst = InstrumentationRegistry.getInstrumentation()
        device = UiDevice.getInstance(inst)
        device.pressHome()

        val pm = inst.targetContext.packageManager
        val launch = pm.getLaunchIntentForPackage(PKG)
            ?: error("No package $PKG")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        inst.targetContext.startActivity(launch)

        require(device.wait(Until.hasObject(By.pkg(PKG).depth(0)), BOOT)) {
            "Window $PKG didn't appear"
        }
    }

    // 1) Circuits -> Run All Rapidsnark
    @Test
    fun importAndRun_Rapidsnark() {
        importTestCircuitsAndOpenConfigs()
        runAllAndWait("Run All Rapidsnark")
    }

    // 2) Circuits -> Run All Gnark
    @Test
    fun importAndRun_Gnark() {
        importTestCircuitsAndOpenConfigs()
        runAllAndWait("Run All Gnark")
    }

    // 3) Circuits -> Run All IMP1
    @Test
    fun importAndRun_Imp1() {
        importTestCircuitsAndOpenConfigs()
        runAllAndWait("Run All IMP1")
    }

    // 4) Circuits -> Run All Rapidsnark -> Run All Gnark -> Run All IMP1
    @Test
    fun importAndRunAll_fast() {
        importTestCircuitsAndOpenConfigs()
        runAllAndWait("Run All Rapidsnark")
        runAllAndWait("Run All Gnark")
        runAllAndWait("Run All IMP1")
    }

    // ---------- HELPERS ----------

    /** Download test servers and return to the Configurations tab. */
    private fun importTestCircuitsAndOpenConfigs() {
        mustTap("Import Circuits"); settle()

        mustTap("Import Test Circuits"); settle(300)

        if (waitTapIfVisible("Configurations", overallMs = 2_000)) {
            settle(); return
        }

        waitForImportToFinish(maxMs = 12 * 60_000)

        if (!tapAny("Configurations")) {
            tapAny("Close", "Закрыть", "Done", "OK", "Got it", "Готово")
            mustTap("Configurations")
        }
        settle()
    }

    // ---------- CLICK/WAIT UTILITIES ----------

    private fun mustTap(label: String) {
        if (tapFast(label)) return
        if (scrollAndTap(label)) return
        dumpAndFail("\"$label\" not found.")
    }

    /** Quick click: exact text -> contains -> content-desc (case-intensive). */
    private fun tapFast(label: String, t: Long = SHORT): Boolean {
        val variants = sequenceOf(
            label, label.lowercase(), label.uppercase(),
            label.replaceFirstChar { it.uppercase() }
        )
        for (v in variants) {
            device.findObject(By.pkg(PKG).text(v))?.let { it.click(); return true }
            device.wait(Until.findObject(By.pkg(PKG).textContains(v)), t)?.let { it.click(); return true }
            device.wait(Until.findObject(By.pkg(PKG).descContains(v)), t)?.let { it.click(); return true }
        }
        return false
    }

    private fun scrollAndTap(label: String, swipes: Int = 6): Boolean {
        val s = UiScrollable(UiSelector().scrollable(true)).apply { setAsVerticalList() }
        repeat(swipes) {
            if (tapFast(label, t = 500)) return true
            try { s.scrollForward() } catch (_: Throwable) {}
        }
        return false
    }

    /** Soft click on any of the text options. Returns true if successful. */
    private fun tapAny(vararg labels: String): Boolean {
        for (l in labels) {
            if (tapFast(l)) return true
            if (scrollAndTap(l)) return true
        }
        return false
    }

    private fun settle(ms: Long = 200) { try { Thread.sleep(ms) } catch (_: Throwable) {} }

    private fun dumpAndFail(msg: String): Nothing {
        try { device.executeShellCommand("uiautomator dump /sdcard/window_dump.xml") } catch (_: Throwable) {}
        throw IllegalStateException("$msg. Dump: /sdcard/window_dump.xml")
    }

    /** Click Run All <label>, wait for the Close button and click it. */
    private fun runAllAndWait(runLabel: String) {
        mustTap(runLabel)
        settle(300)

        if (!waitAppearAny(arrayOf("Close", "Закрыть", "Done", "OK"), overallMs = PROOF_TIMEOUT)) {
            dumpAndFail("Didn't wait for the Close button after \"$runLabel\" for ${(PROOF_TIMEOUT/60000)} min")
        }
        if (!tapAny("Close", "Закрыть", "Done", "OK")) {
            dumpAndFail("The Close button appeared, but the click failed.")
        }
        settle(300)

        try { device.executeShellCommand("screencap -p /sdcard/after_${runLabel.replace(' ','_')}.png") } catch (_: Throwable) {}
    }

    /** Quickly wait for any text/desc from the list to appear. */
    private fun waitAppearAny(labels: Array<String>, overallMs: Long, pollMs: Long = 800L): Boolean {
        val deadline = System.currentTimeMillis() + overallMs
        while (System.currentTimeMillis() < deadline) {
            for (raw in labels) if (existsFast(raw)) return true
            try { Thread.sleep(pollMs) } catch (_: Throwable) {}
        }
        return false
    }

    /** Easy check for text/contains/descContains in our package. */
    private fun existsFast(label: String): Boolean {
        val v = listOf(
            label, label.lowercase(), label.uppercase(),
            label.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.lowercase() }
        )
        for (t in v) {
            if (device.findObject(By.pkg(PKG).text(t)) != null) return true
            if (device.findObject(By.pkg(PKG).textContains(t)) != null) return true
            if (device.findObject(By.pkg(PKG).descContains(t)) != null) return true
        }
        return false
    }

    private fun waitTapIfVisible(label: String, overallMs: Long, pollMs: Long = 250): Boolean {
        val deadline = System.currentTimeMillis() + overallMs
        while (System.currentTimeMillis() < deadline) {
            if (existsFast(label)) {
                tapFast(label); return true
            }
            try { Thread.sleep(pollMs) } catch (_: Throwable) {}
        }
        return false
    }

    private fun waitForImportToFinish(maxMs: Long) {
        val deadline = System.currentTimeMillis() + maxMs
        val okButtons = arrayOf("Close", "Закрыть", "Done", "OK", "Got it", "Готово")

        while (System.currentTimeMillis() < deadline) {
            if (tapAny(*okButtons)) return

            if (existsFast("Configurations")) {
                if (tapFast("Configurations")) return
            }

            try { Thread.sleep(1_000) } catch (_: Throwable) {}
        }

        tapAny(*okButtons)
    }
}
