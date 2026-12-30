package org.unixnu.sheng.multiboot

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.DataOutputStream
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#141721"), Color.parseColor("#1F2433"))
            )
        }

        // Center: primary macOS button
        val centerCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#14FFFFFF"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.parseColor("#29FFFFFF"))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { confirmAndReboot(macOS = true) }
        }

        val macIcon = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val macLabel = TextView(this).apply {
            text = "macOS"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
        }

        centerCard.addView(macIcon, LinearLayout.LayoutParams(dp(56), dp(56)).apply {
            bottomMargin = dp(10)
        })
        centerCard.addView(macLabel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        root.addView(centerCard, FrameLayout.LayoutParams(dp(190), dp(156), Gravity.CENTER))

        // Lower-right corner: very small Fastboot icon button
        val fastbootBtn = ImageButton(this).apply {
            setImageResource(android.R.drawable.ic_menu_manage)
            setColorFilter(Color.parseColor("#A6FFFFFF"))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#14FFFFFF"))
            }
            contentDescription = "Reboot to Fastboot"
            setPadding(dp(7), dp(7), dp(7), dp(7))
            setOnClickListener { confirmAndReboot(macOS = false) }
        }

        root.addView(
            fastbootBtn,
            FrameLayout.LayoutParams(dp(36), dp(36), Gravity.BOTTOM or Gravity.END).apply {
                rightMargin = dp(18)
                bottomMargin = dp(16)
            }
        )

        setContentView(root)
    }

    private fun confirmAndReboot(macOS: Boolean) {
        val title = if (macOS) "Reboot to macOS?" else "Reboot to Fastboot?"
        val msg = if (macOS) {
            "Sets active slot to a (boot_a) and reboots into macOS. Requires root (Magisk/KernelSU)."
        } else {
            "Reboots directly into Fastboot mode. Requires root (Magisk/KernelSU)."
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(msg)
            .setPositiveButton("Reboot") { _, _ ->
                if (macOS) {
                    runRoot("if command -v bootctl >/dev/null 2>&1; then bootctl set-active-boot-slot 0; fi; setprop persist.sys.boot_slot a; reboot")
                } else {
                    runRoot("reboot bootloader")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun runRoot(cmd: String) {
        executor.execute {
            try {
                val proc = Runtime.getRuntime().exec("su")
                DataOutputStream(proc.outputStream).use { out ->
                    out.writeBytes("$cmd\n")
                    out.writeBytes("exit\n")
                    out.flush()
                }
                val code = proc.waitFor()
                if (code != 0) {
                    runOnUiThread {
                        Toast.makeText(this, "Root command failed (exit $code)", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Root required: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun dp(v: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
}
