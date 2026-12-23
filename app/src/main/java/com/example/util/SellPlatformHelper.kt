package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.DetectedTreasure
import com.example.data.model.FindCategory
import com.example.data.model.FindCondition
import com.example.data.model.StashFind

data class ListingDraft(
    val title: String,
    val suggestedPriceUsd: Long,
    val category: FindCategory,
    val condition: FindCondition,
    val description: String,
    val findId: String? = null
)

enum class SellPlatform(
    val displayName: String,
    val tagline: String,
    val createUrl: String,
    val signInUrl: String,
    val searchCompsUrlBuilder: ((encodedQuery: String) -> String)? = null
) {
    EBAY(
        displayName = "eBay",
        tagline = "Best for vintage, electronics & collectibles",
        createUrl = "https://www.ebay.com/sl/list",
        signInUrl = "https://signin.ebay.com/ws/eBayISAPI.dll?SignIn&ru=https%3A%2F%2Fwww.ebay.com%2Fsl%2Flist",
        searchCompsUrlBuilder = { q -> "https://www.ebay.com/sch/i.html?_nkw=$q&LH_Sold=1&LH_Complete=1" }
    ),
    FACEBOOK_MARKETPLACE(
        displayName = "FB Marketplace",
        tagline = "Best for furniture, bulky items & local cash",
        createUrl = "https://m.facebook.com/marketplace/create/item",
        signInUrl = "https://m.facebook.com/login/?next=https%3A%2F%2Fm.facebook.com%2Fmarketplace%2Fcreate%2Fitem",
        searchCompsUrlBuilder = { q -> "https://m.facebook.com/marketplace/search/?query=$q" }
    ),
    OFFERUP(
        displayName = "OfferUp",
        tagline = "Fast neighborhood pickup & shipping",
        createUrl = "https://offerup.com/post/",
        signInUrl = "https://offerup.com/login/?next=/post/",
        searchCompsUrlBuilder = { q -> "https://offerup.com/search?q=$q" }
    ),
    MERCARI(
        displayName = "Mercari",
        tagline = "Quick ship-only resale listings",
        createUrl = "https://www.mercari.com/sell/",
        signInUrl = "https://www.mercari.com/login/?redirect=%2Fsell%2F",
        searchCompsUrlBuilder = { q -> "https://www.mercari.com/search/?keyword=$q" }
    ),
    POSHMARK(
        displayName = "Poshmark",
        tagline = "Fashion, shoes, decor & home goods",
        createUrl = "https://poshmark.com/create-listing",
        signInUrl = "https://poshmark.com/login?redirect_url=%2Fcreate-listing",
        searchCompsUrlBuilder = { q -> "https://poshmark.com/search?query=$q" }
    )
}

fun DetectedTreasure.toListingDraft(): ListingDraft {
    val mid = ((estimatedMinUsd + estimatedMaxUsd) / 2L).coerceAtLeast(1L)
    val desc = buildString {
        append("$name (${condition.label} condition)\n\n")
        if (whyValuable.isNotBlank()) append("$whyValuable\n")
        if (brandClue.isNotBlank()) append("Details: $brandClue\n")
        if (flipTip.isNotBlank()) append("Note: $flipTip\n")
        append("\nCategory: ${category.label}\n")
        append("Listed via Garbie.")
    }.trim()
    return ListingDraft(
        title = name.take(80),
        suggestedPriceUsd = mid,
        category = category,
        condition = condition,
        description = desc
    )
}

fun StashFind.toListingDraft(): ListingDraft {
    val mid = midpointEstimate.coerceAtLeast(1L)
    val desc = buildString {
        append("$name (${conditionEnum.label} condition)\n\n")
        if (brandClue.isNotBlank()) append("Details: $brandClue\n")
        if (notes.isNotBlank()) append("$notes\n")
        if (flipTip.isNotBlank()) append("Note: $flipTip\n")
        append("\nCategory: ${categoryEnum.label}\n")
        append("Local pickup / message with questions.")
    }.trim()
    return ListingDraft(
        title = name.take(80),
        suggestedPriceUsd = mid,
        category = categoryEnum,
        condition = conditionEnum,
        description = desc,
        findId = id
    )
}

fun formatClipboardListing(draft: ListingDraft): String {
    return buildString {
        append("${draft.title}\n")
        append("Price: $${draft.suggestedPriceUsd}\n")
        append("Condition: ${draft.condition.label}\n\n")
        append(draft.description)
    }
}

fun copyListingToClipboard(context: Context, draft: ListingDraft, silent: Boolean = false) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val text = formatClipboardListing(draft)
    clipboard.setPrimaryClip(ClipData.newPlainText("Garbie Listing", text))
    if (!silent) {
        Toast.makeText(context, "Listing copied — ready to paste!", Toast.LENGTH_SHORT).show()
    }
}

fun copyPlatformUrl(context: Context, platform: SellPlatform, useSignIn: Boolean = true) {
    val url = if (useSignIn) platform.signInUrl else platform.createUrl
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("${platform.displayName} Link", url))
    Toast.makeText(
        context,
        "Copied ${platform.displayName} ${if (useSignIn) "sign-in & list" else "create-listing"} link",
        Toast.LENGTH_SHORT
    ).show()
}

fun launchSellPlatform(
    context: Context,
    platform: SellPlatform,
    draft: ListingDraft,
    useSignIn: Boolean = true
): Boolean {
    copyListingToClipboard(context, draft, silent = true)
    val url = if (useSignIn) platform.signInUrl else platform.createUrl
    val opened = openBrowserUrl(context, url)
    if (opened) {
        val actionLabel = if (useSignIn) "sign-in & listing page" else "listing form"
        Toast.makeText(
            context,
            "Draft copied! Opening ${platform.displayName} $actionLabel...",
            Toast.LENGTH_SHORT
        ).show()
    } else {
        copyPlatformUrl(context, platform, useSignIn = useSignIn)
        Toast.makeText(
            context,
            "No browser found to open ${platform.displayName} — direct link copied instead!",
            Toast.LENGTH_LONG
        ).show()
    }
    return opened
}

fun launchSoldCompsSearch(
    context: Context,
    platform: SellPlatform,
    query: String
): Boolean {
    val builder = platform.searchCompsUrlBuilder ?: return false
    val encoded = Uri.encode(query.trim().take(80))
    val url = builder(encoded)
    val opened = openBrowserUrl(context, url)
    if (!opened) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("${platform.displayName} Comps", url))
        Toast.makeText(
            context,
            "Couldn't open browser — ${platform.displayName} comps link copied!",
            Toast.LENGTH_LONG
        ).show()
    }
    return opened
}

fun shareListingText(context: Context, draft: ListingDraft) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, draft.title)
        putExtra(Intent.EXTRA_TEXT, formatClipboardListing(draft))
    }
    val chooser = Intent.createChooser(sendIntent, "Post Listing With").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching {
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
    if (!opened) {
        copyListingToClipboard(context, draft, silent = false)
    }
}

private fun openBrowserUrl(context: Context, url: String): Boolean {
    val uri = Uri.parse(url)
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val directIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val directSuccess = runCatching {
        context.startActivity(directIntent)
        true
    }.getOrDefault(false)
    if (directSuccess) return true

    val chooser = Intent.createChooser(directIntent, "Open in browser").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
