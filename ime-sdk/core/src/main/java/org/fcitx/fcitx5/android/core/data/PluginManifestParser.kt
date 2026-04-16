/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.core.data

import org.fcitx.fcitx5.android.utils.isJavaIdentifier
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

internal data class PluginManifest(
    val apiVersion: String,
    val domain: String?,
    val description: String,
    val hasService: Boolean
)

internal sealed interface PluginManifestParseResult {
    data class Accepted(val manifest: PluginManifest) : PluginManifestParseResult

    data class Rejected(val reason: PluginLoadFailed) : PluginManifestParseResult
}

internal fun parsePluginManifest(
    parser: XmlPullParser,
    resolveStringResource: (String) -> String? = { null }
): PluginManifestParseResult {
    var eventType = parser.eventType
    var domain: String? = null
    var apiVersion: String? = null
    var description: String? = null
    var hasService = false
    var text: String? = null

    while (eventType != XmlPullParser.END_DOCUMENT) {
        when (eventType) {
            XmlPullParser.TEXT -> text = parser.text
            XmlPullParser.END_TAG -> when (parser.name) {
                "apiVersion" -> apiVersion = text
                "domain" -> domain = text
                "description" -> description = text
                "hasService" -> hasService = text?.lowercase() == "true"
            }
        }
        eventType = parser.next()
    }

    if (description?.startsWith("@string/") == true) {
        val resourceName = description.substring(8)
        if (resourceName.isJavaIdentifier()) {
            resolveStringResource(resourceName)?.let { description = it }
        }
    }

    return if (apiVersion != null && description != null) {
        if (PluginDescriptor.pluginAPI == apiVersion) {
            PluginManifestParseResult.Accepted(
                PluginManifest(
                    apiVersion = apiVersion,
                    domain = domain,
                    description = description,
                    hasService = hasService
                )
            )
        } else {
            PluginManifestParseResult.Rejected(
                PluginLoadFailed.PluginAPIIncompatible(apiVersion)
            )
        }
    } else {
        PluginManifestParseResult.Rejected(PluginLoadFailed.PluginDescriptorParseError)
    }
}

internal fun parsePluginManifestXml(
    rawXml: String,
    resolveStringResource: (String) -> String? = { null }
): PluginManifestParseResult {
    val document = DocumentBuilderFactory.newInstance()
        .newDocumentBuilder()
        .parse(ByteArrayInputStream(rawXml.toByteArray()))
    val root = document.documentElement

    fun textContent(tagName: String): String? =
        root.getElementsByTagName(tagName)
            .item(0)
            ?.textContent

    val apiVersion = textContent("apiVersion")
    val domain = textContent("domain")
    var description = textContent("description")
    val hasService = textContent("hasService")?.lowercase() == "true"

    if (description?.startsWith("@string/") == true) {
        val resourceName = description.substring(8)
        if (resourceName.isJavaIdentifier()) {
            resolveStringResource(resourceName)?.let { description = it }
        }
    }

    return if (apiVersion != null && description != null) {
        if (PluginDescriptor.pluginAPI == apiVersion) {
            PluginManifestParseResult.Accepted(
                PluginManifest(
                    apiVersion = apiVersion,
                    domain = domain,
                    description = description,
                    hasService = hasService
                )
            )
        } else {
            PluginManifestParseResult.Rejected(
                PluginLoadFailed.PluginAPIIncompatible(apiVersion)
            )
        }
    } else {
        PluginManifestParseResult.Rejected(PluginLoadFailed.PluginDescriptorParseError)
    }
}
