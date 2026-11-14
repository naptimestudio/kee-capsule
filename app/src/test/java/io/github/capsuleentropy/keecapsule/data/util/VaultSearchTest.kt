package io.github.capsuleentropy.keecapsule.data.util

import app.keemobile.kotpass.constants.BasicField
import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.Entry
import app.keemobile.kotpass.models.EntryFields
import app.keemobile.kotpass.models.EntryValue
import app.keemobile.kotpass.models.Group
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class VaultSearchTest {

    private fun entry(
        title: String,
        userName: String = "",
        url: String = "",
        password: String = "",
        notes: String = "",
    ) = Entry(
        uuid = UUID.randomUUID(),
        fields = EntryFields.createDefault() + listOf(
            BasicField.Title() to EntryValue.Plain(title),
            BasicField.UserName() to EntryValue.Plain(userName),
            BasicField.Password() to EntryValue.Encrypted(EncryptedValue.fromString(password)),
            BasicField.Url() to EntryValue.Plain(url),
            BasicField.Notes() to EntryValue.Plain(notes),
        ),
    )

    private fun group(name: String, groups: List<Group> = emptyList(), entries: List<Entry> = emptyList()) =
        Group(uuid = UUID.randomUUID(), name = name, groups = groups, entries = entries)

    private fun titles(hits: List<VaultSearchHit>) = hits.map { it.entry?.fields?.title?.content ?: it.group!!.name }

    @Test
    fun search_matchesTitleUsernameAndUrl_ignoringCase() {
        val root = group(
            "Root",
            entries = listOf(
                entry("GitHub"),
                entry("Mail", userName = "me@github.com"),
                entry("Work SSO", url = "https://GITHUB.com/org"),
                entry("Bank"),
            ),
        )

        assertEquals(listOf("GitHub", "Mail", "Work SSO"), titles(VaultSearch.search(root, "gitHub", null)))
    }

    @Test
    fun search_neverMatchesPassword() {
        val root = group("Root", entries = listOf(entry("Bank", password = "hunter2")))

        assertTrue(VaultSearch.search(root, "hunter2", null).isEmpty())
    }

    @Test
    fun `a word only in a custom field is not found`() {
        val withField = entry("Bank")
        val root = group(
            "Root",
            entries = listOf(
                withField.copy(
                    fields = withField.fields + listOf(
                        "PIN" to EntryValue.Plain("tangerine"),
                        "Answer" to EntryValue.Encrypted(EncryptedValue.fromString("marmalade")),
                    ),
                ),
            ),
        )

        assertTrue(VaultSearch.search(root, "tangerine", null).isEmpty())
        assertTrue(VaultSearch.search(root, "marmalade", null).isEmpty())
    }

    @Test
    fun search_neverMatchesNotes() {
        val root = group("Root", entries = listOf(entry("Bank", notes = "recovery code 1234")))

        assertTrue(VaultSearch.search(root, "recovery", null).isEmpty())
    }

    @Test
    fun search_matchesGroupNames_butNeverTheRoot() {
        val root = group("Personal", groups = listOf(group("Personal Email")))

        assertEquals(listOf("Personal Email"), titles(VaultSearch.search(root, "personal", null)))
    }

    @Test
    fun search_skipsRecycleBin_onlyWhenGiven() {
        val bin = group("Recycle Bin", entries = listOf(entry("Old GitHub")))
        val root = group("Root", groups = listOf(bin), entries = listOf(entry("GitHub")))

        assertEquals(listOf("GitHub"), titles(VaultSearch.search(root, "github", bin.uuid)))
        assertEquals(listOf("GitHub", "Old GitHub"), titles(VaultSearch.search(root, "github", null)))
    }

    @Test
    fun search_reportsPathAndParentOfNestedEntry() {
        val email = group("Email", entries = listOf(entry("Gmail")))
        val personal = group("Personal", groups = listOf(email))
        val root = group("Root", groups = listOf(personal))

        val hit = VaultSearch.search(root, "gmail", null).single()

        assertEquals(email.uuid, hit.parentUuid)
        assertEquals(listOf("Root", "Personal", "Email"), hit.path.map { it.name })
    }

    @Test
    fun search_returnsGroupsBeforeEntries() {
        val root = group("Root", entries = listOf(entry("Games")), groups = listOf(group("Games")))

        val hits = VaultSearch.search(root, "games", null)

        assertTrue(hits[0].group != null)
        assertTrue(hits[1].entry != null)
    }

    @Test
    fun `the one-time code key is not found`() {
        val withOtp = entry("Bank")
        val root = group(
            "Root",
            entries = listOf(
                withOtp.copy(
                    fields = withOtp.fields + listOf(
                        "otp" to EntryValue.Encrypted(
                            EncryptedValue.fromString("otpauth://totp/Bank:me?secret=JBSWY3DPEHPK3PXP"),
                        ),
                    ),
                ),
            ),
        )

        assertTrue(VaultSearch.search(root, "JBSWY3DPEHPK3PXP", null).isEmpty())
        assertTrue(VaultSearch.search(root, "otpauth", null).isEmpty())
    }

    @Test
    fun search_blankQuery_returnsNothing() {
        val root = group("Root", entries = listOf(entry("GitHub")))

        assertTrue(VaultSearch.search(root, "   ", null).isEmpty())
    }
}
