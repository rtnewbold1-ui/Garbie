package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DumpsterGreenDeep
import com.example.ui.theme.GarbiePink
import com.example.ui.theme.RecycleLimeSoft
import com.example.ui.theme.SparkleGold
import com.example.util.ListingDraft
import com.example.util.SellPlatform
import com.example.util.copyListingToClipboard
import com.example.util.copyPlatformUrl
import com.example.util.launchSellPlatform
import com.example.util.launchSoldCompsSearch
import com.example.util.shareListingText

@Composable
fun SellPlatformSheet(
    draft: ListingDraft,
    onMarkListed: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var titleText by remember(draft) { mutableStateOf(draft.title) }
    var priceText by remember(draft) { mutableStateOf(draft.suggestedPriceUsd.toString()) }
    var descText by remember(draft) { mutableStateOf(draft.description) }

    val activeDraft = remember(titleText, priceText, descText, draft) {
        draft.copy(
            title = titleText.trim().ifBlank { draft.title },
            suggestedPriceUsd = priceText.toLongOrNull()?.coerceAtLeast(1L) ?: draft.suggestedPriceUsd,
            description = descText.trim()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GarbiePink)
                    .border(2.dp, SparkleGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = "Sell This Find",
                    style = MaterialTheme.typography.headlineSmall,
                    color = GarbiePink
                )
                Text(
                    text = "Direct sign-in links open your browser straight to the listing form (autofill signs you in — no passwords saved here).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it.take(80) },
                label = { Text("Listing title") },
                singleLine = true,
                modifier = Modifier.weight(1.7f)
            )
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter(Char::isDigit).take(6) },
                label = { Text("Ask $") },
                singleLine = true,
                modifier = Modifier.weight(0.9f)
            )
        }

        OutlinedTextField(
            value = descText,
            onValueChange = { descText = it.take(1000) },
            label = { Text("Ready-to-paste description") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { copyListingToClipboard(context, activeDraft) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = RecycleLimeSoft,
                    contentColor = DumpsterGreenDeep
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("copy_listing_button")
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Draft")
            }
            OutlinedButton(
                onClick = { shareListingText(context, activeDraft) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_listing_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share App")
            }
        }

        Text(
            text = "Direct Sign-In & Listing Links",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        SellPlatform.entries.forEach { platform ->
            PlatformActionRow(
                platform = platform,
                onSignInAndList = {
                    launchSellPlatform(context, platform, activeDraft, useSignIn = true)
                },
                onOpenListingForm = {
                    launchSellPlatform(context, platform, activeDraft, useSignIn = false)
                },
                onCopyLink = {
                    copyPlatformUrl(context, platform, useSignIn = true)
                },
                onCheckComps = {
                    launchSoldCompsSearch(context, platform, activeDraft.title)
                }
            )
        }

        if (onMarkListed != null) {
            Button(
                onClick = {
                    onMarkListed()
                    onDismiss()
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DumpsterGreenDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("mark_listed_button")
            ) {
                Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Mark as Listed in My Haul")
            }
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Text("Done")
        }
    }
}

@Composable
private fun PlatformActionRow(
    platform: SellPlatform,
    onSignInAndList: () -> Unit,
    onOpenListingForm: () -> Unit,
    onCopyLink: () -> Unit,
    onCheckComps: () -> Unit
) {
    val badgeColor = when (platform) {
        SellPlatform.EBAY -> Color(0xFF0064D2)
        SellPlatform.FACEBOOK_MARKETPLACE -> Color(0xFF1877F2)
        SellPlatform.OFFERUP -> Color(0xFF00A87E)
        SellPlatform.MERCARI -> Color(0xFF5E56E7)
        SellPlatform.POSHMARK -> Color(0xFF822433)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSignInAndList)
            .testTag("sell_platform_${platform.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = platform.displayName.take(2).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = platform.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = platform.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onCopyLink,
                    modifier = Modifier.testTag("copy_link_${platform.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = "Copy ${platform.displayName} direct link",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (platform.searchCompsUrlBuilder != null) {
                    IconButton(
                        onClick = onCheckComps,
                        modifier = Modifier.testTag("comps_${platform.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Check ${platform.displayName} comps",
                            tint = DumpsterGreenDeep
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSignInAndList,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GarbiePink),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("signin_list_${platform.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign In & List", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenListingForm,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RecycleLimeSoft,
                        contentColor = DumpsterGreenDeep
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_form_${platform.name.lowercase()}")
                ) {
                    Text("Direct Form", maxLines = 1)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
