package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubRepositoryClientTest {
    @Test fun validatesRepositoryAndBranchNames() {
        assertEquals("owner/repo", GitHubRepositoryClient.validateRepositoryFullName("owner/repo"))
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateRepositoryFullName("owner/repo/extra")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateRepositoryName("../private")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateBranchName("feature/../../main")
        }
        GitHubRepositoryClient.validateBranchName("feature/superia-builder")
    }

    @Test fun rejectsTraversalAndAbsoluteFilePaths() {
        GitHubRepositoryClient.validateFilePath("app/src/Main.kt")
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateFilePath("../secrets.txt")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateFilePath("/absolute/file")
        }
        assertThrows(IllegalArgumentException::class.java) {
            GitHubRepositoryClient.validateFilePath("src\\\\unsafe.kt")
        }
    }
}
