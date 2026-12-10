package com.yoelito.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    companion object {
        const val START_URL = "https://perchance.org/e3jxl333ux"
        const val FILE_REQ = 1001
    }

    private lateinit var web: WebView
    private var fileCb: ValueCallback<Array<Uri>>? = null
    private var pendingPermReq: PermissionRequest? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        web = findViewById(R.id.web)
        askBasics()

        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.allowFileAccess = true
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.cacheMode = WebSettings.LOAD_DEFAULT
        // Sin red: sirve la última versión cacheada (modo Local del generador).
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val net = cm.activeNetworkInfo
        if (net == null || !net.isConnected) {
            s.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
            toast("Sin internet: abriendo versión guardada (modo Local)")
        }

        web.addJavascriptInterface(BlobSaver(this), "AndroidBlob")
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = false
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(req: PermissionRequest) {
                runOnUiThread {
                    val need = mutableListOf<String>()
                    if (req.resources.any { it.contains("AUDIO", ignoreCase = true) } && !granted(Manifest.permission.RECORD_AUDIO)) need += Manifest.permission.RECORD_AUDIO
                    if (req.resources.any { it.contains("VIDEO", ignoreCase = true) } && !granted(Manifest.permission.CAMERA)) need += Manifest.permission.CAMERA
                    if (need.isEmpty()) req.grant(req.resources)
                    else { pendingPermReq = req; ActivityCompat.requestPermissions(this@MainActivity, need.toTypedArray(), 2002) }
                }
            }

            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return try {
                    val i = Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                        putExtra(Intent.EXTRA_MIME_TYPES, p.acceptTypes.ifEmpty { arrayOf("audio/*", "video/*", "image/*") })
                    }
                    startActivityForResult(Intent.createChooser(i, "Elegir archivo"), FILE_REQ); true
                } catch (e: Exception) { fileCb = null; false }
            }
        }
        web.setDownloadListener { url, _, _, mime, _ ->
            if (url.startsWith("blob:")) {
                // Los WAV/webm de yoelito son blobs: se leen dentro de la página y se guardan vía puente.
                web.evaluateJavascript(
                    "(async()=>{try{const b=await(await fetch('$url')).blob();" +
                        "const fr=new FileReader();fr.onload=()=>AndroidBlob.save(fr.result,'$mime');" +
                        "fr.readAsDataURL();}catch(e){}})();", null)
            } else {
                try {
                    val req = DownloadManager.Request(Uri.parse(url))
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    (getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                    toast("Descargando…")
                } catch (e: Exception) { toast("No se pudo descargar") }
            }
        }
        if (savedInstanceState != null) web.restoreState(savedInstanceState) else web.loadUrl(START_URL)
    }

    private fun granted(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun askBasics() {
        val need = listOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA).filter { !granted(it) }
        if (need.isNotEmpty()) ActivityCompat.requestPermissions(this, need.toTypedArray(), 2001)
    }

    override fun onRequestPermissionsResult(rc: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(rc, perms, res)
        pendingPermReq?.let { req ->
            val ok = req.resources.filter { r ->
                (!r.contains("AUDIO", ignoreCase = true) || granted(Manifest.permission.RECORD_AUDIO)) &&
                    (!r.contains("VIDEO", ignoreCase = true) || granted(Manifest.permission.CAMERA))
            }.toTypedArray()
            if (ok.isNotEmpty()) req.grant(ok) else req.deny()
            pendingPermReq = null
        }
    }

    override fun onActivityResult(rc: Int, res: Int, data: Intent?) {
        super.onActivityResult(rc, res, data)
        if (rc == FILE_REQ) {
            val uris = if (res == RESULT_OK && data != null) {
                val list = mutableListOf<Uri>()
                data.clipData?.let { cd -> for (i in 0 until cd.itemCount) list += cd.getItemAt(i).uri }
                data.data?.let { list += it }
                list.toTypedArray()
            } else null
            fileCb?.onReceiveValue(uris); fileCb = null
        }
    }

    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        if (::web.isInitialized) web.saveState(out)
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    class BlobSaver(private val ctx: Context) {
        @JavascriptInterface
        fun save(dataUrl: String, mime: String) {
            try {
                val bytes = Base64.decode(dataUrl.substringAfter(","), Base64.DEFAULT)
                val ext = when {
                    mime.contains("wav") -> "wav"
                    mime.contains("webm") -> "webm"
                    mime.contains("mp3") -> "mp3"
                    mime.contains("png") -> "png"
                    mime.contains("json") -> "json"
                    mime.contains("markdown") || mime.contains("text") -> "md"
                    else -> "bin"
                }
                val name = "yoelito-${System.currentTimeMillis()}.$ext"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val cv = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, name)
                        put(MediaStore.Downloads.MIME_TYPE, mime.substringBefore(";"))
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)?.let { uri ->
                        ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val f = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), name)
                    FileOutputStream(f).use { it.write(bytes) }
                }
            } catch (e: Exception) { /* noop */ }
        }
    }
}
