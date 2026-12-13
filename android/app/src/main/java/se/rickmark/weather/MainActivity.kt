package se.rickmark.weather

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

/** Enkel wrapper: öppnar väderhemsidan i en helskärms-WebView. */
class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        web = WebView(this)
        web.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            loadWithOverviewMode = true
            useWideViewPort = true
            // Märk WebViewen så sidan kan dölja "Installera som app"/"Widget" inuti appen
            userAgentString = "$userAgentString BramhultApp"
        }
        web.webViewClient = WebViewClient()

        if (savedInstanceState == null) {
            web.loadUrl(intent?.dataString ?: BASE_URL)
        } else {
            web.restoreState(savedInstanceState)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (web.canGoBack()) {
                    web.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let { web.loadUrl(it) } // öppna djuplänk medan appen redan är öppen
    }

    private var pausedAt = 0L

    override fun onPause() {
        super.onPause()
        pausedAt = System.currentTimeMillis()
        web.onPause()
        web.pauseTimers()
    }

    override fun onResume() {
        super.onResume()
        web.resumeTimers()
        web.onResume()
        // Sidans egna visibilitychange-hook triggas inte pålitligt i WebView —
        // hämta färsk data direkt när man kommer tillbaka efter en stund.
        if (pausedAt > 0 && System.currentTimeMillis() - pausedAt > 30_000) {
            web.evaluateJavascript("window.bramhultRefresh && window.bramhultRefresh()", null)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    companion object {
        const val BASE_URL = "https://weather.rickmark.se"
    }
}
