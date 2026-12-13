package com.example.ui.overlays

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid

enum class ComplianceTab(val label: String) {
    HELP("Help & Support"),
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service")
}

const val SUPPORT_EMAIL_ADDRESS = "yourview.in@gmail.com"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComplianceInfoDialog(
    activeTab: ComplianceTab,
    onSelectTab: (ComplianceTab) -> Unit,
    onEmailSupport: () -> Unit,
    onCopySupportEmail: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalScrim(onDismiss = onDismiss) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .heightIn(max = 640.dp)
                .background(TheaterSurface, RoundedCornerShape(22.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(22.dp))
                .padding(22.dp)
                .testTag("compliance_dialog")
        ) {
            val compactHeader = maxWidth < 480.dp
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.yv_logo),
                            contentDescription = "Smart TV Browser by YV",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, GoldAccent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        )
                        Column {
                            Text(
                                text = "Smart TV Browser by YV",
                                fontSize = if (compactHeader) 17.sp else 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} • ${BuildConfig.APPLICATION_ID}",
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                        }
                    }
                    TvClickIconButton(
                        onClick = onDismiss,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        revealLabel = "Close",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("compliance_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Help & Legal Dialog")
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComplianceTabButton(
                        label = "Help",
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        selected = activeTab == ComplianceTab.HELP,
                        onClick = { onSelectTab(ComplianceTab.HELP) },
                        modifier = Modifier.testTag("compliance_tab_help")
                    )
                    ComplianceTabButton(
                        label = "Privacy Policy",
                        icon = Icons.Default.PrivacyTip,
                        selected = activeTab == ComplianceTab.PRIVACY,
                        onClick = { onSelectTab(ComplianceTab.PRIVACY) },
                        modifier = Modifier.testTag("compliance_tab_privacy")
                    )
                    ComplianceTabButton(
                        label = "Terms of Service",
                        icon = Icons.Default.Gavel,
                        selected = activeTab == ComplianceTab.TERMS,
                        onClick = { onSelectTab(ComplianceTab.TERMS) },
                        modifier = Modifier.testTag("compliance_tab_terms")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        ComplianceTab.HELP -> HelpSupportContent(
                            onEmailSupport = onEmailSupport,
                            onCopySupportEmail = onCopySupportEmail
                        )
                        ComplianceTab.PRIVACY -> PrivacyPolicyContent()
                        ComplianceTab.TERMS -> TermsOfServiceContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplianceTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvClickButton(
        onClick = onClick,
        containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
        contentColor = if (selected) TheaterVoid else CrispWhite,
        focusedContainerColor = CrispWhite,
        focusedContentColor = TheaterVoid,
        modifier = modifier.height(48.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(" $label", fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HelpSupportContent(
    onEmailSupport: () -> Unit,
    onCopySupportEmail: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TheaterSurfaceElevated, RoundedCornerShape(14.dp))
                .border(1.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Developer Support & Feedback",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = GoldAccent
            )
            Text(
                text = "Support Email: $SUPPORT_EMAIL_ADDRESS",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CrispWhite
            )
            Text(
                text = "Reach out anytime for bug reports, Play Store compliance questions, accessibility feedback, or content inquiries.",
                fontSize = 13.sp,
                color = MutedSlate
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvClickButton(
                    onClick = onEmailSupport,
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("help_email_support_button")
                ) {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Email Support", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = onCopySupportEmail,
                    containerColor = TheaterSurface,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("help_copy_email_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Copy Email", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        ComplianceSectionCard(
            title = "Smart TV Remote & Navigation",
            body = "• D-Pad Arrows move focus across Hub sections, Quicklinks, and web toolbar buttons; hover or focus reveals button labels.\n" +
                "• Press Menu / Show Toolbar button at the top-center to open navigation, tabs, zoom, Find in Page, and Bookmarks.\n" +
                "• Cursor Mode turns the D-pad into an on-screen pointer (press Center to click, Back to exit Cursor Mode)."
        )

        ComplianceSectionCard(
            title = "Optional Sign-In & YouTube Guest Player",
            body = "• Signing in is completely optional across the entire app.\n" +
                "• If YouTube prompts for sign-in while browsing, tap the Guest Player button in the toolbar or Page Info dialog to watch via privacy-enhanced playback without logging in."
        )

        ComplianceSectionCard(
            title = "Safety, AdBlocker, DoH VPN & Theme Controls",
            body = "• Ad & Tracker Blocker offers Standard and Strict filtering modes, hides cookie-consent overlays, strips tracking parameters, and supports per-site whitelisting inside Page Info.\n" +
                "• Built-in VPN Shield uses Android VpnService locally to encrypt DNS lookups over HTTPS (RFC 8484 via AdGuard, Cloudflare Malware Shield, Quad9, or Google DoH) and sinkhole tracker domains on-device.\n" +
                "• Kids Safe Mode restricts browsing to educational allowlisted sites and protects Settings with an optional 4-digit Parent PIN.\n" +
                "• Toggle Dark / Light App Theme or Web Night Filter anytime from Settings or the quick toolbar icons."
        )

        ComplianceSectionCard(
            title = "Bookmarks, History, Tabs & Media",
            body = "• Manage Bookmarks and History from the Rail or Toolbar, and get instant Omnibox suggestions from Quicklinks, Bookmarks, and History as you type.\n" +
                "• Open the Tab Switcher to duplicate tabs, close other tabs, or reopen recently closed tabs.\n" +
                "• ExoPlayer Theater supports 10s D-pad seek and variable playback speed (0.75x–2.0x), and downloaded PDFs open directly in the built-in PDF Viewer."
        )
    }
}

@Composable
private fun PrivacyPolicyContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ComplianceSectionCard(
            title = "Privacy Policy — Smart TV Browser by YV",
            accent = EmeraldShield,
            body = "Effective Date: December 2026\n" +
                "App Package: ${BuildConfig.APPLICATION_ID}\n" +
                "Contact: $SUPPORT_EMAIL_ADDRESS\n\n" +
                "Smart TV Browser by YV is built on a local-first privacy architecture. We do not require account registration, and we do not operate backend servers that collect, profile, or sell your personal browsing data."
        )

        ComplianceSectionCard(
            title = "1. Data Stored Locally on Your Device",
            body = "• Preferences (Search Engine, User-Agent Profile, Dark/Light Theme, Web Night Filter, AdBlocker Strength, Cookie Banner Blocker, Per-Site Allowlist, Secure Mode, Kids Safe Mode, News Language, and DoH VPN Resolver) are saved locally using Jetpack DataStore.\n" +
                "• Bookmarks, Browsing History, Pinned Quicklinks, and Download Records are stored locally in an on-device Room SQLite database.\n" +
                "• Optional 4-digit Kids Mode and Incognito PINs are stored locally as salted SHA-256 hashes inside Android EncryptedSharedPreferences (AES-256) and excluded from cloud backups."
        )

        ComplianceSectionCard(
            title = "2. Incognito Mode & Data Deletion",
            body = "• Pages visited in Incognito tabs are never saved to browsing history.\n" +
                "• Exiting Incognito clears session cookies, WebView cache, form data, and web storage.\n" +
                "• You can delete individual bookmarks/history items, clear last hour/today/all history, or wipe cache & cookies anytime in Settings."
        )

        ComplianceSectionCard(
            title = "3. Network Requests & Third-Party Services",
            body = "• Websites you visit and searches sent to your chosen engine (Google, Bing, or Yahoo) are handled directly between your device and those third-party services under their respective privacy policies.\n" +
                "• Video and News hubs fetch public RSS/Atom feeds directly over HTTPS from YouTube, Archive.org, Google News, and news.yourview.in.\n" +
                "• Secure Mode upgrades eligible HTTP links to HTTPS, strips common tracking parameters, and blocks third-party cookies."
        )

        ComplianceSectionCard(
            title = "4. Built-in AdBlocker & Encrypted DoH VPN Shield",
            body = "• Ad & Tracker filtering runs 100% locally against bundled filter rules, cosmetic selectors, and your per-site whitelist.\n" +
                "• The built-in VPN Shield uses Android's VpnService API on-device to sinkhole blocked tracker domains locally and encrypt clean DNS queries over DNS-over-HTTPS (RFC 8484) to your selected resolver (AdGuard, Cloudflare, Quad9, or Google). It does not upload browsing logs to YV or mask your external IP address."
        )

        ComplianceSectionCard(
            title = "5. App Permissions Explained",
            body = "• INTERNET & ACCESS_NETWORK_STATE: Required to load web pages, feeds, and verify connectivity.\n" +
                "• RECORD_AUDIO (Optional): Requested only when you tap Voice Search.\n" +
                "• POST_NOTIFICATIONS & FOREGROUND_SERVICE_SPECIAL_USE (Optional): Used solely to show the active status notification while Local VPN Shield is enabled.\n" +
                "• No broad external storage permissions are requested; file downloads use Android's system DownloadManager and downloads open safely via scoped URIs."
        )

        ComplianceSectionCard(
            title = "6. Children's Privacy & Contact",
            body = "Optional Kids Safe Mode restricts browsing to curated educational domains and hides general News feeds. If you have any privacy questions or requests, email $SUPPORT_EMAIL_ADDRESS."
        )
    }
}

@Composable
private fun TermsOfServiceContent() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ComplianceSectionCard(
            title = "Terms of Service — Smart TV Browser by YV",
            accent = ElectricCyan,
            body = "Last Updated: December 2026\n" +
                "Support & Legal Contact: $SUPPORT_EMAIL_ADDRESS\n\n" +
                "By installing or using Smart TV Browser by YV (${BuildConfig.APPLICATION_ID}), you agree to the following terms."
        )

        ComplianceSectionCard(
            title = "1. Authorized Use",
            body = "Smart TV Browser by YV is a general-purpose web browser designed for Android TV, tablets, and mobile devices. You agree to use the app in compliance with applicable laws and Google Play policies."
        )

        ComplianceSectionCard(
            title = "2. Third-Party Websites, Media & Trademarks",
            body = "• Third-party websites, search engines (Google, Bing, Yahoo), video streams, and news feeds accessed through the browser are operated independently by their respective owners.\n" +
                "• Third-party brand names and logos shown inside quicklinks or search engine selectors identify those destinations and remain the property of their respective owners.\n" +
                "• YV does not claim ownership over external content and is not responsible for third-party site availability, accuracy, or policies."
        )

        ComplianceSectionCard(
            title = "3. Parental Supervision & Kids Safe Mode",
            body = "Kids Safe Mode uses an educational domain allowlist and an optional 4-digit parent PIN to assist families. No automated filter is 100% infallible; parents and guardians remain responsible for supervising children's internet usage."
        )

        ComplianceSectionCard(
            title = "4. Security Tools & Disclaimer",
            body = "Ad & Tracker Blocker, Secure Mode (HTTPS upgrade / SSL warnings), and the Encrypted DoH & DNS Firewall VPN Shield are provided on an \"as is\" basis to enhance DNS privacy and convenience without claiming external IP masking or uninterrupted network protection."
        )

        ComplianceSectionCard(
            title = "5. Support & Inquiries",
            body = "For technical help, bug reports, DMCA/copyright notices, or policy questions, please contact $SUPPORT_EMAIL_ADDRESS."
        )
    }
}

@Composable
private fun ComplianceSectionCard(
    title: String,
    body: String,
    accent: Color = Color.Unspecified
) {
    val resolvedAccent = if (accent == Color.Unspecified) CrispWhite else accent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TheaterSurfaceElevated, RoundedCornerShape(14.dp))
            .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = resolvedAccent
        )
        Text(
            text = body,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MutedSlate
        )
    }
}
