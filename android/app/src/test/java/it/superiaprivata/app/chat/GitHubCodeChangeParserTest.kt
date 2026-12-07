package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubCodeChangeParserTest {
    @Test fun parsesMultipleExplicitFileBlocks() {
        val response = """
            Ecco i file.
            @@@FILE: app/src/Main.kt@@@
            package demo
            fun main() = Unit
            @@@END_FILE@@@
            @@@FILE: README.md@@@
            # Demo
            @@@END_FILE@@@
        """.trimIndent()
        val files = GitHubCodeChangeParser.parse(response)
        assertEquals(listOf("app/src/Main.kt", "README.md"), files.map { it.path })
        assertEquals("package demo\nfun main() = Unit\n", files.first().content)
    }

    @Test fun rejectsTraversalAndDuplicatePaths() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse("@@@FILE: ../secret.txt@@@\nx\n@@@END_FILE@@@")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse(
                "@@@FILE: README.md@@@\na\n@@@END_FILE@@@\n@@@FILE: README.md@@@\nb\n@@@END_FILE@@@"
            )
        }
    }

    @Test fun rejectsCredentialsAndUnmarkedCode() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse("@@@FILE: app/release.jks@@@\nsecret\n@@@END_FILE@@@")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse("fun main() = Unit")
        }
    }
    @Test fun rejectsEnvironmentFilesAndMoreThanTwentyFiles() {
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse("@@@FILE: .env@@@\\nTOKEN=hidden\\n@@@END_FILE@@@")
        }
        val tooManyFiles = (1..21).joinToString("\\n") { index ->
            "@@@FILE: file$index.txt@@@\\ncontent\\n@@@END_FILE@@@"
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubCodeChangeParser.parse(tooManyFiles)
        }
    }

}
