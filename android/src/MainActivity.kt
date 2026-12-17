package app.invoice
import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.android.billingclient.api.*
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClient.BillingResponseCode.OK
// MIT. Play Billing bridge. Add com.android.billingclient:billing-ktx (v8+) and copy ../index.html,css,js into src/main/assets/.
@Suppress("unused")
class BillingBridge(val a: Activity, val wv: WebView) {
  private val bc = BillingClient.newBuilder(a)
    .setListener { r, ps -> if (r.responseCode == OK) ps?.forEach(::ack) }
    .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()).enableAutoServiceReconnection().build()
  private fun ready(ok: () -> Unit, fail: () -> Unit) {
    if (bc.isReady) ok() else bc.startConnection(object : BillingClientStateListener {
      override fun onBillingSetupFinished(r: BillingResult) { if (r.responseCode == OK) ok() else fail() }
      override fun onBillingServiceDisconnected() {} }) }
  private fun ack(p: Purchase) { if (p.purchaseState == Purchase.PurchaseState.PURCHASED && !p.isAcknowledged)
    bc.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) {} }
  @JavascriptInterface fun queryPurchases(): String {
    val l = java.util.concurrent.CountDownLatch(1); var out = """{"error":"unavailable"}"""
    ready({ bc.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.SUBS).build()) { r, ps ->
      if (r.responseCode == OK) { val p = ps.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }; p?.let(::ack)
        out = if (p == null) """{"state":"none"}""" else """{"state":"active","sku":"${p.products[0]}"}""" }
      l.countDown() } }, { l.countDown() })
    l.await(8, java.util.concurrent.TimeUnit.SECONDS); return out }
  @JavascriptInterface fun launchPurchase(sku: String): String {
    a.runOnUiThread { ready({
      val q = QueryProductDetailsParams.newBuilder().setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(sku).setProductType(ProductType.SUBS).build())).build()
      bc.queryProductDetailsAsync(q) { _, res ->
        val d = res.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
        val offers = d.subscriptionOfferDetails ?: return@queryProductDetailsAsync
        val o = offers.firstOrNull { of -> of.pricingPhases.pricingPhaseList.any { ph -> ph.priceAmountMicros == 0L } } ?: offers[0]
        bc.launchBillingFlow(a, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).setOfferToken(o.offerToken).build())).build()) } }, {}) }
    return """{"state":"none"}""" }
}
class FilesBridge(val a: Activity, val wv: WebView) {
  @JavascriptInterface fun save(name: String, b64: String, mime: String): String = try {
    val v = android.content.ContentValues().apply { put(android.provider.MediaStore.Downloads.DISPLAY_NAME, name); put(android.provider.MediaStore.Downloads.MIME_TYPE, mime) }
    val u = a.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)!!
    a.contentResolver.openOutputStream(u)!!.use { it.write(android.util.Base64.decode(b64, 0)) }; "ok" } catch (e: Exception) { "err" }
  @JavascriptInterface fun print(name: String, paper: String) { a.runOnUiThread { (a.getSystemService(Activity.PRINT_SERVICE) as android.print.PrintManager).print(name, wv.createPrintDocumentAdapter(name), android.print.PrintAttributes.Builder().setMediaSize(if (paper == "Letter") android.print.PrintAttributes.MediaSize.NA_LETTER else android.print.PrintAttributes.MediaSize.ISO_A4).build()) } }
}
class MainActivity : Activity() {
  override fun onCreate(s: Bundle?) { super.onCreate(s)
    val wv = WebView(this); setContentView(wv)
    wv.settings.javaScriptEnabled = true; wv.settings.domStorageEnabled = true
    wv.addJavascriptInterface(BillingBridge(this, wv), "AndroidBilling")
    wv.addJavascriptInterface(FilesBridge(this, wv), "AndroidFiles")
    wv.webViewClient = object : android.webkit.WebViewClient() { override fun shouldOverrideUrlLoading(v: WebView, r: android.webkit.WebResourceRequest): Boolean {
      val s = r.url.scheme; if (s == "mailto" || s == "sms" || s == "smsto" || s == "https" || s == "http") { try { startActivity(android.content.Intent(if (s == "mailto") android.content.Intent.ACTION_SENDTO else android.content.Intent.ACTION_VIEW, r.url)) } catch (e: Exception) {}; return true }; return false } }
    wv.loadUrl("file:///android_asset/index.html") } }
