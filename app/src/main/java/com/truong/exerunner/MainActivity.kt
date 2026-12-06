package com.truong.exerunner

import android.app.Activity
import android.os.Bundle
import android.hardware.usb.UsbManager
import android.content.Context
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import android.graphics.Typeface

class MainActivity : Activity() {
    private val blue = Color.rgb(62, 139, 255)
    private val panel = Color.rgb(29, 42, 62)
    private val muted = Color.rgb(170, 185, 207)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(12, 19, 32)
        window.navigationBarColor = Color.rgb(12, 19, 32)
        buildHome()
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(Color.rgb(12, 19, 32))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        content.addView(label("TRUONG EXE RUNNER", 13, blue, true))
        content.addView(label("Windows apps trên Android", 26, Color.WHITE, true).also {
            it.setPadding(0, 12, 0, 5)
        })
        content.addView(label("Môi trường tương thích Windows 10 · 64-bit", 14, muted, false))

        content.addView(section("Môi trường Windows", "Wine / Box64 sẽ được tích hợp ở giai đoạn tiếp theo. Đây chưa phải Windows 10 đầy đủ."))
        content.addView(section("Internet & trình duyệt", "Kết nối Internet Android; phần trình duyệt và Web Serial cần lớp tích hợp riêng."))
        content.addView(section("USB & thiết bị ngoại vi", usbSummary()))
        content.addView(section("Camera", "Dự kiến hỗ trợ camera trước/sau qua Android Camera API và webcam USB chuẩn UVC."))
        content.addView(section("Cập nhật ứng dụng", "Kiểm tra bản phát hành mới từ GitHub Releases sau khi cấu hình repository."))

        val refresh = Button(this).apply {
            text = "Làm mới trạng thái USB"
            setOnClickListener { Toast.makeText(this@MainActivity, usbSummary(), Toast.LENGTH_LONG).show() }
        }
        content.addView(refresh)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }

    private fun section(title: String, detail: String): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            setBackgroundColor(panel)
        }
        val titleView = label(title, 17, Color.WHITE, true)
        val detailView = label(detail, 13, muted, false).apply { setPadding(0, 7, 0, 0) }
        box.addView(titleView)
        box.addView(detailView)
        val lp = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 18, 0, 0)
        box.layoutParams = lp
        return box
    }

    private fun usbSummary(): String {
        val manager = getSystemService(Context.USB_SERVICE) as UsbManager
        val devices = manager.deviceList.values
        return if (devices.isEmpty()) "Chưa phát hiện thiết bị USB đang kết nối."
        else "Đã phát hiện ${devices.size} thiết bị USB: " +
            devices.joinToString { "${it.manufacturerName ?: "USB"} ${it.productName ?: ""}".trim() }
    }
}