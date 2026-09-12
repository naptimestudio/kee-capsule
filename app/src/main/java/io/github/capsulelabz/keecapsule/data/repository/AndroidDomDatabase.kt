package io.github.capsulelabz.keecapsule.data.repository

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.util.Date
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.apache.commons.codec.binary.Base64
import org.linguafranca.pwdb.Credentials
import org.linguafranca.pwdb.kdbx.Helpers
import org.linguafranca.pwdb.kdbx.KdbxHeader
import org.linguafranca.pwdb.kdbx.KdbxSerializer
import org.linguafranca.pwdb.kdbx.KdbxStreamFormat
import org.linguafranca.pwdb.kdbx.dom.DomDatabaseWrapper
import org.linguafranca.pwdb.security.StreamEncryptor
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node

object AndroidDomDatabase {
    fun load(credentials: Credentials, inputStream: InputStream): DomDatabaseWrapper = DomDatabaseWrapper.load(credentials, inputStream)

    /**
     * Android-optimized, non-blocking save that bypasses Android's broken DocumentImpl.cloneNode
     * and uses a single-pass DOM traversal instead of multiple slow XPath evaluations.
     */
    fun save(database: DomDatabaseWrapper, credentials: Credentials, outputStream: OutputStream) {
        val field = DomDatabaseWrapper::class.java.getDeclaredField("document").apply { isAccessible = true }
        val originalDoc = field.get(database) as Document

        // 1. Clone XML cleanly via in-memory stream
        val copyDoc = cloneDocument(originalDoc)

        val streamFormat = database.streamFormat as? KdbxStreamFormat ?: KdbxStreamFormat(KdbxHeader(4))
        val header = streamFormat.streamConfiguration ?: KdbxHeader(4)
        val encryptor = header.streamEncryptor

        // 2. Fast single-pass DOM traversal: encrypt protected properties and format timestamps
        processDomNode(copyDoc.documentElement, encryptor, database)

        // 3. Serialize copyDoc to XML bytes
        val xmlByteOut = ByteArrayOutputStream()
        val transformer =
            TransformerFactory.newInstance().newTransformer().apply {
                setOutputProperty(OutputKeys.INDENT, "yes")
            }
        transformer.transform(DOMSource(copyDoc), StreamResult(xmlByteOut))
        val rawXmlBytes = xmlByteOut.toByteArray()

        // 4. Encrypt with KDBX envelope
        if (header.version == 3) {
            header.headerHash = rawXmlBytes.take(32).toByteArray()
        }

        KdbxSerializer.createEncryptedOutputStream(credentials, header, outputStream).use { encryptedStream ->
            encryptedStream.write(rawXmlBytes)
            encryptedStream.flush()
        }
        database.isDirty = false
    }

    private fun cloneDocument(doc: Document): Document {
        val out = ByteArrayOutputStream()
        val transformer = TransformerFactory.newInstance().newTransformer()
        transformer.transform(DOMSource(doc), StreamResult(out))

        val factory =
            DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                try {
                    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                } catch (_: Exception) {
                    // Ignore if feature unsupported on specific Android OEM runtime
                }
            }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(out.toByteArray()))
    }

    /**
     * Traverses the DOM tree in a single linear pass (O(N)), avoiding repeated XPath overhead on Android.
     */
    private fun processDomNode(node: Node, encryptor: StreamEncryptor, database: DomDatabaseWrapper) {
        if (node.nodeType == Node.ELEMENT_NODE) {
            val element = node as Element
            val name = element.nodeName

            if (name == "Entry") {
                processEntryStrings(element, encryptor, database)
            } else if (name.endsWith("Changed") || name.endsWith("Time")) {
                formatDateElement(element)
            }
        }

        var child = node.firstChild
        while (child != null) {
            processDomNode(child, encryptor, database)
            child = child.nextSibling
        }
    }

    private fun processEntryStrings(entryElement: Element, encryptor: StreamEncryptor, database: DomDatabaseWrapper) {
        var child = entryElement.firstChild
        while (child != null) {
            if (child.nodeType == Node.ELEMENT_NODE && child.nodeName == "String") {
                val stringEl = child as Element
                var key: String? = null
                var valueEl: Element? = null

                var subChild = stringEl.firstChild
                while (subChild != null) {
                    if (subChild.nodeType == Node.ELEMENT_NODE) {
                        if (subChild.nodeName == "Key") {
                            key = subChild.textContent
                        } else if (subChild.nodeName == "Value") {
                            valueEl = subChild as Element
                        }
                    }
                    subChild = subChild.nextSibling
                }

                if (key != null && valueEl != null) {
                    val isExplicitlyProtected = valueEl.getAttribute("Protected").equals("True", ignoreCase = true)
                    val isDefaultProtected = database.shouldProtect(key)

                    if (isExplicitlyProtected || isDefaultProtected) {
                        valueEl.setAttribute("Protected", "True")
                        val decrypted = valueEl.textContent ?: ""
                        val encrypted = encryptor.encrypt(decrypted.toByteArray(Charsets.UTF_8))
                        val base64 = String(Base64.encodeBase64(encrypted))
                        valueEl.textContent = base64
                    }
                }
            }
            child = child.nextSibling
        }
    }

    private fun formatDateElement(element: Element) {
        val time = element.textContent ?: return
        if (time.isEmpty()) return

        val date: Date =
            if (time == "\${creationDate}") {
                Date.from(Instant.now())
            } else {
                try {
                    Helpers.toDate(time)
                } catch (_: Exception) {
                    return
                }
            }
        element.textContent = Helpers.fromDate(date)
    }
}
