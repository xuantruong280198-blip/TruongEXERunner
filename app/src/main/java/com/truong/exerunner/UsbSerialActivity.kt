package com.truong.exerunner

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.view.ViewGroup
import android.widget.*
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import com.hoho.android.usbserial.util.SerialInputOutputManager
import java.util.concurrent.Executors

class UsbSerialActivity : Activity(), SerialInputOutputManager.Listener {
    private lateinit var manager: UsbManager
    private lateinit var devicesSpinner: Spinner
    private lateinit var baudSpinner: Spinner
    private lateinit var output: TextView
    private lateinit var sendInput: EditText
    private var drivers = emptyList<com.hoho.android.usbserial.driver.UsbSerialDriver>()
    private var port: UsbSerialPort? = null
    private var ioManager: SerialInputOutputManager? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val actionUsbPermission = "com.truong.exerunner.USB_PERMISSION"

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != actionUsbPermission) return
            val device = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(android.hardware.usb.UsbManager.EXTRA_DEVICE, android.hardware.usb.UsbDevice::class.java) else @Suppress("DEPRECATION") intent.getParcelableExtra(android.hardware.usb.UsbManager.EXTRA_DEVICE) as? android.hardware.usb.UsbDevice
            if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) && device != null) {
                connectDevice(device.deviceId)
            } else append("Quyền USB bị từ chối.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(Context.USB_SERVICE) as UsbManager
        val filter = IntentFilter(actionUsbPermission)
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(permissionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(permissionReceiver, filter)
        }
        buildUi()
        refreshDevices()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 24, 22, 18)
            setBackgroundColor(Color.rgb(10, 16, 29))
        }
        root.addView(TextView(this).apply {
            text = "USB SERIAL TERMINAL"
            textSize = 20f
            setTextColor(Color.WHITE)
        })
        devicesSpinner = Spinner(this)
        root.addView(devicesSpinner)
        baudSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@UsbSerialActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("9600", "19200", "38400", "57600", "115200", "230400"))
            setSelection(4)
        }
        root.addView(baudSpinner)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(Button(this).apply { text = "Quét USB"; setOnClickListener { refreshDevices() } }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Button(this).apply { text = "Kết nối"; setOnClickListener { requestConnect() } }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Button(this).apply { text = "Ngắt"; setOnClickListener { disconnect() } }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(row)
        output = TextView(this).apply {
            text = "Chưa kết nối. Cắm USB OTG rồi nhấn Quét USB."
            textSize = 13f
            setTextColor(Color.rgb(210, 225, 245))
            setPadding(12, 12, 12, 12)
        }
        val logScroll = ScrollView(this).apply { addView(output) }
        root.addView(logScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        sendInput = EditText(this).apply { hint = "Dữ liệu gửi (UTF-8)"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) }
        root.addView(sendInput)
        root.addView(Button(this).apply {
            text = "Gửi dữ liệu"
            setOnClickListener {
                val bytes = sendInput.text.toString().toByteArray(Charsets.UTF_8)
                try { port?.write(bytes, 1000); append(">> " + sendInput.text) }
                catch (e: Exception) { append("Lỗi gửi: ${e.message}") }
            }
        })
        setContentView(root)
    }

    private fun refreshDevices() {
        drivers = UsbSerialProber.getDefaultProber().findAllDrivers(manager)
        val labels = drivers.map { driver ->
            val d = driver.device
            "${d.productName ?: "USB Serial"}  VID:${d.vendorId.toString(16)} PID:${d.productId.toString(16)}"
        }
        devicesSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            if (labels.isEmpty()) listOf("Không tìm thấy USB Serial tương thích") else labels)
        append(if (drivers.isEmpty()) "Không thấy bộ chuyển đổi serial được hỗ trợ." else "Tìm thấy ${drivers.size} thiết bị serial.")
    }

    private fun requestConnect() {
        val driver = drivers.getOrNull(devicesSpinner.selectedItemPosition)
        if (driver == null) { append("Chưa có thiết bị serial."); return }
        if (manager.hasPermission(driver.device)) connectDevice(driver.device.deviceId)
        else {
            val intent = PendingIntent.getBroadcast(this, 0, Intent(actionUsbPermission).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            manager.requestPermission(driver.device, intent)
        }
    }

    private fun connectDevice(deviceId: Int) {
        disconnect()
        val driver = drivers.firstOrNull { it.device.deviceId == deviceId } ?: return
        try {
            val connection = manager.openDevice(driver.device) ?: throw IllegalStateException("Android không mở được thiết bị USB")
            val selectedPort = driver.ports.firstOrNull() ?: throw IllegalStateException("Thiết bị không có cổng serial")
            selectedPort.open(connection)
            selectedPort.setParameters(baudSpinner.selectedItem.toString().toInt(), 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
            port = selectedPort
            ioManager = SerialInputOutputManager(selectedPort, this)
            executor.submit(ioManager)
            append("Đã kết nối: ${driver.device.productName ?: driver.device.deviceName} @ ${baudSpinner.selectedItem} baud")
        } catch (e: Exception) { append("Kết nối thất bại: ${e.message}") }
    }

    private fun disconnect() {
        try { ioManager?.stop() } catch (_: Exception) {}
        ioManager = null
        try { port?.close() } catch (_: Exception) {}
        port = null
        append("Đã ngắt kết nối.")
    }

    override fun onNewData(data: ByteArray) {
        val text = String(data, Charsets.UTF_8)
        runOnUiThread { append(text) }
    }

    override fun onRunError(e: Exception) { runOnUiThread { append("Serial error: ${e.message}") } }
    private fun append(value: String) { runOnUiThread { output.append("\n" + value) } }

    override fun onDestroy() {
        disconnect()
        try { unregisterReceiver(permissionReceiver) } catch (_: Exception) {}
        executor.shutdownNow()
        super.onDestroy()
    }
}
