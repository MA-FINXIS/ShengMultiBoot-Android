package org.unixnu.sheng.multiboot

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("sheng_multiboot_prefs", Context.MODE_PRIVATE)
    }

    private lateinit var macosPill: TextView
    private lateinit var menuPill: TextView
    private lateinit var fastbootPill: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Seed safe defaults on first launch (macOS direct hook stays empty until configured).
        if (!prefs.contains(KEY_MENU_CMD)) {
            prefs.edit()
                .putString(KEY_MACOS_CMD, "")
                .putString(KEY_MENU_CMD, "reboot")
                .putString(KEY_FASTBOOT_CMD, "reboot bootloader")
                .apply()
        }

        setContentView(buildUI())
        refreshPills()
    }

    private fun buildUI(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#EDF5FF"), Color.parseColor("#F5F7FC"))
            )
        }

        // Centered purple XNU badge
        val badge = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val size = dp(84)
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                bottomMargin = dp(16)
            }
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#3D247A"), Color.parseColor("#7038B8"))
            ).apply {
                cornerRadius = dp(22).toFloat()
            }
            elevation = dp(8).toFloat()
        }
        badge.addView(TextView(this).apply {
            text = "↻"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
        })
        badge.addView(TextView(this).apply {
            text = "XNU"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
        })
        root.addView(badge)

        // Title & subtitle
        root.addView(TextView(this).apply {
            text = "Sheng Multi Boot"
            textSize = 26f
            setTextColor(Color.parseColor("#1A1F29"))
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Running HyperOS. Choose where to restart."
            textSize = 14f
            setTextColor(Color.parseColor("#5B6576"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
                bottomMargin = dp(22)
            }
        })

        // 3 touch cards row
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                dp(680),
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val (macosCard, mPill) = createCard(
            symbol = "⌘",
            title = "macOS",
            subtitle = "Restart into UniXNU macOS",
            accentHex = "#2985F5",
            tintHex = "#E8F2FF"
        ) {
            handleTarget("macOS", KEY_MACOS_CMD)
        }
        macosPill = mPill

        val (menuCard, muPill) = createCard(
            symbol = "⊞",
            title = "Boot Menu",
            subtitle = "Restart to dual-boot menu",
            accentHex = "#734CE0",
            tintHex = "#F1ECFF"
        ) {
            handleTarget("Boot Menu", KEY_MENU_CMD)
        }
        menuPill = muPill

        val (fastbootCard, fbPill) = createCard(
            symbol = "⚡",
            title = "Fastboot",
            subtitle = "Restart into Fastboot",
            accentHex = "#E66E29",
            tintHex = "#FFF1E8"
        ) {
            handleTarget("Fastboot", KEY_FASTBOOT_CMD)
        }
        fastbootPill = fbPill

        row.addView(macosCard)
        row.addView(menuCard)
        row.addView(fastbootCard)
        root.addView(row)

        // Footer controls
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18)
            }
        }

        val configBtn = Button(this).apply {
            text = "Configure Hooks"
            isAllCaps = false
            setTextColor(Color.parseColor("#2962FF"))
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { showConfigDialog() }
        }
        footer.addView(configBtn)

        footer.addView(TextView(this).apply {
            text = "  ·  Xiaomi Pad 6S Pro (sheng)"
            textSize = 12f
            setTextColor(Color.parseColor("#8A94A6"))
        })

        root.addView(footer)
        return root
    }

    private fun createCard(
        symbol: String,
        title: String,
        subtitle: String,
        accentHex: String,
        tintHex: String,
        onClick: () -> Unit
    ): Pair<LinearLayout, TextView> {
        val accent = Color.parseColor(accentHex)
        val tint = Color.parseColor(tintHex)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(18), dp(14), dp(16))
            layoutParams = LinearLayout.LayoutParams(0, dp(192), 1f).apply {
                setMargins(dp(8), 0, dp(8), 0)
            }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6FFFFFF"))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.parseColor("#1A000000"))
            }
            isClickable = true
            isFocusable = true
            elevation = dp(2).toFloat()
            setOnClickListener { onClick() }
        }

        val iconBox = TextView(this).apply {
            text = symbol
            textSize = 28f
            setTextColor(accent)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58)).apply {
                bottomMargin = dp(12)
            }
            background = GradientDrawable().apply {
                setColor(tint)
                cornerRadius = dp(16).toFloat()
            }
        }
        card.addView(iconBox)

        card.addView(TextView(this).apply {
            text = title
            textSize = 17f
            setTextColor(Color.parseColor("#1A1F29"))
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        })

        card.addView(TextView(this).apply {
            text = subtitle
            textSize = 12f
            setTextColor(Color.parseColor("#667085"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(4)
                bottomMargin = dp(10)
            }
        })

        val pill = TextView(this).apply {
            textSize = 11f
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        card.addView(pill)

        return Pair(card, pill)
    }

    private fun refreshPills() {
        updatePill(macosPill, getCommand(KEY_MACOS_CMD).isNotEmpty())
        updatePill(menuPill, getCommand(KEY_MENU_CMD).isNotEmpty())
        updatePill(fastbootPill, getCommand(KEY_FASTBOOT_CMD).isNotEmpty())
    }

    private fun updatePill(pill: TextView, ready: Boolean) {
        if (ready) {
            pill.text = "Ready"
            pill.setTextColor(Color.parseColor("#15803D"))
            pill.background = GradientDrawable().apply {
                setColor(Color.parseColor("#DCFCE7"))
                cornerRadius = dp(999).toFloat()
            }
        } else {
            pill.text = "Hook needed"
            pill.setTextColor(Color.parseColor("#C2410C"))
            pill.background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFEDD5"))
                cornerRadius = dp(999).toFloat()
            }
        }
    }

    private fun getCommand(key: String): String =
        (prefs.getString(key, "") ?: "").trim()

    private fun handleTarget(label: String, key: String) {
        val cmd = getCommand(key)
        if (cmd.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Hook needed for $label")
                .setMessage(
                    "No direct ONCE_MACOS bootflag command is configured yet.\n\n" +
                    "Tap Configure Hooks to enter your root command (from firmware/selector/bootflag.h), " +
                    "or use Boot Menu to restart into the 10-second selector."
                )
                .setPositiveButton("Configure Hooks") { _, _ -> showConfigDialog() }
                .setNegativeButton("Close", null)
                .show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Restart into $label?")
            .setMessage("Save any open work first. Requires root (Magisk / KernelSU / APatch).")
            .setPositiveButton("Restart to $label") { _, _ -> runRootCommand(label, cmd) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun runRootCommand(label: String, cmd: String) {
        Toast.makeText(this, "Requesting root to restart into $label…", Toast.LENGTH_SHORT).show()
        thread {
            try {
                val proc = ProcessBuilder("su", "-c", cmd)
                    .redirectErrorStream(true)
                    .start()
                val out = BufferedReader(InputStreamReader(proc.inputStream)).readText().trim()
                val code = proc.waitFor()
                if (code != 0) {
                    runOnUiThread {
                        AlertDialog.Builder(this)
                            .setTitle("Could not restart to $label")
                            .setMessage(
                                if (out.isNotEmpty()) out
                                else "Root command exited with code $code. Make sure root access is granted in Magisk / KernelSU / APatch."
                            )
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    AlertDialog.Builder(this)
                        .setTitle("Root required")
                        .setMessage("Could not run su: ${e.message ?: "unknown error"}")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }

    private fun showConfigDialog() {
        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }

        val macosInput = addLabeledInput(
            container,
            "macOS root command (set ONCE_MACOS + reboot):",
            getCommand(KEY_MACOS_CMD)
        )
        val menuInput = addLabeledInput(
            container,
            "Boot Menu root command:",
            getCommand(KEY_MENU_CMD)
        )
        val fastbootInput = addLabeledInput(
            container,
            "Fastboot root command:",
            getCommand(KEY_FASTBOOT_CMD)
        )

        scroll.addView(container)

        AlertDialog.Builder(this)
            .setTitle("Configure Reboot Hooks")
            .setView(scroll)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit()
                    .putString(KEY_MACOS_CMD, macosInput.text.toString().trim())
                    .putString(KEY_MENU_CMD, menuInput.text.toString().trim())
                    .putString(KEY_FASTBOOT_CMD, fastbootInput.text.toString().trim())
                    .apply()
                refreshPills()
                Toast.makeText(this, "Saved hooks", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addLabeledInput(parent: LinearLayout, label: String, value: String): EditText {
        parent.addView(TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(Color.parseColor("#344054"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
                bottomMargin = dp(4)
            }
        })
        return EditText(this).apply {
            setText(value)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            textSize = 13f
            parent.addView(this)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val KEY_MACOS_CMD = "macos_cmd"
        private const val KEY_MENU_CMD = "menu_cmd"
        private const val KEY_FASTBOOT_CMD = "fastboot_cmd"
    }
}
