package com.truong.exerunner

import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Environment
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.net.Uri
import android.os.AsyncTask
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.io.File
import java.io.FileOutputStream

class MainActivity : Activity() {
    private val bg = Color.rgb(10, 16, 29)
    private val card = Color.rgb(22, 32, 51)
    private val accent = Color.rgb(86, 156, 255)
    private val muted = Color.rgb(157, 174, 199)
    private lateinit var exeStatus: TextView
    private lateinit var usbStatus: TextView
    private lateinit var networkStatus: TextView
    private lateinit var exeButton: Button
    private var importedExe: File? = null
    private var updateDownloadId: Long = -1L
    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -2L) != updateDownloadId) return
            val uri = (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).getUriForDownloadedFile(updateDownloadId)
            if (uri == null) { Toast.makeText(this@MainActivity, "Tải APK cập nhật thất bại", Toast.LENGTH_LONG).show(); return }
            if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                Toast.makeText(this@MainActivity, "Cho phép cài ứng dụng từ nguồn này rồi mở lại tệp APK trong Download.", Toast.LENGTH_LONG).show()
                return
            }
            val install = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(install)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildHome()
        refreshStatus()
        registerReceiver(updateReceiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
    }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22), dp(24), dp(22), dp(18))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        content.addView(text("TRUONG  /  EXE RUNNER", 12, accent, true))
        content.addView(text("Windows apps.\nTrên Android.", 30, Color.WHITE, true).apply {
            setPadding(0, dp(12), 0, dp(8))
        })
        content.addView(text("Xiaomi Pad 6  •  ARM64  •  Windows 10 compatibility profile", 12, muted, false))
        content.addView(space(20))

        val runCard = card()
        runCard.addView(text("CHẠY ỨNG DỤNG", 12, accent, true))
        runCard.addView(text("Chọn tệp .EXE từ bộ nhớ máy hoặc USB.", 16, Color.WHITE, true).apply {
            setPadding(0, dp(8), 0, dp(5))
        })
        runCard.addView(text("EXE được sao chép vào Download/TruongEXERunner để mở bằng môi trường Wine/Box64 đã tích hợp.", 13, muted, false))
        exeStatus = text("Chưa chọn tệp EXE", 13, Color.WHITE, false).apply { setPadding(0, dp(12), 0, dp(8)) }
        runCard.addView(exeStatus)
        exeButton = Button(this).apply {
            text = "＋  Chọn tệp EXE"
            isAllCaps = false
            setOnClickListener { chooseExe() }
        }
        runCard.addView(exeButton, matchWrap())
        content.addView(runCard)

        val runtimeCard = card()
        runtimeCard.addView(text("WINDOWS RUNTIME • WINE + BOX64", 12, accent, true))
        runtimeCard.addView(text("Mở môi trường chạy ứng dụng Windows tích hợp trong Truong EXE Runner.", 14, Color.WHITE, false).apply { setPadding(0, dp(8), 0, dp(10)) })
        runtimeCard.addView(Button(this).apply {
            text = "Mở môi trường Windows"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@MainActivity, com.winlator.MainActivity::class.java)) }
        }, matchWrap())
        content.addView(runtimeCard)

        content.addView(sectionCard("MÔI TRƯỜNG WINDOWS",
            "Mục tiêu: Wine + Box64/Box86 trên ARM64. Hồ sơ tương thích đặt Windows 10 64-bit; đây không phải hệ điều hành Windows đầy đủ."))
        val deviceCard = card()
        deviceCard.addView(text("THIẾT BỊ & KẾT NỐI", 12, accent, true))
        usbStatus = text("Đang kiểm tra USB…", 14, Color.WHITE, false).apply { setPadding(0, dp(10), 0, dp(8)) }
        networkStatus = text("Đang kiểm tra Internet…", 14, Color.WHITE, false)
        deviceCard.addView(usbStatus)
        deviceCard.addView(networkStatus)
        val refresh = Button(this).apply {
            text = "Làm mới trạng thái"
            isAllCaps = false
            setOnClickListener { refreshStatus() }
        }
        deviceCard.addView(refresh, matchWrap())
        content.addView(deviceCard)

        val browserCard = card()
        browserCard.addView(text("TRÌNH DUYỆT TÍCH HỢP", 12, accent, true))
        browserCard.addView(text("Mở website và sử dụng Internet ngay trong EXE Runner.", 14, Color.WHITE, false).apply { setPadding(0, dp(8), 0, dp(10)) })
        val browserButton = Button(this).apply {
            text = "Mở trình duyệt"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@MainActivity, BrowserActivity::class.java)) }
        }
        browserCard.addView(browserButton, matchWrap())
        content.addView(browserCard)

        val serialCard = card()
        serialCard.addView(text("USB SERIAL TERMINAL", 12, accent, true))
        serialCard.addView(text("Kết nối thiết bị CDC, FTDI, CP210x và CH340/CH341 qua USB OTG.", 14, Color.WHITE, false).apply { setPadding(0, dp(8), 0, dp(10)) })
        val serialButton = Button(this).apply {
            text = "Mở USB Serial"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@MainActivity, UsbSerialActivity::class.java)) }
        }
        serialCard.addView(serialButton, matchWrap())
        content.addView(serialCard)
        content.addView(sectionCard("WEB SERIAL", "WebView Android chưa cung cấp navigator.serial. Bản này bổ sung terminal USB Serial riêng trong ứng dụng; kết nối Web Serial trực tiếp từ website sẽ cần cầu nối JavaScript riêng."))
        content.addView(sectionCard("CAMERA",
            "Chưa tích hợp. Kế hoạch gồm camera trước/sau Android và webcam USB chuẩn UVC; không phải mọi camera USB đều tương thích."))
        val updateCard = card()
        updateCard.addView(text("CẬP NHẬT ỨNG DỤNG", 12, accent, true))
        updateCard.addView(text("Kiểm tra GitHub Releases, tải APK mới và chuyển Android sang màn hình xác nhận cài đặt.", 14, Color.WHITE, false).apply { setPadding(0, dp(8), 0, dp(10)) })
        updateCard.addView(Button(this).apply { text = "Kiểm tra cập nhật"; isAllCaps = false; setOnClickListener { checkForUpdate() } }, matchWrap())
        content.addView(updateCard)

        content.addView(text("BUILD 0.5.1  •  WINLATOR RUNTIME INTEGRATION", 11, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, dp(8))
        })
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun checkForUpdate() {
        Toast.makeText(this, "Đang kiểm tra bản phát hành…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val conn = (URL("https://api.github.com/repos/xuantruong280198-blip/TruongEXERunner/releases/latest").openConnection() as HttpURLConnection)
                conn.connectTimeout = 12000; conn.readTimeout = 12000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "TruongEXERunner-Android")
                if (conn.responseCode != 200) throw IllegalStateException("GitHub chưa có Release chính thức (HTTP ${conn.responseCode})")
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name", "")
                val assets = json.optJSONArray("assets") ?: throw IllegalStateException("Release chưa có APK đính kèm")
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", true)) { apkUrl = a.optString("browser_download_url"); break }
                }
                if (apkUrl.isNullOrBlank()) throw IllegalStateException("Release chưa đính kèm tệp APK")
                runOnUiThread {
                    val req = DownloadManager.Request(Uri.parse(apkUrl)).setTitle("Truong EXE Runner $tag")
                        .setDescription("Đang tải bản cập nhật")
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "TruongEXERunner-$tag.apk")
                    updateDownloadId = (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                    Toast.makeText(this, "Đã tìm thấy $tag. Bắt đầu tải APK.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) { runOnUiThread { Toast.makeText(this, "Cập nhật: ${e.message}", Toast.LENGTH_LONG).show() } }
        }.start()
    }

    override fun onDestroy() {
        try { unregisterReceiver(updateReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    private fun chooseExe() {
        if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE), STORAGE_PERMISSION)
            return
        }
        openExePicker()
    }

    private fun openExePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/vnd.microsoft.portable-executable",
                "application/x-msdownload",
                "application/octet-stream"
            ))
        }
        startActivityForResult(intent, PICK_EXE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == STORAGE_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) openExePicker()
            else Toast.makeText(this, "Cần quyền lưu EXE vào thư mục Download để Winlator truy cập được.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Legacy activity result used to keep the starter free of extra dependencies")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != PICK_EXE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val name = displayName(uri) ?: "selected.exe"
            if (!name.lowercase().endsWith(".exe")) {
                Toast.makeText(this, "Hãy chọn tệp có đuôi .exe", Toast.LENGTH_LONG).show()
                return
            }
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val dir = File(downloads, "TruongEXERunner").apply { mkdirs() }
            val target = File(dir, name)
            contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Không đọc được tệp đã chọn" }
                FileOutputStream(target).use { output -> input.copyTo(output) }
            }
            importedExe = target
            exeStatus.text = "Đã chép vào: Download/TruongEXERunner/${target.name}\nDung lượng: ${target.length() / 1024} KB\nMở môi trường Windows, chọn container rồi duyệt tới thư mục Download để chạy."
            exeButton.text = "Mở môi trường Windows"
            exeButton.setOnClickListener { startActivity(Intent(this@MainActivity, com.winlator.MainActivity::class.java)) }
            Toast.makeText(this, "Đã nhập tệp EXE vào ứng dụng", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Không nhập được tệp: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun displayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null && cursor.moveToFirst()) cursor.getString(0) else uri.lastPathSegment
        } finally { cursor?.close() }
    }

    private fun refreshStatus() {
        val manager = getSystemService(Context.USB_SERVICE) as UsbManager
        val devices = manager.deviceList.values
        usbStatus.text = if (devices.isEmpty()) "USB: Chưa phát hiện thiết bị nào."
        else "USB: ${devices.size} thiết bị — " + devices.joinToString { it.productName ?: it.deviceName }
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        networkStatus.text = if (online) "Internet: Đã kết nối" else "Internet: Chưa có kết nối xác thực"
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(17), dp(18), dp(17))
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(card)
            cornerRadius = dp(18).toFloat()
        }
        val lp = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(14)
        layoutParams = lp
    }

    private fun sectionCard(title: String, detail: String): View = card().apply {
        addView(text(title, 12, accent, true))
        addView(text(detail, 14, Color.WHITE, false).apply { setPadding(0, dp(8), 0, 0) })
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun space(height: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(height)) }
    private fun matchWrap() = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val PICK_EXE = 4102
        private const val STORAGE_PERMISSION = 4103
    }
}
