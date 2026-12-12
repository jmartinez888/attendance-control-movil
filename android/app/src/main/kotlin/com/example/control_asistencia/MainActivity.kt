package com.example.control_asistencia

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import java.io.File

private const val QR_SHARE_CHANNEL = "pe.gob.iiap.attendance/qr_share"

class MainActivity : FlutterFragmentActivity() {
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, QR_SHARE_CHANNEL)
            .setMethodCallHandler { call, result ->
                if (call.method != "shareQrImage") {
                    result.notImplemented()
                    return@setMethodCallHandler
                }

                val imageBytes = call.argument<ByteArray>("image")
                if (imageBytes == null || imageBytes.isEmpty()) {
                    result.error("INVALID_IMAGE", "La imagen QR está vacía.", null)
                    return@setMethodCallHandler
                }

                try {
                    val shareDirectory = File(cacheDir, "qr_share").apply { mkdirs() }
                    val fileName = call.argument<String>("fileName")
                        ?.replace(Regex("[^A-Za-z0-9_.-]"), "_")
                        ?: "asistencia_qr.png"
                    val imageFile = File(shareDirectory, "${System.currentTimeMillis()}_$fileName")
                    imageFile.writeBytes(imageBytes)

                    val imageUri: Uri = FileProvider.getUriForFile(
                        this,
                        "${applicationContext.packageName}.fileprovider",
                        imageFile,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, imageUri)
                        putExtra(Intent.EXTRA_TEXT, call.argument<String>("text") ?: "")
                        clipData = android.content.ClipData.newUri(contentResolver, "Código QR", imageUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Compartir código QR"))
                    result.success(null)
                } catch (error: Exception) {
                    result.error("SHARE_FAILED", error.message, null)
                }
            }
    }
}
