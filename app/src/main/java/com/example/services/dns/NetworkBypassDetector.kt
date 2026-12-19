package com.example.services.dns

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import java.util.Locale

data class NetworkBypassReport(
    val privateDnsMode: String,
    val privateDnsSpecifier: String?,
    val isPrivateDnsBypassing: Boolean,
    val isExternalVpnActive: Boolean,
    val summary: String,
    val recommendation: String?
) {
    val hasActiveBypass: Boolean
        get() = isPrivateDnsBypassing || isExternalVpnActive
}

/**
 * Lightweight, zero-polling detector for Android Private DNS overrides and competing VPN apps
 * that can route DNS queries around Sheildlenz Safe DNS.
 */
object NetworkBypassDetector {

    private val SAFE_PRIVATE_DNS_HOST_KEYWORDS = listOf(
        "family.cloudflare-dns.com",
        "family-filter-dns.cleanbrowsing.org",
        "adult-filter-dns.cleanbrowsing.org",
        "family.adguard-dns.com",
        "dns-family.adguard.com",
        "family.dns.mullvad.net",
        "family.canadianshield.cira.ca",
        "familyshield.opendns.com",
        "freedns.controld.com"
    )

    fun inspect(context: Context, isSafeDnsTunnelActive: Boolean): NetworkBypassReport {
        val resolver = context.contentResolver
        val mode = runCatching {
            Settings.Global.getString(resolver, "private_dns_mode")
        }.getOrNull()
        val specifier = runCatching {
            Settings.Global.getString(resolver, "private_dns_specifier")
        }.getOrNull()

        val hasVpnTransport = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching false
            val activeNet = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(activeNet) ?: return@runCatching false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }.getOrDefault(false)

        return evaluateBypassStatus(
            privateDnsMode = mode,
            privateDnsSpecifier = specifier,
            hasSystemVpnTransport = hasVpnTransport,
            isSafeDnsTunnelActive = isSafeDnsTunnelActive
        )
    }

    fun evaluateBypassStatus(
        privateDnsMode: String?,
        privateDnsSpecifier: String?,
        hasSystemVpnTransport: Boolean,
        isSafeDnsTunnelActive: Boolean
    ): NetworkBypassReport {
        val cleanMode = privateDnsMode?.trim()?.lowercase(Locale.US).orEmpty().ifBlank { "opportunistic" }
        val cleanHost = privateDnsSpecifier?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }

        val isCustomHost = cleanMode == "hostname" && cleanHost != null
        val isHostFamilySafe = cleanHost != null && SAFE_PRIVATE_DNS_HOST_KEYWORDS.any { safe ->
            cleanHost == safe || cleanHost.endsWith(".$safe")
        }
        val isPrivateDnsBypassing = isCustomHost && !isHostFamilySafe
        val isExternalVpnActive = hasSystemVpnTransport && !isSafeDnsTunnelActive

        val summary = when {
            isExternalVpnActive && isPrivateDnsBypassing ->
                "External VPN active & Private DNS ($cleanHost) bypasses Safe DNS."
            isExternalVpnActive ->
                "Another VPN app is active and may route around Safe DNS."
            isPrivateDnsBypassing ->
                "Custom Private DNS ($cleanHost) overrides Safe DNS filtering."
            isCustomHost && isHostFamilySafe ->
                "Private DNS uses a family-safe resolver ($cleanHost)."
            else ->
                "No Private DNS or competing VPN bypass detected."
        }

        val recommendation = when {
            isExternalVpnActive -> "Disable the other VPN app in Android Settings so Safe DNS stays active."
            isPrivateDnsBypassing -> "Set Private DNS to Off or Automatic so Sheildlenz filters queries."
            else -> null
        }

        return NetworkBypassReport(
            privateDnsMode = cleanMode,
            privateDnsSpecifier = cleanHost,
            isPrivateDnsBypassing = isPrivateDnsBypassing,
            isExternalVpnActive = isExternalVpnActive,
            summary = summary,
            recommendation = recommendation
        )
    }
}
