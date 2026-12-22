package id.gorengantower

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.*
import id.gorengantower.platform.BillingService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Google Play Billing for the one-time "remove_ads" product. */
class AndroidBilling(context: Context) : BillingService, PurchasesUpdatedListener {
    private val _adsRemoved = MutableStateFlow<Boolean?>(null)
    private val _price = MutableStateFlow<String?>(null)
    override val adsRemoved: StateFlow<Boolean?> = _adsRemoved
    override val removeAdsPrice: StateFlow<String?> = _price

    var activity: Activity? = null
    private var details: ProductDetails? = null
    private var connecting = false

    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Connects if needed, then refreshes product price and owned purchases. */
    fun refresh() {
        if (client.isReady) { queryProduct(); queryPurchases(); return }
        if (connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                connecting = false
                if (result.responseCode == BillingClient.BillingResponseCode.OK) { queryProduct(); queryPurchases() }
                else Log.w(TAG, "Billing setup: ${result.debugMessage}")
            }
            override fun onBillingServiceDisconnected() { connecting = false }
        })
    }

    private fun queryProduct() {
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(PRODUCT_ID)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            )
        ).build()
        client.queryProductDetailsAsync(params) { result, productResult ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val d = productResult.productDetailsList.firstOrNull { it.productId == PRODUCT_ID }
            details = d
            _price.value = d?.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    private fun queryPurchases() {
        client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases, authoritative = true)
        }
    }

    private fun handle(purchases: List<Purchase>, authoritative: Boolean) {
        var owned = false
        for (p in purchases) {
            if (p.productsList.none { it.productId == PRODUCT_ID }) continue
            if (p.purchaseState != Purchase.PurchaseState.PURCHASED) continue
            owned = true
            if (!p.isAcknowledged) {
                val ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()
                client.acknowledgePurchase(ack) { r ->
                    if (r.responseCode != BillingClient.BillingResponseCode.OK) Log.w(TAG, "Ack failed: ${r.debugMessage}")
                }
            }
        }
        // A full query is the source of truth (also catches refunds); a purchase update only adds.
        if (authoritative) _adsRemoved.value = owned else if (owned) _adsRemoved.value = true
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases?.let { handle(it, authoritative = false) }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> queryPurchases()
            else -> Log.i(TAG, "Purchase result ${result.responseCode}: ${result.debugMessage}")
        }
    }

    override fun purchaseRemoveAds() {
        val d = details
        val act = activity
        if (d == null || act == null) { refresh(); return }
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build())
        ).build()
        client.launchBillingFlow(act, params)
    }

    override fun restorePurchases() = refresh()

    companion object {
        const val PRODUCT_ID = "remove_ads"
        private const val TAG = "GorenganBilling"
    }
}
