package com.example.security.bridge

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.example.di.AegisContainer

/**
 * Read-only signature-protected ContentProvider allowing the standalone SakeAura app
 * (com.ahsantcr.sakeaura, signed by the same author certificate) to sync Sheildlenz's
 * active safety rules, blocklists, and Guardian lockdown state.
 */
class SakeAuraPolicyProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val ctx = context?.applicationContext ?: return null
        val prefs = AegisContainer.getInstance(ctx).preferences
        val policyJson = prefs.exportPolicyJson()
        val lockdownActive = if (prefs.isLockdownActive()) 1 else 0
        val masterPower = if (prefs.masterPowerEnabled.value) 1 else 0

        return MatrixCursor(arrayOf("policy_json", "lockdown_active", "master_power_enabled")).apply {
            addRow(arrayOf<Any>(policyJson, lockdownActive, masterPower))
        }
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.item/vnd.com.ahsan.tcr.sheildlenz.sakeaurapolicy"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
