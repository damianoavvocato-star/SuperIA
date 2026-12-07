package it.superiaprivata.app.chat

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class GitHubRepository(
    val fullName: String,
    val name: String,
    val owner: String,
    val defaultBranch: String,
    val isPrivate: Boolean,
    val htmlUrl: String
)

data class GitHubWorkflowRun(
    val id: Long,
    val status: String,
    val conclusion: String?,
    val htmlUrl: String
)

/** Minimal HTTPS GitHub API client. All writes are explicit calls; nothing is pushed implicitly. */
object GitHubRepositoryClient {
    private const val API_BASE = "https://api.github.com"

    suspend fun listRepositories(token: String): List<GitHubRepository> = withContext(Dispatchers.IO) {
        val array = JSONArray(request("GET", "/user/repos?per_page=100&sort=updated", token))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val owner = item.getJSONObject("owner").getString("login")
            GitHubRepository(
                fullName = item.getString("full_name"),
                name = item.getString("name"),
                owner = owner,
                defaultBranch = item.optString("default_branch").ifBlank { "main" },
                isPrivate = item.optBoolean("private", false),
                htmlUrl = item.getString("html_url")
            )
        }
    }

    suspend fun createPublicRepository(
        token: String,
        name: String,
        description: String
    ): GitHubRepository = withContext(Dispatchers.IO) {
        validateRepositoryName(name)
        val body = JSONObject()
            .put("name", name)
            .put("description", description.take(350))
            .put("private", false)
            .put("auto_init", true)
        val result = JSONObject(request("POST", "/user/repos", token, body))
        val owner = result.getJSONObject("owner").getString("login")
        GitHubRepository(
            fullName = result.getString("full_name"),
            name = result.getString("name"),
            owner = owner,
            defaultBranch = result.optString("default_branch").ifBlank { "main" },
            isPrivate = result.optBoolean("private", false),
            htmlUrl = result.getString("html_url")
        )
    }

    suspend fun createBranch(
        token: String,
        repositoryFullName: String,
        branchName: String,
        baseBranch: String
    ) = withContext(Dispatchers.IO) {
        val repo = validateRepositoryFullName(repositoryFullName)
        validateBranchName(branchName)
        validateBranchName(baseBranch)
        val reference = JSONObject(
            request("GET", "/repos/$repo/git/ref/heads/" + encodePath(baseBranch), token)
        )
        val baseSha = reference.getJSONObject("object").getString("sha")
        val body = JSONObject()
            .put("ref", "refs/heads/$branchName")
            .put("sha", baseSha)
        request("POST", "/repos/$repo/git/refs", token, body)
    }

    suspend fun getFileSha(
        token: String,
        repositoryFullName: String,
        path: String,
        branch: String
    ): String? = withContext(Dispatchers.IO) {
        val repo = validateRepositoryFullName(repositoryFullName)
        validateFilePath(path)
        validateBranchName(branch)
        val response = requestAllowNotFound(
            "GET",
            "/repos/$repo/contents/" + encodePath(path) + "?ref=" + encode(branch),
            token
        ) ?: return@withContext null
        JSONObject(response).optString("sha").takeIf { it.isNotBlank() }
    }

    suspend fun writeFile(
        token: String,
        repositoryFullName: String,
        branch: String,
        path: String,
        content: String,
        commitMessage: String,
        existingFileSha: String? = null
    ) = withContext(Dispatchers.IO) {
        val repo = validateRepositoryFullName(repositoryFullName)
        validateBranchName(branch)
        validateFilePath(path)
        require(content.toByteArray(Charsets.UTF_8).size <= MAX_FILE_BYTES) {
            "Il file supera il limite di 800 KB per singola scrittura."
        }
        require(commitMessage.isNotBlank() && commitMessage.length <= 180) {
            "Messaggio di commit non valido."
        }
        val body = JSONObject()
            .put("message", commitMessage)
            .put("content", Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            .put("branch", branch)
        existingFileSha?.let { sha ->
            require(sha.matches(Regex("^[a-fA-F0-9]{40,64}$"))) { "SHA file non valido." }
            body.put("sha", sha)
        }
        request("PUT", "/repos/$repo/contents/" + encodePath(path), token, body)
    }

    suspend fun dispatchWorkflow(
        token: String,
        repositoryFullName: String,
        workflowFile: String,
        branch: String
    ) = withContext(Dispatchers.IO) {
        val repo = validateRepositoryFullName(repositoryFullName)
        validateBranchName(branch)
        require(workflowFile.matches(Regex("^[A-Za-z0-9._-]{1,120}\\.(yml|yaml)$", RegexOption.IGNORE_CASE))) {
            "Nome workflow non valido."
        }
        val body = JSONObject().put("ref", branch)
        request("POST", "/repos/$repo/actions/workflows/" + encode(workflowFile) + "/dispatches", token, body)
    }

    suspend fun latestWorkflowRun(
        token: String,
        repositoryFullName: String,
        workflowFile: String,
        branch: String
    ): GitHubWorkflowRun? = withContext(Dispatchers.IO) {
        val repo = validateRepositoryFullName(repositoryFullName)
        validateBranchName(branch)
        require(workflowFile.matches(Regex("^[A-Za-z0-9._-]{1,120}\\.(yml|yaml)$", RegexOption.IGNORE_CASE))) {
            "Nome workflow non valido."
        }
        val result = JSONObject(
            request(
                "GET",
                "/repos/$repo/actions/workflows/" + encode(workflowFile) + "/runs?branch=" + encode(branch) + "&per_page=1",
                token
            )
        )
        val runs = result.optJSONArray("workflow_runs") ?: return@withContext null
        if (runs.length() == 0) return@withContext null
        val run = runs.getJSONObject(0)
        GitHubWorkflowRun(
            id = run.getLong("id"),
            status = run.getString("status"),
            conclusion = run.optString("conclusion").takeIf { it.isNotBlank() && it != "null" },
            htmlUrl = run.getString("html_url")
        )
    }

    fun validateRepositoryFullName(value: String): String {
        require(value.matches(Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$"))) {
            "Nome repository non valido."
        }
        return value
    }

    fun validateRepositoryName(value: String) {
        require(value.matches(Regex("^[A-Za-z0-9_.-]{1,100}$")) && value !in setOf(".", "..")) {
            "Nome repository non valido."
        }
    }

    fun validateBranchName(value: String) {
        require(
            value.matches(Regex("^[A-Za-z0-9._/-]{1,120}$")) &&
                !value.startsWith("/") && !value.endsWith("/") &&
                !value.endsWith(".") && !value.contains("..") &&
                !value.contains("//") && !value.contains("@{")
        ) { "Nome branch non valido." }
    }

    fun validateFilePath(value: String) {
        require(
            value.isNotBlank() && value.length <= 240 &&
                !value.startsWith("/") && !value.contains("\\") &&
                value.split("/").none { it.isBlank() || it == "." || it == ".." }
        ) { "Percorso file non valido." }
    }

    private fun request(
        method: String,
        path: String,
        token: String,
        body: JSONObject? = null
    ): String = requestAllowNotFound(method, path, token, body)
        ?: throw IllegalStateException("Risorsa GitHub non trovata (HTTP 404).")

    private fun requestAllowNotFound(
        method: String,
        path: String,
        token: String,
        body: JSONObject? = null
    ): String? {
        require(token.isNotBlank()) { "Collega GitHub prima di eseguire questa operazione." }
        require(path.startsWith("/") && !path.startsWith("//")) { "Percorso API GitHub non valido." }
        val connection = URL("$API_BASE$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 25_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            if (status == 404) return null
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val detail = runCatching { JSONObject(response).optString("message") }.getOrNull().orEmpty()
                throw IllegalStateException(
                    when (status) {
                        401 -> "GitHub ha rifiutato il token. Ricollega l'account."
                        403 -> "GitHub ha negato l'operazione: controlla permessi e limiti API."
                        409 -> "Conflitto GitHub: aggiorna il branch e riprova."
                        422 -> "GitHub non ha accettato i dati: verifica nome, branch e file."
                        else -> "Operazione GitHub fallita (HTTP $status). " + detail.take(180)
                    }
                )
            }
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun encodePath(value: String): String = value.split("/").joinToString("/") { encode(it) }
    private fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8.name())

    private const val MAX_FILE_BYTES = 800 * 1024
}
