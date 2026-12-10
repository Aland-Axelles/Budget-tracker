package com.example.budgetapp.ui

import com.example.budgetapp.data.*
import org.json.JSONArray
import org.json.JSONObject

/** Local, versioned JSON archive; integer cents are encoded as strings for exactness. */
internal object FolioBackup {
    fun encode(
        entries: List<TransactionEntity>, limits: List<BudgetLimitEntity>, accounts: List<WalletAccount>,
        transfers: List<WalletTransfer>, categories: List<WalletCategory>, currency: String,
        usdIqdRate: String, cycleDay: Int, dark: Boolean, hide: Boolean
    ): String {
        fun <T> array(items: List<T>, block: (T) -> JSONObject): JSONArray =
            JSONArray().apply { items.forEach { put(block(it)) } }
        return JSONObject().apply {
            put("format", "folio-wallet-backup")
            put("version", 1)
            put("createdAt", System.currentTimeMillis())
            put("settings", JSONObject().put("currency",currency).put("usdIqdRate",usdIqdRate)
                .put("cycleDay",cycleDay).put("darkTheme",dark).put("hideSummary",hide))
            put("transactions", array(entries) { t -> JSONObject().put("id",t.id.toString()).put("title",t.title)
                .put("amountCents",t.amountCents.toString()).put("category",t.category).put("type",t.type.name)
                .put("timestamp",t.timestamp).put("currency",t.currency).put("account",t.account) })
            put("limits", array(limits) { l -> JSONObject().put("category",l.category)
                .put("monthlyLimitCents",l.monthlyLimitCents.toString()).put("currency",l.currency) })
            put("accounts", array(accounts) { a -> JSONObject().put("name",a.name).put("currency",a.currency)
                .put("openingCents",a.openingCents.toString()).put("excluded",a.excluded) })
            put("transfers", array(transfers) { t -> JSONObject().put("id",t.id.toString()).put("fromName",t.fromName)
                .put("fromCurrency",t.fromCurrency).put("toName",t.toName).put("toCurrency",t.toCurrency)
                .put("sentCents",t.sentCents.toString()).put("receivedCents",t.receivedCents.toString())
                .put("timestamp",t.timestamp).put("note",t.note) })
            put("categories", array(categories) { c -> JSONObject().put("name",c.name).put("type",c.type) })
        }.toString(2)
    }
}
