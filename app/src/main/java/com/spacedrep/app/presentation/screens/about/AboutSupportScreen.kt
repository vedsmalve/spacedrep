package com.spacedrep.app.presentation.screens.about

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spacedrep.app.BuildConfig
import com.spacedrep.app.R
import com.spacedrep.app.core.theme.LocalSpacedRepAdaptiveInfo
import com.spacedrep.app.core.theme.LocalSpacedRepTokens
import com.spacedrep.app.core.theme.rememberHapticTrigger
import com.spacedrep.app.presentation.components.AdaptiveCenteredColumnBox
import com.spacedrep.app.presentation.components.QrCodeView
import com.spacedrep.app.presentation.components.SpacedRepLogoMark
import com.spacedrep.app.presentation.components.adaptiveScaffoldInsets
import com.spacedrep.app.presentation.components.adaptiveTopBarInsets

private val BrandPink = Color(0xFFFF4081)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AboutSupportScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalSpacedRepTokens.current
    val adaptive = LocalSpacedRepAdaptiveInfo.current
    val haptic = rememberHapticTrigger()
    val keyboardController = LocalSoftwareKeyboardController.current

    // UPI Contribution state
    var selectedPreset by rememberSaveable { mutableStateOf<Int?>(99) }
    var customAmountText by rememberSaveable { mutableStateOf("") }
    var customAmountError by rememberSaveable { mutableStateOf<String?>(null) }
    var showQrCode by rememberSaveable { mutableStateOf(false) }

    val activeAmount: Int = remember(selectedPreset, customAmountText) {
        if (selectedPreset != null) {
            selectedPreset!!
        } else {
            customAmountText.toIntOrNull() ?: 99
        }
    }

    fun openUrl(url: String) {
        haptic()
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.about_toast_browser_err_fmt, url), Toast.LENGTH_SHORT).show()
        }
    }

    fun openEmail() {
        haptic()
        val email = "vedsmalve@yahoo.com"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, "SpacedRep Feedback & Support")
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Developer Email", email))
            Toast.makeText(context, context.getString(R.string.about_toast_email_copied_fmt, email), Toast.LENGTH_LONG).show()
        }
    }

    fun copyUpiId() {
        haptic()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("SpacedRep UPI ID", UpiConfig.UPI_ID))
        Toast.makeText(context, context.getString(R.string.about_toast_upi_copied_fmt, UpiConfig.UPI_ID), Toast.LENGTH_SHORT).show()
    }

    fun launchUpiPayment(amount: Int) {
        haptic()
        val uri = Uri.parse(UpiConfig.buildUpiUri(amount))
        val upiIntent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(Intent.createChooser(upiIntent, context.getString(R.string.about_pay_with_upi)))
            Toast.makeText(
                context,
                context.getString(R.string.about_toast_upi_check_app),
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.about_toast_no_upi_app),
                Toast.LENGTH_LONG
            ).show()
            showQrCode = true
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldInsets(),
        topBar = {
            TopAppBar(
                windowInsets = adaptiveTopBarInsets(),
                title = {
                    Text(
                        text = stringResource(R.string.nav_about_support),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        haptic()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        AdaptiveCenteredColumnBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = adaptive.horizontalGutter, vertical = 12.dp)
            ) {
                // 1. App Identity Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.cardCornerRadius + 4.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, tokens.palette.border),
                    shadowElevation = tokens.cardElevation
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(tokens.cardPadding + 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SpacedRepLogoMark(
                            size = 64.dp,
                            cornerRadius = 16.dp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = stringResource(R.string.version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.about_developed_by),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.about_made_in_india_prefix),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = stringResource(R.string.about_love),
                                tint = BrandPink,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_made_in_india_suffix),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }

                        Text(
                            text = stringResource(R.string.about_dedicated_lifelong),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(tokens.sectionSpacing))

                // 2. Contact and Web Links
                Text(
                    text = stringResource(R.string.about_contact_links),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.cardCornerRadius),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, tokens.palette.border),
                    shadowElevation = tokens.cardElevation
                ) {
                    Column {
                        AboutActionRow(
                            icon = Icons.Rounded.Email,
                            title = stringResource(R.string.about_dev_email),
                            subtitle = "vedsmalve@yahoo.com",
                            onClick = ::openEmail
                        )
                        HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                        AboutActionRow(
                            icon = Icons.Rounded.Language,
                            title = stringResource(R.string.about_website),
                            subtitle = "https://spacedrep.pages.dev/",
                            onClick = { openUrl("https://spacedrep.pages.dev/") }
                        )
                        HorizontalDivider(color = tokens.palette.border, modifier = Modifier.padding(horizontal = 16.dp))
                        AboutActionRow(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.about_github),
                            subtitle = "https://github.com/vedsmalve/spacedrep",
                            onClick = { openUrl("https://github.com/vedsmalve/spacedrep") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(tokens.sectionSpacing))

                // 3. Voluntary Creator Support (Support SpacedRep)
                Text(
                    text = stringResource(R.string.about_support_header),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )

                if (BuildConfig.ENABLE_EXTERNAL_DONATIONS) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(tokens.cardCornerRadius + 4.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        shadowElevation = tokens.cardElevation
                    ) {
                        Column(modifier = Modifier.padding(tokens.cardPadding + 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFDD00).copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalCafe,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.about_intl_support_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = stringResource(R.string.about_intl_support_desc),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { openUrl("https://buymeacoffee.com/85g9ud6uzm") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("buy_me_coffee_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.LocalCafe, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.about_bmc_button),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(tokens.itemSpacing))
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.cardCornerRadius + 4.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BrandPink.copy(alpha = 0.35f)),
                    shadowElevation = tokens.cardElevation
                ) {
                    Column(modifier = Modifier.padding(tokens.cardPadding + 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(BrandPink.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolunteerActivism,
                                    contentDescription = null,
                                    tint = BrandPink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.about_voluntary_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = stringResource(R.string.about_voluntary_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Transparency safeguards callout
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, tokens.palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(R.string.about_transparency_notes),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = MaterialTheme.typography.bodySmall.lineHeight * 1.25f
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.about_choose_amount),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Preset chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            UpiConfig.PRESET_AMOUNTS.forEach { preset ->
                                val isSelected = selectedPreset == preset && customAmountText.isEmpty()
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptic()
                                        selectedPreset = preset
                                        customAmountText = ""
                                        customAmountError = null
                                    },
                                    label = { Text("₹$preset", fontWeight = FontWeight.Bold) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Custom amount input
                        OutlinedTextField(
                            value = customAmountText,
                            onValueChange = { input ->
                                if (input.all { it.isDigit() } && input.length <= 5) {
                                    customAmountText = input
                                    selectedPreset = null
                                    val (valid, err) = UpiConfig.validateAmount(input)
                                    customAmountError = if (!valid && input.isNotEmpty()) err else null
                                }
                            },
                            label = { Text(stringResource(R.string.about_other_amount_label)) },
                            placeholder = { Text("250") },
                            isError = customAmountError != null,
                            supportingText = {
                                if (customAmountError != null) {
                                    Text(customAmountError!!, color = MaterialTheme.colorScheme.error)
                                } else {
                                    Text(stringResource(R.string.about_custom_hint))
                                }
                            },
                            prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Primary Pay via UPI Button
                        val invalidAmountErr = stringResource(R.string.about_invalid_amount)
                        Button(
                            onClick = {
                                val amountToPay = if (selectedPreset != null) {
                                    selectedPreset!!
                                } else {
                                    val (valid, _) = UpiConfig.validateAmount(customAmountText)
                                    if (!valid) {
                                        customAmountError = invalidAmountErr
                                        return@Button
                                    }
                                    customAmountText.toInt()
                                }
                                launchUpiPayment(amountToPay)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Rounded.Payment, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.about_contribute_upi_fmt, activeAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Fallback Actions: Copy UPI ID & Show QR Code
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = ::copyUpiId,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.about_copy_upi), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = {
                                    haptic()
                                    showQrCode = !showQrCode
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showQrCode) stringResource(R.string.about_hide_qr) else stringResource(R.string.about_show_qr),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // UPI QR Code display
                        if (showQrCode) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.about_scan_qr_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = stringResource(R.string.about_scan_qr_meta_fmt, activeAmount, UpiConfig.PAYEE_NAME),
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                QrCodeView(
                                    data = UpiConfig.buildUpiUri(activeAmount),
                                    size = 180.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = UpiConfig.UPI_ID,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
