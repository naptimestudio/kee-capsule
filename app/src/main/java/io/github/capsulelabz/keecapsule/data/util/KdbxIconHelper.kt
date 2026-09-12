package io.github.capsulelabz.keecapsule.data.util

import android.util.Base64
import java.nio.ByteBuffer
import java.util.UUID
import javax.xml.xpath.XPathConstants
import javax.xml.xpath.XPathFactory
import org.linguafranca.pwdb.Entry
import org.linguafranca.pwdb.Group
import org.linguafranca.pwdb.kdbx.dom.DomDatabaseWrapper
import org.linguafranca.pwdb.kdbx.dom.DomEntryWrapper
import org.linguafranca.pwdb.kdbx.dom.DomGroupWrapper
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.w3c.dom.NodeList

object KdbxIconHelper {
    fun getCustomIcons(database: DomDatabaseWrapper): Map<UUID, ByteArray> {
        val icons = mutableMapOf<UUID, ByteArray>()
        try {
            val field = DomDatabaseWrapper::class.java.getDeclaredField("document").apply { isAccessible = true }
            val doc = field.get(database) as? Document ?: return icons

            val xpath = XPathFactory.newInstance().newXPath()
            val nodes = xpath.evaluate("//Meta/CustomIcons/Icon", doc, XPathConstants.NODESET) as NodeList

            for (i in 0 until nodes.length) {
                val iconElement = nodes.item(i) as Element
                val uuidString = xpath.evaluate("UUID", iconElement)
                val dataString = xpath.evaluate("Data", iconElement)

                if (uuidString.isNotEmpty() && dataString.isNotEmpty()) {
                    val uuid = uuidFromBase64(uuidString)
                    val data = Base64.decode(dataString, Base64.DEFAULT)
                    icons[uuid] = data
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return icons
    }

    private fun uuidFromBase64(base64: String): UUID {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val bb = ByteBuffer.wrap(bytes)
        return UUID(bb.long, bb.long)
    }

    private fun getDirectChildIcon(parent: Element): String? {
        var child = parent.firstChild
        while (child != null) {
            if (child.nodeType == Node.ELEMENT_NODE && child.nodeName == "CustomIconUUID") {
                return child.textContent
            }
            child = child.nextSibling
        }
        return null
    }

    fun getEntryIconUuid(entry: Entry<*, *, *, *>): UUID? {
        return try {
            if (entry is DomEntryWrapper) {
                val field = DomEntryWrapper::class.java.getDeclaredField("element").apply { isAccessible = true }
                val element = field.get(entry) as Element

                val uuidString = getDirectChildIcon(element)
                if (!uuidString.isNullOrEmpty()) {
                    return uuidFromBase64(uuidString)
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun getGroupIconUuid(group: Group<*, *, *, *>): UUID? {
        return try {
            if (group is DomGroupWrapper) {
                val field = DomGroupWrapper::class.java.getDeclaredField("element").apply { isAccessible = true }
                val element = field.get(group) as Element

                val uuidString = getDirectChildIcon(element)
                if (!uuidString.isNullOrEmpty()) {
                    return uuidFromBase64(uuidString)
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }
}
