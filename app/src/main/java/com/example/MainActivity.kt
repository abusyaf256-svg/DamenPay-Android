package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.YemeniBlack
import com.example.ui.theme.YemeniCharcoal
import com.example.ui.theme.YemeniGold
import com.example.ui.theme.YemeniRed
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var webView: WebView? = null
    private var fileUploadCallback: ValueCallback<Array<Uri>>? = null

    // Choose files callback
    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            var results: Array<Uri>? = null
            if (data != null) {
                val dataString = data.dataString
                val clipData = data.clipData
                if (clipData != null) {
                    results = Array(clipData.itemCount) { i ->
                        clipData.getItemAt(i).uri
                    }
                } else if (dataString != null) {
                    results = arrayOf(Uri.parse(dataString))
                }
            }
            fileUploadCallback?.onReceiveValue(results)
        } else {
            fileUploadCallback?.onReceiveValue(null)
        }
        fileUploadCallback = null
    }

    // Permission for Notification
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            showWelcomeNotification()
        } else {
            Toast.makeText(this, "تم تعطيل الإشعارات، يمكنك تفعيلها لاحقاً من الإعدادات", Toast.LENGTH_LONG).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        createNotificationChannel()

        setContent {
            MyApplicationTheme {
                var appState by remember { mutableStateOf("splash") }
                var isOnline by remember { mutableStateOf(isNetworkAvailable(this)) }
                var webViewErrorOccurred by remember { mutableStateOf(false) }
                var loadingProgress by remember { mutableStateOf(0) }
                val targetUrl = "https://ais-pre-k2m4q3nhbftyxxo6ff66xs-229557567269.europe-west2.run.app/"

                val context = LocalContext.current

                LaunchedEffect(Unit) {
                    delay(2000)
                    appState = "main"

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            showWelcomeNotification()
                        }
                    } else {
                        showWelcomeNotification()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedVisibility(
                        visible = appState == "splash",
                        enter = fadeIn(animationSpec = tween(500)),
                        exit = fadeOut(animationSpec = tween(500))
                    ) {
                        SplashScreen()
                    }

                    AnimatedVisibility(
                        visible = appState == "main",
                        enter = fadeIn(animationSpec = tween(600)),
                        exit = fadeOut(animationSpec = tween(300))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (!isOnline || webViewErrorOccurred) {
                                OfflineScreen(onRetry = {
                                    isOnline = isNetworkAvailable(context)
                                    if (isOnline) {
                                        webViewErrorOccurred = false
                                        webView?.let {
                                            it.clearHistory()
                                            it.reload()
                                        }
                                    } else {
                                        Toast.makeText(context, "الرجاء التحقق من اتصال الإنترنت", Toast.LENGTH_SHORT).show()
                                    }
                                })
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AndroidView(
                                        modifier = Modifier.fillMaxSize(),
                                        factory = { ctx ->
                                            WebView(ctx).apply {
                                                webView = this
                                                layoutParams = ViewGroup.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                )
                                                
                                                val cookieManager = CookieManager.getInstance()
                                                cookieManager.setAcceptCookie(true)
                                                cookieManager.setAcceptThirdPartyCookies(this, true)
                                                
                                                settings.apply {
                                                    javaScriptEnabled = true
                                                    domStorageEnabled = true
                                                    loadWithOverviewMode = true
                                                    useWideViewPort = true
                                                    builtInZoomControls = true
                                                    displayZoomControls = false
                                                    cacheMode = WebSettings.LOAD_DEFAULT
                                                    allowFileAccess = true
                                                    allowContentAccess = true
                                                    mediaPlaybackRequiresUserGesture = false
                                                }

                                                webViewClient = object : WebViewClient() {
                                                    override fun shouldOverrideUrlLoading(
                                                        view: WebView?,
                                                        request: WebResourceRequest?
                                                    ): Boolean {
                                                        val url = request?.url?.toString() ?: return false
                                                        if (handleWhatsAppUri(view?.context, url)) {
                                                            return true
                                                        }
                                                        return super.shouldOverrideUrlLoading(view, request)
                                                    }

                                                    @Deprecated("Deprecated in Java")
                                                    override fun shouldOverrideUrlLoading(
                                                        view: WebView?,
                                                        url: String?
                                                    ): Boolean {
                                                        if (url == null) return false
                                                        if (handleWhatsAppUri(view?.context, url)) {
                                                            return true
                                                        }
                                                        @Suppress("DEPRECATION")
                                                        return super.shouldOverrideUrlLoading(view, url)
                                                    }

                                                    override fun onReceivedError(
                                                        view: WebView?,
                                                        request: WebResourceRequest?,
                                                        error: WebResourceError?
                                                    ) {
                                                        super.onReceivedError(view, request, error)
                                                        if (request?.isForMainFrame == true) {
                                                            webViewErrorOccurred = true
                                                        }
                                                    }

                                                    override fun onPageFinished(view: WebView?, url: String?) {
                                                        super.onPageFinished(view, url)
                                                        CookieManager.getInstance().flush()
                                                    }
                                                }

                                                webChromeClient = object : WebChromeClient() {
                                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                        super.onProgressChanged(view, newProgress)
                                                        loadingProgress = newProgress
                                                    }

                                                    override fun onShowFileChooser(
                                                        webView: WebView?,
                                                        filePathCallback: ValueCallback<Array<Uri>>?,
                                                        fileChooserParams: FileChooserParams?
                                                    ): Boolean {
                                                        fileUploadCallback?.onReceiveValue(null)
                                                        fileUploadCallback = filePathCallback

                                                        val intent = fileChooserParams?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                                            addCategory(Intent.CATEGORY_OPENABLE)
                                                            type = "*/*"
                                                        }
                                                        
                                                        try {
                                                            filePickerLauncher.launch(intent)
                                                        } catch (e: Exception) {
                                                            fileUploadCallback = null
                                                            Toast.makeText(ctx, "فشل فتح منتقي الملفات", Toast.LENGTH_SHORT).show()
                                                            return false
                                                        }
                                                        return true
                                                    }
                                                }

                                                setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
                                                    try {
                                                        val finalFilename = guessDownloadFileName(url, contentDisposition, mimetype)
                                                        val request = DownloadManager.Request(Uri.parse(url)).apply {
                                                            setMimeType(mimetype)
                                                            addRequestHeader("User-Agent", userAgent)
                                                            setDescription("جاري تنزيل الملف من تطبيق الوسيط اليمني...")
                                                            setTitle(finalFilename)
                                                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                                            setDestinationInExternalPublicDir(
                                                                Environment.DIRECTORY_DOWNLOADS,
                                                                finalFilename
                                                            )
                                                        }

                                                        val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                                        dm.enqueue(request)
                                                        Toast.makeText(ctx, "بدأ تنزيل الملف... راجع الإشعارات", Toast.LENGTH_LONG).show()
                                                    } catch (e: Exception) {
                                                        Toast.makeText(ctx, "فشل تنزيل الملف: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                                    }
                                                })

                                                loadUrl(targetUrl)
                                            }
                                        },
                                        update = { /* Live Updates */ }
                                    )

                                    if (loadingProgress in 1..99) {
                                        LinearProgressIndicator(
                                            progress = { loadingProgress / 100f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .statusBarsPadding(),
                                            color = YemeniGold,
                                            trackColor = YemeniRed.copy(alpha = 0.2f)
                                        )
                                    }
                                }
                            }

                            BackHandler(enabled = appState == "main" && webView != null && webView!!.canGoBack()) {
                                webView?.goBack()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun guessDownloadFileName(url: String, contentDisposition: String?, mimeType: String?): String {
        return try {
            android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
        } catch (e: Exception) {
            "waseet_attachment_" + System.currentTimeMillis() + (mimeType?.let { "." + it.substringAfter("/") } ?: "")
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "تنبيهات الوسيط اليمني"
            val descriptionText = "قناة تنبيهات وإشعارات تطبيق الوسيط اليمني"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel("waseet_channel_id", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun showWelcomeNotification() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, "waseet_channel_id")
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setLargeIcon(android.graphics.BitmapFactory.decodeResource(resources, com.aistudio.alwaseet.yemeni.pruwx.R.drawable.waseet_app_logo))
            .setContentTitle("الوسيط اليمني")
            .setContentText("أهلاً بك في تطبيق الوسيط اليمني! أحدث العروض والخدمات الآن في متناول يدك.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            if (ActivityCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                notify(101, builder.build())
            }
        }
    }

    private fun handleWhatsAppUri(context: Context?, url: String): Boolean {
        if (url.startsWith("whatsapp://") || url.contains("wa.me") || url.contains("api.whatsapp.com")) {
            val parsedUri = Uri.parse(url)
            val intent = Intent(Intent.ACTION_VIEW, parsedUri)
            
            // 1. Try WhatsApp Messenger
            try {
                intent.setPackage("com.whatsapp")
                context?.startActivity(intent)
                return true
            } catch (e: Exception) {
                // 2. Try WhatsApp Business
                try {
                    val businessIntent = Intent(Intent.ACTION_VIEW, parsedUri)
                    businessIntent.setPackage("com.whatsapp.w4b")
                    context?.startActivity(businessIntent)
                    return true
                } catch (ex: Exception) {
                    // 3. Fallback to browser or default app selector (e.g. if WhatsApp is not installed)
                    try {
                        val webUrl = if (url.startsWith("whatsapp://")) {
                            if (url.contains("send?")) {
                                url.replace("whatsapp://send", "https://api.whatsapp.com/send")
                            } else {
                                "https://wa.me/"
                            }
                        } else {
                            url
                        }
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))
                        context?.startActivity(browserIntent)
                    } catch (browserEx: Exception) {
                        Toast.makeText(context, "لم يتم العثور على تطبيق مناسب لفتح الرابط", Toast.LENGTH_SHORT).show()
                    }
                    return true
                }
            }
        }
        
        // Also support other custom common non-http schemes (phone, mail, sms)
        if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("sms:")) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context?.startActivity(intent)
                return true
            } catch (e: Exception) {
                return true
            }
        }
        
        return false
    }
}

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        YemeniBlack,
                        YemeniCharcoal,
                        Color(0xFF070708)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .shadow(10.dp, RoundedCornerShape(28.dp))
                    .background(Color.White)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = com.aistudio.alwaseet.yemeni.pruwx.R.drawable.waseet_app_logo),
                    contentDescription = "الوسيط اليمني",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "الوسيط اليمني",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("splash_title")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "دليلك العقاري، والسيارات، والخدمات، والبطاقات في اليمن",
                color = Color.LightGray.copy(alpha = 0.8f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(40.dp))

            CircularProgressIndicator(
                color = YemeniRed,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun OfflineScreen(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "لا يوجد اتصال بالإنترنت",
                tint = YemeniRed,
                modifier = Modifier
                    .size(72.dp)
                    .padding(8.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "انقطع الاتصال بالإنترنت",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "تأكد من اتصالك بالشبكة ثم حاول مجدداً لتصفح الوسيط اليمني.",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(48.dp)
                    .testTag("retry_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = YemeniRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "إعادة المحاولة",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


