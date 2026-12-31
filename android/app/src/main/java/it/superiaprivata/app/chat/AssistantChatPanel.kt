package it.superiaprivata.app.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Divider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.superiaprivata.app.agent.AgentPersistentStore
import it.superiaprivata.app.documents.DocumentTextExtractor
import it.superiaprivata.app.documents.LocalDocumentContextBuilder
import it.superiaprivata.app.documents.LocalDocumentRepository
import it.superiaprivata.app.multimedia.MediaAssetSource
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaAssetState
import it.superiaprivata.app.multimedia.MediaKind
import it.superiaprivata.app.multimedia.MediaWorkspaceRepository
import it.superiaprivata.app.multimedia.AiHordeRoutedProvider
import it.superiaprivata.app.multimedia.AiHordeImageProvider
import it.superiaprivata.app.multimedia.MediaAiOperation
import it.superiaprivata.app.multimedia.MediaAiOrchestrator
import it.superiaprivata.app.multimedia.MediaAiOrchestrationResult
import it.superiaprivata.app.multimedia.MediaAiRequest
import it.superiaprivata.app.editor.EditorClip
import it.superiaprivata.app.editor.EditorMediaKind
import it.superiaprivata.app.editor.EditorProject
import it.superiaprivata.app.editor.EditorTrack
import it.superiaprivata.app.editor.EditorTimelineScreen
import it.superiaprivata.app.editor.PhotoEditorScreen
import it.superiaprivata.app.editor.InpaintingMaskEditor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale


private suspend fun loadChatDocumentImages(
    context: android.content.Context,
    workspaceId: String,
    assets: List<MediaAsset>
): List<ChatDocumentImage> = withContext(Dispatchers.IO) {
    val candidates = assets.filter {
        it.workspaceId == workspaceId &&
            it.state == MediaAssetState.READY &&
            it.mimeType in setOf("image/jpeg", "image/png")
    }.take(10)
    val repository = MediaWorkspaceRepository(context, workspaceId)
    var totalBytes = 0L
    candidates.map { asset ->
        val bytes = repository.openDecrypted(asset.id).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                totalBytes += count
                require(count <= 12L * 1024L * 1024L && totalBytes <= 32L * 1024L * 1024L) {
                    "Le immagini superano il limite complessivo di 32 MB per il documento."
                }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        ChatDocumentImage("immagine-${asset.id}", asset.mimeType, bytes)
    }
}

@Composable
fun AssistantChatPanel(
    documentContext: String? = null,
    documentContextWorkspaceId: String? = null,
    modifier: Modifier = Modifier,
    openRouterCallbackStatus: String? = null,
    onWorkspaceChanged: (String) -> Unit = {},
    onWorkspaceDeleted: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var speechReady by remember { mutableStateOf(false) }
    var speakingMessageId by remember { mutableStateOf<Long?>(null) }
    var pendingSpeech by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var speechError by remember { mutableStateOf<String?>(null) }
    val speechEngine = remember(context) {
        TextToSpeech(context.applicationContext) { status ->
            speechReady = status == TextToSpeech.SUCCESS
            if (status != TextToSpeech.SUCCESS) {
                speechError = "Lettura vocale non disponibile: controlla il motore vocale Android."
            }
        }
    }
    DisposableEffect(speechEngine) {
        speechEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit

            override fun onDone(utteranceId: String?) {
                if (utteranceId?.endsWith("-last") == true) {
                    Handler(Looper.getMainLooper()).post { speakingMessageId = null }
                }
            }

            override fun onError(utteranceId: String?) {
                Handler(Looper.getMainLooper()).post {
                    speakingMessageId = null
                    speechError = "La lettura vocale si è interrotta. Riprova."
                }
            }
        })
        onDispose {
            speechEngine.stop()
            speechEngine.shutdown()
        }
    }

    fun speakMessage(messageId: Long, markdown: String) {
        if (speakingMessageId == messageId) {
            speechEngine.stop()
            speakingMessageId = null
            return
        }
        if (!speechReady) {
            speechError = "Motore vocale Android non ancora pronto."
            return
        }
        speechEngine.stop()
        speechError = null
        val languageStatus = speechEngine.setLanguage(Locale.forLanguageTag("it-IT"))
        if (languageStatus == TextToSpeech.LANG_MISSING_DATA ||
            languageStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
            speechError = "Voce italiana non disponibile sul dispositivo. Installa una voce italiana nelle impostazioni Android."
            return
        }
        speechEngine.setSpeechRate(1.0f)
        val chunks = ChatSpeechText.chunks(markdown)
        if (chunks.isEmpty()) {
            speechError = "Questo messaggio non contiene testo leggibile."
            return
        }
        for ((index, chunk) in chunks.withIndex()) {
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val utteranceId = "superia-$messageId-${if (index == chunks.lastIndex) "last" else index}"
            if (speechEngine.speak(chunk, queueMode, Bundle(), utteranceId) == TextToSpeech.ERROR) {
                speechEngine.stop()
                speechError = "Il motore vocale non è riuscito a leggere il messaggio."
                return
            }
        }
        speakingMessageId = messageId
    }

    LaunchedEffect(speechReady, pendingSpeech) {
        val queued = pendingSpeech
        if (speechReady && queued != null) {
            pendingSpeech = null
            speakMessage(queued.first, queued.second)
        }
    }

    val migrationResult = remember(context) {
        runCatching { ChatWorkspaceMigration.migrate(context) }
    }

    // Restore the durable agent journal as soon as the chat opens. Any task
    // left RUNNING by process death is marked interrupted and is never replayed.
    LaunchedEffect(context.applicationContext) {
        val recovery = withContext(Dispatchers.IO) {
            runCatching {
                AgentPersistentStore(context.applicationContext)
                    .recoverInterruptedTasks(System.currentTimeMillis())
            }
        }
        recovery.onSuccess { interrupted ->
            if (interrupted.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "Ripristinate ${interrupted.size} attività interrotte: controlla il risultato prima di riprovare.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.onFailure { failure ->
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    "Impossibile verificare le attività salvate: ${failure.message ?: "errore archivio"}.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val workspaceStore = remember(context) { ChatWorkspaceStore(context) }
    val projectHierarchy = remember(context) {
        context.getSharedPreferences("superia_project_hierarchy", android.content.Context.MODE_PRIVATE)
    }
    fun parentProjectId(workspaceId: String): String? =
        projectHierarchy.getString("parent_$workspaceId", null)
    val workspaceSelection = remember(context) {
        context.getSharedPreferences("superia_workspace_selection", android.content.Context.MODE_PRIVATE)
    }
    var selectedWorkspaceId by rememberSaveable {
        mutableStateOf(workspaceSelection.getString("active_workspace_id", LEGACY_WORKSPACE_ID) ?: LEGACY_WORKSPACE_ID)
    }
    var workspaces by remember(workspaceStore, migrationResult) {
        mutableStateOf(runCatching { workspaceStore.list(includeArchived = true) }.getOrDefault(emptyList()))
    }
    var workspaceTitleDraft by rememberSaveable { mutableStateOf("") }
    var renameWorkspace by rememberSaveable { mutableStateOf(false) }
    var showArchivedWorkspaces by rememberSaveable { mutableStateOf(false) }
    var confirmWorkspaceDeletion by rememberSaveable { mutableStateOf(false) }
    var pendingDeletionWorkspaceId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingWorkspace by remember { mutableStateOf(false) }
    LaunchedEffect(selectedWorkspaceId) {
        speechEngine.stop()
        speakingMessageId = null
        pendingSpeech = null
        workspaceSelection.edit().putString("active_workspace_id", selectedWorkspaceId).apply()
        onWorkspaceChanged(selectedWorkspaceId)
    }
    LaunchedEffect(workspaces) {
        if (workspaces.isNotEmpty() && workspaces.none { it.id == selectedWorkspaceId }) {
            selectedWorkspaceId = workspaces.firstOrNull { !it.archived }?.id
                ?: workspaces.first().id
        }
    }
    val activeWorkspace = workspaces.firstOrNull { it.id == selectedWorkspaceId }
    fun validParentProjectId(workspaceId: String): String? =
        parentProjectId(workspaceId)?.takeIf { parentId ->
            workspaces.any { it.id == parentId && it.kind == ChatWorkspace.Kind.PROJECT }
        }
    val historyStore = remember(context, selectedWorkspaceId) {
        ChatHistoryStore(context, selectedWorkspaceId)
    }
    val memoryWorkspaceId = validParentProjectId(selectedWorkspaceId) ?: selectedWorkspaceId
    val projectMemoryStore = remember(context, memoryWorkspaceId) {
        ChatHistoryStore(context, memoryWorkspaceId)
    }
    // Child chats resolve the same encrypted project memory store through their parent project.
    val initialHistory = remember(historyStore, migrationResult) {
        migrationResult.fold(
            onSuccess = { runCatching { historyStore.load() } },
            onFailure = { Result.failure(it) }
        )
    }
    val messages = remember(historyStore, initialHistory) {
        mutableStateListOf<ChatLine>().apply {
            addAll(initialHistory.getOrDefault(emptyList()))
        }
    }
    val connectionStore = remember(context) { OnlineConnectionStore(context) }
    val savedConnectionResult = remember(connectionStore) { runCatching { connectionStore.load() } }
    val savedConnection = savedConnectionResult.getOrDefault(OnlineConnectionConfig("", ""))
    var backendEndpoint by remember { mutableStateOf(savedConnection.endpoint) }
    var pairedEndpoint by remember { mutableStateOf(savedConnection.endpoint) }
    var backendToken by remember { mutableStateOf(savedConnection.token) }
    var pairedDeviceId by remember { mutableStateOf(savedConnection.deviceId) }
    var pairingCode by rememberSaveable { mutableStateOf("") }
    var connectionStatus by remember {
        mutableStateOf(
            savedConnectionResult.exceptionOrNull()?.message
                ?: if (savedConnection.isConfigured) {
                    "Configurazione backend caricata in modo protetto."
                } else {
                    "Collega un backend HTTPS per iniziare."
                }
        )
    }
    var checkingBackend by remember { mutableStateOf(false) }
    val githubTokenStore = remember(context) { GitHubTokenStore(context) }
    val githubPreferences = remember(context) {
        context.getSharedPreferences("superia_github_connection", android.content.Context.MODE_PRIVATE)
    }
    var githubClientId by rememberSaveable {
        mutableStateOf(githubPreferences.getString("oauth_client_id", "").orEmpty())
    }
    var githubDeviceCode by remember { mutableStateOf<GitHubDeviceCode?>(null) }
    var githubAccount by remember { mutableStateOf<String?>(null) }
    var githubConnected by remember(githubTokenStore) {
        mutableStateOf(runCatching { !githubTokenStore.load().isNullOrBlank() }.getOrDefault(false))
    }
    var githubAuthBusy by remember { mutableStateOf(false) }
    var githubStatus by remember { mutableStateOf("GitHub non collegato. Il collegamento è facoltativo.") }
    var githubRepositories by remember { mutableStateOf<List<GitHubRepository>>(emptyList()) }
    var githubRepoLoading by remember { mutableStateOf(false) }
    var githubRepoStatus by remember { mutableStateOf<String?>(null) }
    var selectedGithubRepository by rememberSaveable {
        mutableStateOf(githubPreferences.getString("selected_repository", "").orEmpty())
    }
    var newGithubRepositoryName by rememberSaveable { mutableStateOf("") }
    var newGithubRepositoryDescription by rememberSaveable { mutableStateOf("") }
    var showCreateGithubRepositoryDialog by rememberSaveable { mutableStateOf(false) }
    var pendingGithubCodeChanges by remember { mutableStateOf<List<GitHubCodeChange>?>(null) }
    var githubPreviewRepository by rememberSaveable { mutableStateOf("") }
    var githubWriteBusy by remember { mutableStateOf(false) }
    var githubWriteStatus by remember { mutableStateOf<String?>(null) }
    var githubFilesSaved by remember { mutableStateOf(false) }
    var githubSavedPaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var githubWorkingBranch by rememberSaveable { mutableStateOf("") }
    var githubWorkingRepository by rememberSaveable { mutableStateOf("") }
    var showGithubBuildConfirm by rememberSaveable { mutableStateOf(false) }
    var githubBuildBusy by remember { mutableStateOf(false) }
    var githubBuildStatus by remember { mutableStateOf<String?>(null) }
    var exitDiagnostic by remember(context) { mutableStateOf(RuntimeExitDiagnostics.read(context)) }
    var generating by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    val initialProjectMemory = remember(projectMemoryStore) {
        runCatching { projectMemoryStore.loadProjectMemory() }
    }
    var projectMemory by remember(projectMemoryStore, initialProjectMemory) {
        mutableStateOf(initialProjectMemory.getOrDefault(""))
    }
    var memorySaved by remember { mutableStateOf(false) }
    var savingMemory by remember { mutableStateOf(false) }
    var memoryError by remember(historyStore, initialProjectMemory) {
        mutableStateOf(initialProjectMemory.exceptionOrNull()?.message)
    }
    var storageError by remember { mutableStateOf(initialHistory.exceptionOrNull()?.message) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var generationError by remember { mutableStateOf<String?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openRouterCallbackStatus) {
        if (openRouterCallbackStatus != null) showSettings = true
    }
    var showMainMenu by remember { mutableStateOf(false) }
    var showProjects by rememberSaveable { mutableStateOf(false) }
    var projectSearch by rememberSaveable { mutableStateOf("") }
    var showWorkspaceActions by rememberSaveable { mutableStateOf(false) }
    var showResearchTools by rememberSaveable { mutableStateOf(false) }
    var researchQuery by rememberSaveable { mutableStateOf("") }
    var researchUrl by rememberSaveable { mutableStateOf("") }
    var researchBusy by remember { mutableStateOf(false) }
    var researchError by remember { mutableStateOf<String?>(null) }
    var webResearchResults by remember { mutableStateOf<List<WebResearchHit>>(emptyList()) }
    var scholarlyResearchResults by remember { mutableStateOf<List<ScholarlyResearchHit>>(emptyList()) }
    var crossrefResearchResults by remember { mutableStateOf<List<ReferenceResearchHit>>(emptyList()) }
    var wikipediaResearchResults by remember { mutableStateOf<List<WikipediaResearchHit>>(emptyList()) }
    var arxivResearchResults by remember { mutableStateOf<List<ArxivResearchHit>>(emptyList()) }
    var readResearchContent by remember { mutableStateOf<String?>(null) }
    var attachedDocumentContext by remember { mutableStateOf<String?>(null) }
    var attachmentStatus by remember { mutableStateOf<String?>(null) }
    var weatherForecast by remember(selectedWorkspaceId) { mutableStateOf<WeatherForecastCardData?>(null) }
    var importingDocument by remember { mutableStateOf(false) }
    var selectingDocument by remember { mutableStateOf(false) }
    var pendingDocumentWorkspaceId by remember { mutableStateOf<String?>(null) }
    var pendingMediaWorkspaceId by remember { mutableStateOf<String?>(null) }
    var showAttachmentMenu by remember { mutableStateOf(false) }
    var showTimelineEditor by rememberSaveable { mutableStateOf(false) }
    var showPhotoEditor by rememberSaveable { mutableStateOf(false) }
    var showImageGenerationDialog by rememberSaveable { mutableStateOf(false) }
    var imageGenerationPrompt by rememberSaveable { mutableStateOf("") }
    var imageGenerationDatasetConsent by rememberSaveable { mutableStateOf(false) }
    var showImageEditDialog by rememberSaveable { mutableStateOf(false) }
    var showInpaintingMaskEditor by remember { mutableStateOf(false) }
    var inpaintingSourceBitmap by remember(selectedWorkspaceId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var selectedAiMaskAssetId by rememberSaveable { mutableStateOf<String?>(null) }
    var imageEditPrompt by rememberSaveable { mutableStateOf("") }
    var selectedAiSourceAssetId by rememberSaveable { mutableStateOf<String?>(null) }
    var imageEditTransferConsent by rememberSaveable { mutableStateOf(false) }
    var imageGenerationBusy by remember { mutableStateOf(false) }
    var photoSourceBitmap by remember(selectedWorkspaceId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingPhotoExportBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var mediaAssets by remember(selectedWorkspaceId) { mutableStateOf<List<MediaAsset>>(emptyList()) }
    var editorProject by remember(selectedWorkspaceId) { mutableStateOf<EditorProject?>(null) }
    var editorSaveStatus by remember(selectedWorkspaceId) { mutableStateOf<String?>(null) }
    var editorLoadError by remember(selectedWorkspaceId) { mutableStateOf<String?>(null) }
    val editorSaveMutex = remember(historyStore) { Mutex() }
    val onlineConfigured = pairedEndpoint.isNotBlank() && backendToken.isNotBlank()
    val workspaceDocumentContext = documentContext.takeIf {
        documentContextWorkspaceId == selectedWorkspaceId
    }
    val messageListState = rememberLazyListState()

    // Handle Android Back inside SuperIA before allowing the activity to close.
    BackHandler(
        enabled = showPhotoEditor || showImageGenerationDialog || showImageEditDialog || showInpaintingMaskEditor || showTimelineEditor || showSettings || showResearchTools ||
            showArchivedWorkspaces || showWorkspaceActions || renameWorkspace ||
            showProjects || showMainMenu || showAttachmentMenu
    ) {
        when {
            showAttachmentMenu -> showAttachmentMenu = false
            showImageGenerationDialog -> if (!imageGenerationBusy) showImageGenerationDialog = false
            showImageEditDialog -> if (!imageGenerationBusy) { showImageEditDialog = false; selectedAiMaskAssetId = null }
            showInpaintingMaskEditor -> { showInpaintingMaskEditor = false; inpaintingSourceBitmap?.recycle(); inpaintingSourceBitmap = null }
            showPhotoEditor -> showPhotoEditor = false
            showMainMenu -> showMainMenu = false
            showProjects -> showProjects = false
            showTimelineEditor -> showTimelineEditor = false
            renameWorkspace -> renameWorkspace = false
            showWorkspaceActions -> showWorkspaceActions = false
            showArchivedWorkspaces -> showArchivedWorkspaces = false
            showResearchTools -> showResearchTools = false
            showSettings -> showSettings = false
        }
    }

    LaunchedEffect(selectedWorkspaceId) {
        mediaAssets = runCatching {
            withContext(Dispatchers.IO) {
                MediaWorkspaceRepository(context, selectedWorkspaceId).list()
            }
        }.getOrDefault(emptyList())
        val savedEditorResult = runCatching {
            withContext(Dispatchers.IO) { historyStore.loadEditorProject() }
        }
        editorProject = savedEditorResult.getOrNull()
        editorLoadError = savedEditorResult.exceptionOrNull()?.message
        editorSaveStatus = editorLoadError?.let { "Impossibile leggere il progetto editor: $it" }
        showTimelineEditor = false
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text) {
        if (messages.isNotEmpty()) messageListState.animateScrollToItem(messages.lastIndex)
    }

    suspend fun buildRequestMessages(
        history: List<ChatLine>,
        request: String,
        explicitlySelectedContext: String?
    ): List<ChatPromptMessage> {
        val storedDocuments = withContext(Dispatchers.IO) {
            LocalDocumentRepository(context, selectedWorkspaceId).list()
        }
        val combinedContext = listOfNotNull(explicitlySelectedContext, attachedDocumentContext)
            .filter { it.isNotBlank() }.joinToString("\n\n")
        val retrievedContext = withContext(Dispatchers.Default) {
            LocalDocumentContextBuilder.build(request, storedDocuments, combinedContext.ifBlank { null })
        }
        val isProjectChat = activeWorkspace?.kind == ChatWorkspace.Kind.PROJECT ||
            validParentProjectId(selectedWorkspaceId) != null
        return ChatPromptBuilder.buildMessages(
            history,
            request,
            documentContext = retrievedContext,
            memorySummary = projectMemory,
            systemInstruction = if (isProjectChat) {
                ChatPromptBuilder.PROJECT_BUILDER_SYSTEM_INSTRUCTION
            } else null
        )
    }
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetWorkspaceId = pendingDocumentWorkspaceId
        pendingDocumentWorkspaceId = null
        selectingDocument = false
        if (uri != null && targetWorkspaceId != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Importazione documento in corso…"
                try {
                    // Bind the import to the workspace that opened the picker.
                    val repository = LocalDocumentRepository(context, targetWorkspaceId)
                    val stored = withContext(Dispatchers.IO) {
                        repository.import(uri, DocumentTextExtractor(context))
                    }
                    if (selectedWorkspaceId == targetWorkspaceId) {
                        attachedDocumentContext = "Documento allegato alla conversazione: ${stored.title}\nContenuto estratto:\n${stored.text.take(6000)}"
                        attachmentStatus = "Allegato pronto: ${stored.title}. Il file è conservato cifrato in questo progetto."
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Importazione documento non riuscita."
                } finally {
                    importingDocument = false
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetWorkspaceId = pendingMediaWorkspaceId
        pendingMediaWorkspaceId = null
        selectingDocument = false
        if (uri != null && targetWorkspaceId != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Importazione della foto nell'archivio protetto…"
                try {
                    val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                    val imported = withContext(Dispatchers.IO) {
                        val asset = repository.import(uri, MediaAssetSource.PHOTO_PICKER)
                        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        repository.openDecrypted(asset.id).use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
                        }
                        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Il file selezionato non è un'immagine leggibile." }
                        var sample = 1
                        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                        val decoded = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
                        val bitmap = repository.openDecrypted(asset.id).use { stream ->
                            android.graphics.BitmapFactory.decodeStream(stream, null, decoded)
                        } ?: error("Impossibile decodificare la fotografia selezionata.")
                        asset to bitmap
                    }
                    if (selectedWorkspaceId == targetWorkspaceId) {
                        mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                        photoSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                        photoSourceBitmap = imported.second
                        showPhotoEditor = true
                        attachmentStatus = "Foto importata e conservata in modo cifrato. Modifica e salva la copia finale."
                    } else {
                        imported.second.recycle()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Impossibile aprire la fotografia."
                } finally {
                    importingDocument = false
                }
            }
        }
    }

    val photoExportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri: Uri? ->
        val bitmap = pendingPhotoExportBitmap
        pendingPhotoExportBitmap = null
        if (uri != null && bitmap != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Salvataggio della fotografia modificata…"
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, output)) {
                                "Codifica JPEG non riuscita."
                            }
                        } ?: error("Impossibile creare il file di destinazione.")
                    }
                    val repository = MediaWorkspaceRepository(context, selectedWorkspaceId)
                    val saved = withContext(Dispatchers.IO) {
                        repository.import(uri, MediaAssetSource.GENERATED)
                    }
                    mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                    attachmentStatus = "Foto modificata salvata e archiviata in modo cifrato (${saved.mimeType})."
                    showPhotoEditor = false
                    photoSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                    photoSourceBitmap = null
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Salvataggio della foto non riuscito."
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                    importingDocument = false
                }
            }
        } else {
            bitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    val visualMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        val targetWorkspaceId = pendingMediaWorkspaceId
        pendingMediaWorkspaceId = null
        selectingDocument = false
        if (uris.isNotEmpty() && targetWorkspaceId != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Importazione foto e video in corso…"
                try {
                    val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                    val imported = withContext(Dispatchers.IO) {
                        uris.map { uri -> repository.import(uri, MediaAssetSource.IMPORTED) }
                    }
                    if (selectedWorkspaceId == targetWorkspaceId) {
                        mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                        attachmentStatus = "${imported.size} contenuto/i multimediale/i salvato/i in modo cifrato in questa chat."
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Importazione multimediale non riuscita."
                } finally {
                    importingDocument = false
                }
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val targetWorkspaceId = pendingMediaWorkspaceId
        pendingMediaWorkspaceId = null
        selectingDocument = false
        if (uris.isNotEmpty() && targetWorkspaceId != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Importazione audio in corso…"
                try {
                    val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                    val imported = withContext(Dispatchers.IO) {
                        uris.map { uri -> repository.import(uri, MediaAssetSource.PHOTO_PICKER) }
                    }
                    if (selectedWorkspaceId == targetWorkspaceId) {
                        mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                        attachmentStatus = "${imported.size} file audio salvato/i in modo cifrato in questa chat."
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Importazione audio non riuscita."
                } finally {
                    importingDocument = false
                }
            }
        }
    }

    val allFilesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val targetWorkspaceId = pendingMediaWorkspaceId
        pendingMediaWorkspaceId = null
        selectingDocument = false
        if (uris.isNotEmpty() && targetWorkspaceId != null) {
            scope.launch {
                importingDocument = true
                attachmentStatus = "Analisi e importazione dei file in corso…"
                val importedDocuments = mutableListOf<String>()
                val storedOtherFiles = mutableListOf<String>()
                val failures = mutableListOf<String>()
                try {
                    val documentRepository = LocalDocumentRepository(context, targetWorkspaceId)
                    val mediaRepository = MediaWorkspaceRepository(context, targetWorkspaceId)
                    val extractor = DocumentTextExtractor(context)
                    withContext(Dispatchers.IO) {
                        uris.forEach { uri ->
                            try {
                                val displayName = context.contentResolver.query(
                                    uri,
                                    arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                                    null,
                                    null,
                                    null
                                )?.use { cursor ->
                                    if (cursor.moveToFirst()) {
                                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                        if (index >= 0) cursor.getString(index) else null
                                    } else null
                                } ?: "file senza nome"
                                val extension = displayName.substringAfterLast('.', "").lowercase()
                                if (extension in DocumentTextExtractor.SUPPORTED_EXTENSIONS) {
                                    val document = documentRepository.import(uri, extractor)
                                    importedDocuments += "${document.title}\n${document.text.take(6000)}"
                                } else {
                                    mediaRepository.import(uri, MediaAssetSource.IMPORTED)
                                    storedOtherFiles += displayName
                                }
                            } catch (error: Exception) {
                                failures += error.message ?: "File non importato"
                            }
                        }
                    }
                    if (selectedWorkspaceId == targetWorkspaceId) {
                        mediaAssets = withContext(Dispatchers.IO) { mediaRepository.list() }
                        if (importedDocuments.isNotEmpty()) {
                            val newContext = "File allegati alla conversazione:\n" +
                                importedDocuments.joinToString("\n\n")
                            attachedDocumentContext = listOfNotNull(attachedDocumentContext, newContext)
                                .filter { it.isNotBlank() }.joinToString("\n\n")
                        }
                        val parts = buildList {
                            if (importedDocuments.isNotEmpty()) add("${importedDocuments.size} documenti testuali letti e aggiunti al contesto.")
                            if (storedOtherFiles.isNotEmpty()) add("${storedOtherFiles.size} altri file conservati nell'archivio privato della chat; la loro analisi richiederà il relativo modulo di formato.")
                            if (failures.isNotEmpty()) add("${failures.size} file non importati: ${failures.take(2).joinToString("; ")}")
                        }
                        attachmentStatus = parts.joinToString(" ")
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    attachmentStatus = error.message ?: "Importazione dei file non riuscita."
                } finally {
                    importingDocument = false
                }
            }
        }
    }

    var pendingDocxExport by remember { mutableStateOf<Triple<String, String, List<ChatDocumentImage>>?>(null) }
    val exportDocxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
    ) { uri ->
        val pending = pendingDocxExport
        pendingDocxExport = null
        if (uri != null && pending != null) {
            scope.launch {
                try {
                    ChatDocxDocumentExport.write(
                        context.contentResolver, uri, pending.first, pending.second, pending.third
                    )
                    exportStatus = "Documento Word DOCX salvato nella posizione scelta."
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    exportStatus = error.message ?: "Esportazione DOCX non riuscita."
                }
            }
        }
    }

    var pendingPdfExport by remember { mutableStateOf<Triple<String, String, List<ChatDocumentImage>>?>(null) }
    val exportPdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pending = pendingPdfExport
        pendingPdfExport = null
        if (uri != null && pending != null) {
            scope.launch {
                try {
                    ChatPdfDocumentExport.write(context.contentResolver, uri, pending.first, pending.second, pending.third)
                    exportStatus = "Documento PDF impaginato salvato nella posizione scelta."
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    exportStatus = error.message ?: "Esportazione PDF non riuscita."
                }
            }
        }
    }

    var pendingMarkdownExport by remember { mutableStateOf<String?>(null) }
    val exportMarkdownPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val markdown = pendingMarkdownExport
        pendingMarkdownExport = null
        if (uri != null && markdown != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Impossibile aprire il file di destinazione.")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(markdown) }
                    }
                    exportStatus = "Documento Markdown salvato nella posizione scelta."
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    exportStatus = error.message ?: "Esportazione documento non riuscita."
                }
            }
        }
    }

    val exportConversationPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            val snapshot = messages.toList()
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("Impossibile aprire il file di destinazione.")
                        output.bufferedWriter(Charsets.UTF_8).use { writer ->
                            snapshot.forEach { line ->
                                writer.append(if (line.role == "assistant") "[SuperIA]" else "[Utente]")
                                writer.append("\n")
                                writer.append(line.text)
                                writer.append("\n\n")
                            }
                        }
                    }
                    exportStatus = "Cronologia esportata nella posizione scelta. La copia salvata è in chiaro."
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    exportStatus = error.message ?: "Esportazione cronologia non riuscita."
                }
            }
        }
    }



    if (showImageGenerationDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!imageGenerationBusy) showImageGenerationDialog = false
            },
            title = { Text("Genera immagine con AI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "La descrizione che inserisci viene inviata ad AI Horde. Con accesso anonimo, sia il prompt sia l'immagine generata sono condivisi con LAION per contribuire al dataset. " +
                            "Il servizio è comunitario: tempi e disponibilità dipendono dai volontari."
                    )
                    OutlinedTextField(
                        value = imageGenerationPrompt,
                        onValueChange = { imageGenerationPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Descrivi l'immagine") },
                        minLines = 3,
                        maxLines = 6,
                        enabled = !imageGenerationBusy
                    )
                    Text(
                        "Informativa: https://aihorde.net/api/v2/documents/privacy · " +
                            "Condizioni: https://aihorde.net/api/v2/documents/terms",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(
                            checked = imageGenerationDatasetConsent,
                            onCheckedChange = { imageGenerationDatasetConsent = it },
                            enabled = !imageGenerationBusy
                        )
                        Text(
                            "Acconsento alla condivisione del prompt e dell'immagine generata con LAION.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = imageGenerationPrompt.isNotBlank() &&
                        imageGenerationDatasetConsent && !imageGenerationBusy,
                    onClick = {
                        val prompt = imageGenerationPrompt.trim()
                        if (prompt.isNotEmpty()) {
                            val targetWorkspaceId = selectedWorkspaceId
                            showImageGenerationDialog = false
                            imageGenerationBusy = true
                            attachmentStatus = "Invio della descrizione ad AI Horde e attesa della generazione…"
                            scope.launch {
                                var generatedBitmap: android.graphics.Bitmap? = null
                                try {
                                    val request = MediaAiRequest(
                                        requestId = java.util.UUID.randomUUID().toString(),
                                        operation = MediaAiOperation.TEXT_TO_IMAGE,
                                        prompt = prompt,
                                        userApprovedOnlineTransfer = true
                                    )
                                    val outcome = withContext(Dispatchers.IO) {
                                        MediaAiOrchestrator(
                                            listOf(AiHordeRoutedProvider())
                                        ).execute(request)
                                    }
                                    when (outcome) {
                                        is MediaAiOrchestrationResult.Success -> {
                                            val output = outcome.result.outputs.first()
                                            generatedBitmap = withContext(Dispatchers.IO) {
                                                val bounds = android.graphics.BitmapFactory.Options().apply {
                                                    inJustDecodeBounds = true
                                                }
                                                android.graphics.BitmapFactory.decodeByteArray(
                                                    output.bytes, 0, output.bytes.size, bounds
                                                )
                                                require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                                                    "AI Horde ha restituito un'immagine non leggibile."
                                                }
                                                var sample = 1
                                                while (bounds.outWidth / sample > 2048 ||
                                                    bounds.outHeight / sample > 2048
                                                ) sample *= 2
                                                android.graphics.BitmapFactory.decodeByteArray(
                                                    output.bytes,
                                                    0,
                                                    output.bytes.size,
                                                    android.graphics.BitmapFactory.Options().apply {
                                                        inSampleSize = sample
                                                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                                                    }
                                                ) ?: error("Impossibile decodificare l'immagine generata.")
                                            }
                                            val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                                            val saved = withContext(Dispatchers.IO) {
                                                repository.importGenerated(output)
                                            }
                                            if (selectedWorkspaceId == targetWorkspaceId) {
                                                mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                                                photoSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                                photoSourceBitmap = generatedBitmap
                                                generatedBitmap = null
                                                showPhotoEditor = true
                                                selectedAiMaskAssetId = null
                                                inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                                inpaintingSourceBitmap = null
                                                attachmentStatus =
                                                    "Immagine generata da ${outcome.result.modelLabel ?: "AI Horde"} " +
                                                        "e salvata nell'archivio cifrato della chat (${saved.mimeType})."
                                            } else {
                                                attachmentStatus =
                                                    "Immagine generata e salvata nella chat di origine; workspace attuale diverso."
                                            }
                                        }
                                        is MediaAiOrchestrationResult.NoCompatibleProvider -> {
                                            attachmentStatus = outcome.reason
                                        }
                                        is MediaAiOrchestrationResult.AllProvidersFailed -> {
                                            attachmentStatus = outcome.failures.joinToString("; ") { it.message }
                                                .ifBlank { "Il servizio AI non è riuscito a generare l'immagine." }
                                        }
                                    }
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    attachmentStatus = error.message ?: "Generazione immagine non riuscita."
                                } finally {
                                    generatedBitmap?.takeIf { !it.isRecycled }?.recycle()
                                    selectedAiMaskAssetId = null
                                    inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                    inpaintingSourceBitmap = null
                                    imageGenerationBusy = false
                                }
                            }
                        }
                    }
                ) { Text("Accetto e genera") }
            },
            dismissButton = {
                TextButton(
                    enabled = !imageGenerationBusy,
                    onClick = { showImageGenerationDialog = false }
                ) { Text("Annulla") }
            }
        )
    }

    if (showInpaintingMaskEditor && inpaintingSourceBitmap != null) {
        InpaintingMaskEditor(
            sourceBitmap = inpaintingSourceBitmap!!,
            modifier = modifier.fillMaxSize(),
            onClose = {
                showInpaintingMaskEditor = false
                inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                inpaintingSourceBitmap = null
            },
            onMaskReady = { maskBitmap ->
                val targetWorkspaceId = selectedWorkspaceId
                scope.launch {
                    try {
                        val maskAsset = withContext(Dispatchers.IO) {
                            MediaWorkspaceRepository(context, targetWorkspaceId).importAiMask(maskBitmap)
                        }
                        selectedAiMaskAssetId = maskAsset.id
                        imageEditPrompt = ""
                        imageEditTransferConsent = false
                        showInpaintingMaskEditor = false
                        inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                        inpaintingSourceBitmap = null
                        showImageEditDialog = true
                    } catch (error: Exception) {
                        attachmentStatus = error.message ?: "Salvataggio maschera non riuscito."
                    } finally {
                        maskBitmap.takeIf { !it.isRecycled }?.recycle()
                    }
                }
            }
        )
        return
    }

    if (showImageEditDialog) {
        val editableImages = mediaAssets.filter {
            it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY
        }
        AlertDialog(
            onDismissRequest = {
                if (!imageGenerationBusy) {
                    val maskAssetId = selectedAiMaskAssetId
                    val targetWorkspaceId = selectedWorkspaceId
                    showImageEditDialog = false
                    selectedAiMaskAssetId = null
                    inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                    inpaintingSourceBitmap = null
                    if (maskAssetId != null) {
                        scope.launch(Dispatchers.IO) {
                            runCatching {
                                MediaWorkspaceRepository(context, targetWorkspaceId).deleteAsset(maskAssetId)
                            }
                        }
                    }
                }
            },
            title = { Text(if (selectedAiMaskAssetId != null) "Modifica la zona selezionata con AI" else "Modifica una foto con AI") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Scegli una foto già conservata nell'archivio cifrato e descrivi la modifica. " +
                            (if (selectedAiMaskAssetId != null) "Verrà rigenerata la zona dipinta in bianco; il resto viene preservato." else "La foto selezionata e il testo saranno inviati ad AI Horde per l'elaborazione.")
                    )
                    editableImages.take(10).forEachIndexed { index, asset ->
                        TextButton(
                            enabled = !imageGenerationBusy && selectedAiMaskAssetId == null,
                            onClick = { selectedAiSourceAssetId = asset.id }
                        ) {
                            Text(
                                (if (selectedAiSourceAssetId == asset.id) "✓ " else "") +
                                    "Foto ${index + 1} · ${asset.mimeType} · ${asset.sizeBytes / 1024} KB"
                            )
                        }
                    }
                    OutlinedTextField(
                        value = imageEditPrompt,
                        onValueChange = { imageEditPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Come vuoi modificare la foto?") },
                        minLines = 3,
                        maxLines = 6,
                        enabled = !imageGenerationBusy
                    )
                    Text(
                        "AI Horde usa elaborazione comunitaria. La foto selezionata e il prompt vengono inviati ad AI Horde e inoltrati ai worker volontari per l'elaborazione. La richiesta non viene pubblicata nella galleria condivisa di AI Horde. Secondo le condizioni pubblicate per l'accesso anonimo, la condivisione con LAION riguarda le generazioni text-to-image, non le richieste di modifica img2img o inpainting. " +
                            "La foto originale resta nell'archivio SuperIA e non viene sovrascritta. " +
                            "Informativa: https://aihorde.net/api/v2/documents/privacy · " +
                            "Condizioni: https://aihorde.net/api/v2/documents/terms",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(
                            checked = imageEditTransferConsent,
                            onCheckedChange = { imageEditTransferConsent = it },
                            enabled = !imageGenerationBusy
                        )
                        Text(
                            "Acconsento all'invio della foto selezionata e del prompt ad AI Horde per l'elaborazione.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedAiSourceAssetId != null &&
                        imageEditPrompt.isNotBlank() && imageEditTransferConsent && !imageGenerationBusy,
                    onClick = {
                        val prompt = imageEditPrompt.trim()
                        val sourceAssetId = selectedAiSourceAssetId
                        val maskAssetId = selectedAiMaskAssetId
                        if (prompt.isNotEmpty() && sourceAssetId != null) {
                            val targetWorkspaceId = selectedWorkspaceId
                            showImageEditDialog = false
                            imageGenerationBusy = true
                            attachmentStatus = "Invio della foto selezionata ad AI Horde per la modifica…"
                            scope.launch {
                                var generatedBitmap: android.graphics.Bitmap? = null
                                try {
                                    val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                                    val request = MediaAiRequest(
                                        requestId = java.util.UUID.randomUUID().toString(),
                                        operation = if (maskAssetId != null) MediaAiOperation.IMAGE_INPAINT else MediaAiOperation.IMAGE_EDIT,
                                        prompt = prompt,
                                        inputAssetIds = listOf(sourceAssetId),
                                        maskAssetId = maskAssetId,
                                        userApprovedOnlineTransfer = true
                                    )
                                    val outcome = withContext(Dispatchers.IO) {
                                        MediaAiOrchestrator(
                                            listOf(
                                                AiHordeRoutedProvider(
                                                    AiHordeImageProvider(
                                                        sourceAssetReader = { assetId ->
                                                            repository.readImageForAi(assetId)
                                                        },
                                                        sourceMaskReader = { maskId ->
                                                            repository.readMaskForAi(maskId)
                                                        }
                                                    )
                                                )
                                            )
                                        ).execute(request)
                                    }
                                    when (outcome) {
                                        is MediaAiOrchestrationResult.Success -> {
                                            val output = outcome.result.outputs.first()
                                            generatedBitmap = withContext(Dispatchers.IO) {
                                                val bounds = android.graphics.BitmapFactory.Options().apply {
                                                    inJustDecodeBounds = true
                                                }
                                                android.graphics.BitmapFactory.decodeByteArray(
                                                    output.bytes, 0, output.bytes.size, bounds
                                                )
                                                require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                                                    "AI Horde ha restituito un'immagine non leggibile."
                                                }
                                                var sample = 1
                                                while (bounds.outWidth / sample > 2048 ||
                                                    bounds.outHeight / sample > 2048
                                                ) sample *= 2
                                                android.graphics.BitmapFactory.decodeByteArray(
                                                    output.bytes,
                                                    0,
                                                    output.bytes.size,
                                                    android.graphics.BitmapFactory.Options().apply {
                                                        inSampleSize = sample
                                                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                                                    }
                                                ) ?: error("Impossibile decodificare la foto modificata.")
                                            }
                                            val saved = withContext(Dispatchers.IO) {
                                                repository.importGenerated(output)
                                            }
                                            if (selectedWorkspaceId == targetWorkspaceId) {
                                                mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                                                photoSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                                photoSourceBitmap = generatedBitmap
                                                generatedBitmap = null
                                                showPhotoEditor = true
                                                selectedAiMaskAssetId = null
                                                inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                                inpaintingSourceBitmap = null
                                                attachmentStatus =
                                                    "Modifica AI completata: originale conservato, nuova foto salvata nell'archivio cifrato (${saved.mimeType})."
                                            } else {
                                                attachmentStatus =
                                                    "Foto modificata e salvata nella chat di origine; workspace attuale diverso."
                                            }
                                        }
                                        is MediaAiOrchestrationResult.NoCompatibleProvider ->
                                            attachmentStatus = outcome.reason
                                        is MediaAiOrchestrationResult.AllProvidersFailed ->
                                            attachmentStatus = outcome.failures.joinToString("; ") { it.message }
                                                .ifBlank { "La modifica AI non è riuscita." }
                                    }
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: Exception) {
                                    attachmentStatus = error.message ?: "Modifica AI non riuscita."
                                } finally {
                                    generatedBitmap?.takeIf { !it.isRecycled }?.recycle()
                                    if (maskAssetId != null) {
                                        withContext(NonCancellable + Dispatchers.IO) {
                                            runCatching {
                                                MediaWorkspaceRepository(context, targetWorkspaceId).deleteAsset(maskAssetId)
                                            }
                                        }
                                    }
                                    selectedAiMaskAssetId = null
                                    inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                                    inpaintingSourceBitmap = null
                                    imageGenerationBusy = false
                                }
                            }
                        }
                    }
                ) { Text(if (selectedAiMaskAssetId != null) "Accetto e modifica zona" else "Accetto e invia foto") }
            },
            dismissButton = {
                TextButton(
                    enabled = !imageGenerationBusy,
                    onClick = {
                        val maskAssetId = selectedAiMaskAssetId
                        val targetWorkspaceId = selectedWorkspaceId
                        showImageEditDialog = false
                        selectedAiMaskAssetId = null
                        inpaintingSourceBitmap?.takeIf { !it.isRecycled }?.recycle()
                        inpaintingSourceBitmap = null
                        if (maskAssetId != null) {
                            scope.launch(Dispatchers.IO) {
                                runCatching {
                                    MediaWorkspaceRepository(context, targetWorkspaceId).deleteAsset(maskAssetId)
                                }
                            }
                        }
                    }
                ) { Text("Annulla") }
            }
        )
    }

    if (showPhotoEditor && photoSourceBitmap != null) {
        PhotoEditorScreen(
            sourceBitmap = photoSourceBitmap!!,
            modifier = modifier.fillMaxSize(),
            onClose = { showPhotoEditor = false },
            onSave = { bitmap ->
                pendingPhotoExportBitmap = bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                photoExportPicker.launch("SuperIA-foto-modificata.jpg")
            }
        )
        return
    }

    if (showTimelineEditor && editorProject != null) {
        EditorTimelineScreen(
            initialProject = editorProject!!,
            mediaAssets = mediaAssets,
            modifier = modifier.fillMaxSize(),
            onProjectChanged = { updatedProject ->
                editorProject = updatedProject
                editorSaveStatus = "Salvataggio progetto editor…"
                scope.launch {
                    runCatching {
                        editorSaveMutex.withLock {
                            withContext(Dispatchers.IO) {
                                historyStore.saveEditorProject(updatedProject)
                            }
                        }
                    }.onSuccess {
                        editorSaveStatus = "Progetto editor salvato in modo cifrato."
                    }.onFailure { error ->
                        editorSaveStatus = error.message ?: "Salvataggio progetto editor non riuscito."
                    }
                }
            },
            onClose = { showTimelineEditor = false }
        )
        editorSaveStatus?.let { status ->
            Text(status, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    Card(
        modifier = modifier.fillMaxSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text("S", modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("SuperIA", style = MaterialTheme.typography.titleLarge)
                        Text(activeWorkspace?.title ?: "La tua assistente",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box {
                    IconButton(onClick = { showMainMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(expanded = showMainMenu, onDismissRequest = { showMainMenu = false }) {
                        DropdownMenuItem(enabled = !generating, text = { Text("Nuova chat") }, onClick = {
                            showMainMenu = false
                            runCatching {
                                val created = workspaceStore.create("Nuova chat", ChatWorkspace.Kind.CHAT)
                                workspaces = workspaceStore.list(includeArchived = true)
                                selectedWorkspaceId = created.id
                                attachedDocumentContext = null
                                attachmentStatus = null
                                generationError = null
                                exportStatus = null
                                draft = ""
                            }.onFailure { storageError = it.message ?: "Creazione chat non riuscita." }
                        })
                        if (messages.isNotEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Esporta conversazione") },
                                enabled = !generating,
                                onClick = {
                                    showMainMenu = false
                                    exportConversationPicker.launch("superia-conversazione.txt")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Svuota conversazione") },
                                enabled = !generating,
                                onClick = {
                                    showMainMenu = false
                                    scope.launch {
                                        try {
                                            withContext(Dispatchers.IO) { historyStore.clear() }
                                            messages.clear()
                                            storageError = null
                                            exportStatus = null
                                        } catch (error: Exception) {
                                            storageError = error.message ?: "Errore nella cancellazione"
                                        }
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(text = { Text(if (showResearchTools) "Nascondi ricerca" else "Ricerca online") }, onClick = {
                            showMainMenu = false
                            showResearchTools = !showResearchTools
                        })
                        DropdownMenuItem(text = { Text(if (showSettings) "Chiudi impostazioni" else "Impostazioni") }, onClick = {
                            showMainMenu = false
                            showSettings = !showSettings
                        })
                        DropdownMenuItem(text = { Text(if (showArchivedWorkspaces) "Mostra chat attive" else "Mostra archiviate") }, onClick = {
                            showMainMenu = false
                            showArchivedWorkspaces = !showArchivedWorkspaces
                        })
                    }
                }
            }
            // Cronologia unica: elenco delle conversazioni, senza una sezione Progetti.
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedButton(onClick = { projectSearch = ""; showProjects = !showProjects },
                    shape = RoundedCornerShape(22.dp)) { Text("☰  Chat") }
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(if (generating) "In risposta…" else "Chat privata",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showProjects) {
                val visibleChats = workspaces.filter { it.archived == showArchivedWorkspaces }
                    .filter { projectSearch.isBlank() || it.title.contains(projectSearch.trim(), ignoreCase = true) }
                Dialog(
                    onDismissRequest = { showProjects = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.CenterStart
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.88f).widthIn(max = 360.dp),
                            shape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 12.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Le tue chat", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            if (showArchivedWorkspaces) "Conversazioni archiviate" else "Conversazioni recenti",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { showProjects = false }) {
                                        Icon(Icons.Default.ArrowBack, contentDescription = "Chiudi elenco")
                                    }
                                }
                                OutlinedTextField(
                                    value = projectSearch,
                                    onValueChange = { projectSearch = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    label = { Text("Cerca nelle chat") },
                                    singleLine = true
                                )
                                OutlinedButton(
                                    enabled = !generating,
                                    onClick = {
                                        runCatching {
                                            val created = workspaceStore.create("Nuova chat", ChatWorkspace.Kind.CHAT)
                                            workspaces = workspaceStore.list(includeArchived = true)
                                            selectedWorkspaceId = created.id
                                            showProjects = false
                                            attachedDocumentContext = null
                                            attachmentStatus = null
                                            generationError = null
                                            draft = ""
                                        }.onFailure { storageError = it.message ?: "Creazione chat non riuscita." }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Text("  Nuova chat")
                                }
                                if (visibleChats.isEmpty()) {
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        contentAlignment = androidx.compose.ui.Alignment.Center
                                    ) {
                                        Text(
                                            "Non ci sono conversazioni qui. Inizia con una nuova chat.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        items(visibleChats, key = { it.id }) { chat ->
                                            val selected = chat.id == selectedWorkspaceId
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(15.dp),
                                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp),
                                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                                ) {
                                                    TextButton(
                                                        enabled = !generating && !deletingWorkspace,
                                                        onClick = {
                                                            selectedWorkspaceId = chat.id
                                                            showProjects = false
                                                            attachedDocumentContext = null
                                                            attachmentStatus = null
                                                            generationError = null
                                                            draft = ""
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(
                                                            chat.title,
                                                            modifier = Modifier.weight(1f),
                                                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                                                else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    TextButton(
                                                        enabled = !generating && !deletingWorkspace,
                                                        onClick = {
                                                            pendingDeletionWorkspaceId = chat.id
                                                            confirmWorkspaceDeletion = true
                                                        }
                                                    ) {
                                                        Text("Elimina", color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (showResearchTools) {
                Card {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            IconButton(onClick = { showResearchTools = false }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Torna alla chat")
                            }
                            Text("Ricerca online gratuita", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("Ricerca web, lettura di pagine HTTPS e ricerca di pubblicazioni scientifiche. Le funzioni dipendono dall'attivazione gratuita del backend.", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = researchQuery, onValueChange = { researchQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Cosa vuoi cercare?") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchQuery.trim().length >= 3, onClick = {
                                scope.launch {
                                    researchBusy = true; researchError = null; readResearchContent = null; scholarlyResearchResults = emptyList()
                                    try { webResearchResults = OnlineResearchClient.searchWeb(OnlineConnectionConfig(pairedEndpoint, backendToken), researchQuery) }
                                    catch (error: Exception) { researchError = error.message ?: "Ricerca web non riuscita." }
                                    finally { researchBusy = false }
                                }
                            }) { Text("Cerca sul web") }
                            OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchQuery.trim().length >= 3, onClick = {
                                scope.launch {
                                    researchBusy = true; researchError = null; readResearchContent = null; webResearchResults = emptyList()
                                    try { scholarlyResearchResults = OnlineResearchClient.searchScholarly(OnlineConnectionConfig(pairedEndpoint, backendToken), researchQuery) }
                                    catch (error: Exception) { researchError = error.message ?: "Ricerca scientifica non riuscita." }
                                    finally { researchBusy = false }
                                }
                            }) { Text("Studi scientifici") }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchQuery.trim().length >= 3, onClick = {
                                scope.launch {
                                    researchBusy = true; researchError = null; readResearchContent = null
                                    try { crossrefResearchResults = OnlineResearchClient.searchCrossref(OnlineConnectionConfig(pairedEndpoint, backendToken), researchQuery) }
                                    catch (error: Exception) { researchError = error.message ?: "Ricerca Crossref non riuscita." }
                                    finally { researchBusy = false }
                                }
                            }) { Text("Crossref") }
                            OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchQuery.trim().length >= 2, onClick = {
                                scope.launch {
                                    researchBusy = true; researchError = null; readResearchContent = null
                                    try { wikipediaResearchResults = OnlineResearchClient.searchWikipedia(OnlineConnectionConfig(pairedEndpoint, backendToken), researchQuery) }
                                    catch (error: Exception) { researchError = error.message ?: "Ricerca Wikipedia non riuscita." }
                                    finally { researchBusy = false }
                                }
                            }) { Text("Wikipedia") }
                            OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchQuery.trim().length >= 3, onClick = {
                                scope.launch {
                                    researchBusy = true; researchError = null; readResearchContent = null
                                    try { arxivResearchResults = OnlineResearchClient.searchArxiv(OnlineConnectionConfig(pairedEndpoint, backendToken), researchQuery) }
                                    catch (error: Exception) { researchError = error.message ?: "Ricerca arXiv non riuscita." }
                                    finally { researchBusy = false }
                                }
                            }) { Text("arXiv") }
                        }

                        OutlinedTextField(value = researchUrl, onValueChange = { researchUrl = it }, modifier = Modifier.fillMaxWidth(), label = { Text("URL HTTPS da leggere") }, singleLine = true)
                        OutlinedButton(enabled = onlineConfigured && !researchBusy && !generating && researchUrl.startsWith("https://"), onClick = {
                            scope.launch {
                                researchBusy = true; researchError = null; webResearchResults = emptyList(); scholarlyResearchResults = emptyList()
                                try { readResearchContent = OnlineResearchClient.readUrl(OnlineConnectionConfig(pairedEndpoint, backendToken), researchUrl.trim()) }
                                catch (error: Exception) { researchError = error.message ?: "Lettura URL non riuscita." }
                                finally { researchBusy = false }
                            }
                        }) { Text(if (researchBusy) "Ricerca in corso…" else "Leggi pagina") }
                        researchError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                        webResearchResults.forEach { hit ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hit.title.ifBlank { hit.url }, style = MaterialTheme.typography.titleSmall)
                                Text(hit.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(hit.excerpt, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        scholarlyResearchResults.forEach { hit ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hit.title.ifBlank { "Pubblicazione senza titolo" }, style = MaterialTheme.typography.titleSmall)
                                Text(listOfNotNull(hit.year?.toString(), hit.authors.joinToString(", ").takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                                Text(if (hit.openAccess) "Open Access" else "Accesso non verificato", style = MaterialTheme.typography.labelSmall)
                                hit.pdfUrl?.let { Text("PDF: $it", style = MaterialTheme.typography.bodySmall) }
                                hit.landingPageUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                            }
                        }

                        crossrefResearchResults.forEach { hit ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hit.title.ifBlank { "Pubblicazione senza titolo" }, style = MaterialTheme.typography.titleSmall)
                                Text(listOfNotNull(hit.year?.toString(), hit.authors.joinToString(", ").takeIf { it.isNotBlank() }, hit.detail.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                                Text("Citazioni: ${hit.citedByCount}", style = MaterialTheme.typography.labelSmall)
                                hit.url?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                            }
                        }

                        arxivResearchResults.forEach { hit ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hit.title.ifBlank { "Preprint senza titolo" }, style = MaterialTheme.typography.titleSmall)
                                Text(listOfNotNull(hit.published.takeIf { it.isNotBlank() }, hit.authors.joinToString(", ").takeIf { it.isNotBlank() }, hit.arxivId.takeIf { it.isNotBlank() }).joinToString(" · "), style = MaterialTheme.typography.labelSmall)
                                Text(hit.summary, style = MaterialTheme.typography.bodySmall)
                                hit.url?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                            }
                        }
                        wikipediaResearchResults.forEach { hit ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(hit.title.ifBlank { "Voce senza titolo" }, style = MaterialTheme.typography.titleSmall)
                                Text(hit.extract, style = MaterialTheme.typography.bodySmall)
                                hit.url?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                            }
                        }

                        readResearchContent?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

                        val hasResearchMaterial = webResearchResults.isNotEmpty() ||
                            scholarlyResearchResults.isNotEmpty() || crossrefResearchResults.isNotEmpty() ||
                            wikipediaResearchResults.isNotEmpty() || arxivResearchResults.isNotEmpty() ||
                            !readResearchContent.isNullOrBlank()
                        if (hasResearchMaterial) {
                            OutlinedButton(
                                enabled = !researchBusy && !generating,
                                onClick = {
                                    val formatted = ChatResearchContextFormatter.format(
                                        web = webResearchResults,
                                        scholarly = scholarlyResearchResults,
                                        references = crossrefResearchResults,
                                        wikipedia = wikipediaResearchResults,
                                        arxiv = arxivResearchResults,
                                        pageContent = readResearchContent
                                    )
                                    if (formatted.isNotBlank()) {
                                        attachedDocumentContext = formatted
                                        attachmentStatus = "Fonti e risultati aggiunti al contesto della chat. Ora puoi chiedere a SuperIA di riassumerli, confrontarli o citarli."
                                        showResearchTools = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Usa i risultati nella chat") }
                        }
                    }
                }
            }
            if (showArchivedWorkspaces) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    IconButton(onClick = { showArchivedWorkspaces = false }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Torna alle chat")
                    }
                    Text("Chat archiviate", style = MaterialTheme.typography.titleSmall)
                }
            }
            if (confirmWorkspaceDeletion) {
                AlertDialog(
                    onDismissRequest = {
                        if (!deletingWorkspace) {
                            confirmWorkspaceDeletion = false
                            pendingDeletionWorkspaceId = null
                        }
                    },
                    title = { Text("Eliminare definitivamente?") },
                    text = {
                        Text(
                            "Verranno eliminati cronologia, memoria, documenti, media importati e progetto editor cifrati di «${workspaces.firstOrNull { it.id == pendingDeletionWorkspaceId }?.title ?: "questa chat"}». " +
                                "L'operazione non si può annullare. File esportati in altre app e contenuti esterni non verranno toccati."
                        )
                        if (generating) {
                            Text(
                                "Attendi la fine o l'interruzione della risposta online prima di eliminare questa chat.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !deletingWorkspace && !generating,
                            onClick = {
                                val deletingId = pendingDeletionWorkspaceId ?: return@TextButton
                                val previouslySelectedId = selectedWorkspaceId
                                deletingWorkspace = true
                                scope.launch {
                                    try {
                                        val result = withContext(Dispatchers.IO) {
                                            ChatWorkspaceDeletion.delete(context, deletingId)
                                        }
                                        onWorkspaceDeleted(deletingId)
                                        workspaces = workspaceStore.list(includeArchived = true)
                                        selectedWorkspaceId = if (previouslySelectedId == deletingId) {
                                            result.activeWorkspaceId
                                        } else {
                                            previouslySelectedId.takeIf { id -> workspaces.any { it.id == id } }
                                                ?: result.activeWorkspaceId
                                        }
                                        attachedDocumentContext = null
                                        attachmentStatus = null
                                        generationError = null
                                        storageError = null
                                        exportStatus = null
                                        draft = ""
                                        renameWorkspace = false
                                        showArchivedWorkspaces = false
                                        confirmWorkspaceDeletion = false
                                        pendingDeletionWorkspaceId = null
                                    } catch (error: Exception) {
                                        // A failed cleanup may already have created the fallback workspace.
                                        // Refresh the index so the user can see it and retry safely.
                                        workspaces = runCatching {
                                            workspaceStore.list(includeArchived = true)
                                        }.getOrDefault(workspaces)
                                        storageError = error.message ?: "Eliminazione non completata. I dati non rimossi restano associati alla chat."
                                    } finally {
                                        deletingWorkspace = false
                                    }
                                }
                            }
                        ) { Text(if (deletingWorkspace) "Eliminazione…" else "Elimina definitivamente") }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !deletingWorkspace,
                            onClick = {
                                confirmWorkspaceDeletion = false
                                pendingDeletionWorkspaceId = null
                            }
                        ) { Text("Annulla") }
                    }
                )
            }
            if (showSettings) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                IconButton(onClick = { showSettings = false }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Torna alla chat")
                }
                Text("Impostazioni", style = MaterialTheme.typography.titleLarge)
            }
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Diagnostica ultima chiusura", style = MaterialTheme.typography.titleSmall)
                    Text(exitDiagnostic, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { exitDiagnostic = RuntimeExitDiagnostics.read(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Aggiorna diagnostica") }
                }
            }
            }
            if (showSettings) {
            Text("Ogni chat conserva cronologia, memoria e documenti separati e cifrati sul dispositivo. Per rispondere, la richiesta viene inviata al backend HTTPS configurato.", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = backendEndpoint,
                onValueChange = { backendEndpoint = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Indirizzo backend HTTPS") },
                placeholder = { Text("https://tuo-backend.example") },
                singleLine = true
            )
            OutlinedTextField(
                value = pairingCode,
                onValueChange = { pairingCode = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Codice di associazione") },
                placeholder = { Text("Codice fornito per collegare questo dispositivo") },
                singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
            )
            OutlinedButton(
                enabled = !generating && !checkingBackend && backendEndpoint.startsWith("https://"),
                onClick = {
                    scope.launch {
                        checkingBackend = true
                        connectionStatus = "Verifica raggiungibilità del backend in corso…"
                        try {
                            connectionStatus = OnlineAssistantClient.checkHealth(backendEndpoint.trim())
                        } catch (error: Exception) {
                            connectionStatus = error.message ?: "Backend non raggiungibile."
                        } finally {
                            checkingBackend = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (checkingBackend) "Verifica…" else "Verifica indirizzo backend") }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !generating && !checkingBackend && backendEndpoint.startsWith("https://") && pairingCode.length >= 16,
                        onClick = {
                            scope.launch {
                                checkingBackend = true
                                connectionStatus = "Associazione sicura del dispositivo in corso…"
                                try {
                                    val paired = OnlineAssistantClient.pair(
                                        backendEndpoint.trim(),
                                        pairingCode,
                                        android.os.Build.MODEL ?: "Dispositivo Android"
                                    )
                                    connectionStore.save(OnlineConnectionConfig(backendEndpoint.trim(), paired.accessToken, paired.deviceId))
                                    pairedEndpoint = backendEndpoint.trim()
                                    backendToken = paired.accessToken
                                    pairedDeviceId = paired.deviceId
                                    pairingCode = ""
                                    connectionStatus = "Dispositivo associato (ID ${paired.deviceId}). Token individuale salvato cifrato; scadenza tra 90 giorni."
                                    generationError = null
                                } catch (error: Exception) {
                                    connectionStatus = error.message ?: "Associazione non riuscita."
                                } finally {
                                    checkingBackend = false
                                }
                            }
                        }
                    ) { Text(if (checkingBackend) "Associazione…" else "Associa dispositivo") }
                    OutlinedButton(
                        enabled = !generating && !checkingBackend && onlineConfigured,
                        onClick = {
                            scope.launch {
                                checkingBackend = true
                                connectionStatus = "Verifica del backend associato in corso…"
                                try {
                                    connectionStatus = OnlineAssistantClient.checkOnlineReadiness(
                                        OnlineConnectionConfig(pairedEndpoint, backendToken)
                                    )
                                } catch (error: Exception) {
                                    connectionStatus = error.message ?: "Verifica del backend non riuscita."
                                } finally {
                                    checkingBackend = false
                                }
                            }
                        }
                    ) { Text(if (checkingBackend) "Verifica…" else "Verifica backend") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !generating && !checkingBackend && onlineConfigured,
                        onClick = {
                            scope.launch {
                                checkingBackend = true
                                connectionStatus = "Rinnovo sicuro del token in corso…"
                                try {
                                    val rotated = OnlineAssistantClient.rotate(
                                        OnlineConnectionConfig(pairedEndpoint, backendToken, pairedDeviceId)
                                    )
                                    val updated = OnlineConnectionConfig(pairedEndpoint, rotated.accessToken, rotated.deviceId)
                                    connectionStore.save(updated)
                                    backendToken = rotated.accessToken
                                    connectionStatus = "Token rinnovato. Il token precedente è stato invalidato."
                                } catch (error: Exception) {
                                    connectionStatus = error.message ?: "Rinnovo del token non riuscito."
                                } finally {
                                    checkingBackend = false
                                }
                            }
                        }
                    ) { Text(if (checkingBackend) "Rinnovo…" else "Rinnova token") }
                    TextButton(
                        enabled = !generating && !checkingBackend && onlineConfigured,
                        onClick = {
                            scope.launch {
                                checkingBackend = true
                                connectionStatus = "Revoca del dispositivo sul server in corso…"
                                try {
                                    OnlineAssistantClient.revoke(
                                        OnlineConnectionConfig(pairedEndpoint, backendToken, pairedDeviceId)
                                    )
                                    connectionStore.clear()
                                    backendToken = ""
                                    pairedEndpoint = ""
                                    pairedDeviceId = ""
                                    connectionStatus = "Dispositivo revocato sul server e disconnesso."
                                } catch (error: Exception) {
                                    connectionStatus = error.message ?: "Revoca non riuscita; credenziali locali conservate."
                                } finally {
                                    checkingBackend = false
                                }
                            }
                        }
                    ) { Text("Revoca e disconnetti") }
                }
            }
            Text(connectionStatus, style = MaterialTheme.typography.bodySmall)
            OpenRouterConnectionPanel(
                config = OnlineConnectionConfig(pairedEndpoint, backendToken, pairedDeviceId),
                callbackStatus = openRouterCallbackStatus
            )
            Text(
                "La chiave viene conservata cifrata con Android Keystore. Usa soltanto un backend HTTPS fidato. Non inserire qui le chiavi dei fornitori IA: sono segreti che devono restare sul server.",
                style = MaterialTheme.typography.bodySmall
            )

            Text("Memoria della chat", style = MaterialTheme.typography.titleSmall)
            Text(
                "Testo modificabile che SuperIA può usare come contesto nelle richieste future. Resta cifrato sul dispositivo e viene inviato solo come parte del contesto della chat.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = projectMemory,
                onValueChange = { projectMemory = it; memorySaved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Istruzioni e memoria della chat") },
                minLines = 3,
                maxLines = 5
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !savingMemory && !generating,
                    onClick = {
                        scope.launch {
                            savingMemory = true
                            memoryError = null
                            try {
                                withContext(Dispatchers.IO) { projectMemoryStore.saveProjectMemory(projectMemory) }
                                memorySaved = true
                            } catch (error: Exception) {
                                memoryError = error.message ?: "Salvataggio memoria non riuscito."
                            } finally {
                                savingMemory = false
                            }
                        }
                    }
                ) { Text(if (savingMemory) "Salvataggio…" else "Salva memoria cifrata") }
                TextButton(
                    enabled = !savingMemory && !generating && projectMemory.isNotBlank(),
                    onClick = {
                        scope.launch {
                            savingMemory = true
                            try {
                                withContext(Dispatchers.IO) { projectMemoryStore.clearProjectMemory() }
                                projectMemory = ""
                                memorySaved = false
                                memoryError = null
                            } catch (error: Exception) {
                                memoryError = error.message ?: "Cancellazione memoria non riuscita."
                            } finally {
                                savingMemory = false
                            }
                        }
                    }
                ) { Text("Cancella memoria") }
            }
            if (memorySaved) Text("Memoria salvata cifrata sul dispositivo.", style = MaterialTheme.typography.bodySmall)
            memoryError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Divider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Collega GitHub", style = MaterialTheme.typography.titleSmall)
            Text(
                "Autorizza una sola volta l'accesso ai repository pubblici e ai workflow Actions. Il Client ID è pubblico; il token ottenuto viene cifrato con Android Keystore. Non viene richiesto né salvato un client secret.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = githubClientId,
                onValueChange = { githubClientId = it.trim(); githubDeviceCode = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("GitHub OAuth App Client ID") },
                singleLine = true
            )
            Text(
                "Serve un OAuth App GitHub con Device Flow attivo e autorizzazioni public_repo e workflow. La registrazione dell'app OAuth si effettua una sola volta nelle impostazioni sviluppatore GitHub.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                enabled = !githubAuthBusy && githubClientId.isNotBlank(),
                onClick = {
                    scope.launch {
                        githubAuthBusy = true
                        githubStatus = "Richiesta codice di collegamento a GitHub…"
                        try {
                            githubPreferences.edit().putString("oauth_client_id", githubClientId).apply()
                            githubDeviceCode = GitHubDeviceFlow.requestDeviceCode(githubClientId)
                            githubStatus = "Codice pronto. Apri GitHub, inserisci il codice e poi conferma qui."
                        } catch (error: Exception) {
                            githubStatus = error.message ?: "Impossibile avviare il collegamento GitHub."
                        } finally {
                            githubAuthBusy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (githubAuthBusy) "Preparazione…" else "Avvia collegamento GitHub") }
            githubDeviceCode?.let { device ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Codice di autorizzazione", style = MaterialTheme.typography.labelMedium)
                        SelectionContainer {
                            Text(device.userCode, style = MaterialTheme.typography.headlineSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Codice GitHub", device.userCode))
                                Toast.makeText(context, "Codice copiato", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Copia codice") }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(device.verificationUri))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Apri pagina di autorizzazione GitHub") }
                        OutlinedButton(
                            enabled = !githubAuthBusy,
                            onClick = {
                                scope.launch {
                                    githubAuthBusy = true
                                    githubStatus = "Attendo l'autorizzazione GitHub…"
                                    try {
                                        val token = GitHubDeviceFlow.pollForAccessToken(githubClientId, device)
                                        val user = GitHubDeviceFlow.currentUser(token)
                                        withContext(Dispatchers.IO) { githubTokenStore.save(token) }
                                        githubAccount = user.login
                                        githubConnected = true
                                        githubDeviceCode = null
                                        githubStatus = "GitHub collegato come @${user.login}. Token cifrato sul dispositivo."
                                    } catch (error: Exception) {
                                        githubStatus = error.message ?: "Autorizzazione GitHub non riuscita."
                                    } finally {
                                        githubAuthBusy = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (githubAuthBusy) "Verifica autorizzazione…" else "Ho autorizzato: completa collegamento") }
                        Text("Il codice scade tra circa ${device.expiresInSeconds / 60} minuti.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (githubConnected) {
                Text(
                    githubAccount?.let { "Account collegato: @${it}" }
                        ?: "Token GitHub presente sul dispositivo. Verifica l'account prima di usarlo.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !githubAuthBusy,
                        onClick = {
                            scope.launch {
                                githubAuthBusy = true
                                try {
                                    val token = withContext(Dispatchers.IO) { githubTokenStore.load() }
                                        ?: throw IllegalStateException("Token GitHub non trovato.")
                                    val user = GitHubDeviceFlow.currentUser(token)
                                    githubAccount = user.login
                                    githubStatus = "Account GitHub verificato: @${user.login}."
                                } catch (error: Exception) {
                                    githubStatus = error.message ?: "Verifica account GitHub non riuscita."
                                } finally {
                                    githubAuthBusy = false
                                }
                            }
                        }
                    ) { Text("Verifica account") }
                    TextButton(
                        enabled = !githubAuthBusy,
                        onClick = {
                            scope.launch {
                                githubAuthBusy = true
                                try {
                                    withContext(Dispatchers.IO) { githubTokenStore.clear() }
                                    githubConnected = false
                                    githubAccount = null
                                    githubDeviceCode = null
                                    githubStatus = "GitHub disconnesso. Il token locale è stato rimosso."
                                } catch (error: Exception) {
                                    githubStatus = error.message ?: "Disconnessione GitHub non riuscita."
                                } finally {
                                    githubAuthBusy = false
                                }
                            }
                        }
                    ) { Text("Disconnetti") }
                }
            }
            Text(githubStatus, style = MaterialTheme.typography.bodySmall)

            if (githubConnected) {
                Divider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Repository GitHub", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(
                    enabled = !githubRepoLoading && !githubAuthBusy,
                    onClick = {
                        scope.launch {
                            githubRepoLoading = true
                            githubRepoStatus = "Caricamento repository pubblici autorizzati…"
                            try {
                                val token = withContext(Dispatchers.IO) { githubTokenStore.load() }
                                    ?: throw IllegalStateException("Collega nuovamente GitHub.")
                                githubRepositories = GitHubRepositoryClient.listRepositories(token)
                                githubRepoStatus = "${githubRepositories.size} repository caricati."
                            } catch (error: Exception) {
                                githubRepoStatus = error.message ?: "Impossibile caricare i repository."
                            } finally {
                                githubRepoLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (githubRepoLoading) "Caricamento…" else "Carica i miei repository") }
                OutlinedButton(
                    enabled = !githubRepoLoading && !githubAuthBusy,
                    onClick = { showCreateGithubRepositoryDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Crea nuovo repository pubblico") }
                githubRepoStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (githubRepositories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        githubRepositories.forEach { repository ->
                            OutlinedButton(
                                onClick = {
                                    selectedGithubRepository = repository.fullName
                                    githubPreferences.edit().putString("selected_repository", repository.fullName).apply()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    (if (selectedGithubRepository == repository.fullName) "✓ " else "") +
                                        repository.fullName + " · " + repository.defaultBranch,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                githubRepositories.firstOrNull { it.fullName == selectedGithubRepository }?.let { selected ->
                    Text("Repository selezionato: ${selected.fullName}", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(selected.htmlUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Apri repository su GitHub") }
                }
            }

            if (showCreateGithubRepositoryDialog) {
                AlertDialog(
                    onDismissRequest = { showCreateGithubRepositoryDialog = false },
                    title = { Text("Crea repository pubblico") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Il repository sarà visibile pubblicamente su GitHub. Non caricare dati personali o segreti.", style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(
                                value = newGithubRepositoryName,
                                onValueChange = { newGithubRepositoryName = it },
                                label = { Text("Nome repository") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newGithubRepositoryDescription,
                                onValueChange = { newGithubRepositoryDescription = it },
                                label = { Text("Descrizione (facoltativa)") },
                                minLines = 2,
                                maxLines = 3
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !githubRepoLoading && newGithubRepositoryName.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    githubRepoLoading = true
                                    try {
                                        val token = withContext(Dispatchers.IO) { githubTokenStore.load() }
                                            ?: throw IllegalStateException("Collega nuovamente GitHub.")
                                        val created = GitHubRepositoryClient.createPublicRepository(
                                            token,
                                            newGithubRepositoryName.trim(),
                                            newGithubRepositoryDescription.trim()
                                        )
                                        githubRepositories = listOf(created) + githubRepositories.filterNot { it.fullName == created.fullName }
                                        selectedGithubRepository = created.fullName
                                        githubPreferences.edit().putString("selected_repository", created.fullName).apply()
                                        newGithubRepositoryName = ""
                                        newGithubRepositoryDescription = ""
                                        githubRepoStatus = "Repository pubblico creato: ${created.fullName}."
                                        showCreateGithubRepositoryDialog = false
                                    } catch (error: Exception) {
                                        githubRepoStatus = error.message ?: "Creazione repository non riuscita."
                                    } finally {
                                        githubRepoLoading = false
                                    }
                                }
                            }
                        ) { Text(if (githubRepoLoading) "Creazione…" else "Conferma e crea") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCreateGithubRepositoryDialog = false }) { Text("Annulla") }
                    }
                )
            }

            }

            pendingGithubCodeChanges?.let { changes ->
                AlertDialog(
                    onDismissRequest = { if (!githubWriteBusy && !githubBuildBusy) pendingGithubCodeChanges = null },
                    title = { Text(if (githubFilesSaved) "Modifiche salvate su GitHub" else "Anteprima modifiche GitHub") },
                    text = {
                        Column(
                            modifier = Modifier.heightIn(max = 440.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                if (githubFilesSaved) {
                                    "Repository: $githubWorkingRepository\nBranch: $githubWorkingBranch"
                                } else {
                                    "Repository: $githubPreviewRepository\nSaranno creati un branch separato e un commit per ogni file. Il branch principale non verrà modificato."
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text("${changes.size} file proposti", style = MaterialTheme.typography.titleSmall)
                            androidx.compose.foundation.lazy.LazyColumn(
                                modifier = Modifier.heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(changes, key = { it.path }) { change ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Column(Modifier.fillMaxWidth().padding(8.dp)) {
                                            Text(change.path, style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                change.content.lineSequence().take(5).joinToString("\n").take(260),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text("${change.content.length} caratteri", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            githubWriteStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            githubBuildStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            if (!githubBuildStatus.isNullOrBlank() && githubWorkingRepository.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://github.com/${githubWorkingRepository}/actions/workflows/android-stable-apk.yml")
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Apri GitHub Actions") }
                            }
                        }
                    },
                    confirmButton = {
                        if (githubFilesSaved) {
                            TextButton(
                                enabled = !githubBuildBusy && !githubWriteBusy,
                                onClick = { showGithubBuildConfirm = true }
                            ) { Text("Avvia compilazione APK") }
                        } else {
                            TextButton(
                                enabled = !githubWriteBusy && changes.isNotEmpty() && selectedGithubRepository.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        githubWriteBusy = true
                                        githubWriteStatus = "Creazione branch e salvataggio file…"
                                        val completedPaths = mutableListOf<String>()
                                        try {
                                            val token = withContext(Dispatchers.IO) { githubTokenStore.load() }
                                                ?: throw IllegalStateException("Token GitHub non disponibile. Ricollega l'account.")
                                            val repository = githubRepositories.firstOrNull { it.fullName == githubPreviewRepository }
                                                ?: throw IllegalStateException("Il repository scelto non è più disponibile. Ricarica l'elenco e prepara nuovamente le modifiche.")
                                            val slug = (activeWorkspace?.title ?: "progetto")
                                                .lowercase(Locale.ROOT)
                                                .replace(Regex("[^a-z0-9]+"), "-")
                                                .trim('-')
                                                .take(28)
                                                .ifBlank { "progetto" }
                                            val suffix = System.currentTimeMillis().toString().takeLast(7)
                                            val existingWorkingBranch = githubWorkingBranch.takeIf {
                                                githubWorkingRepository == repository.fullName && it.isNotBlank()
                                            }
                                            val branchName = existingWorkingBranch ?: "feature/superia-${slug}-${suffix}"
                                            if (existingWorkingBranch == null) {
                                                withContext(Dispatchers.IO) {
                                                    GitHubRepositoryClient.createBranch(
                                                        token,
                                                        repository.fullName,
                                                        branchName,
                                                        repository.defaultBranch
                                                    )
                                                }
                                                githubWorkingRepository = repository.fullName
                                                githubWorkingBranch = branchName
                                            }
                                            changes.forEach { change ->
                                                val existingSha = withContext(Dispatchers.IO) {
                                                    GitHubRepositoryClient.getFileSha(
                                                        token,
                                                        repository.fullName,
                                                        change.path,
                                                        branchName
                                                    )
                                                }
                                                withContext(Dispatchers.IO) {
                                                    GitHubRepositoryClient.writeFile(
                                                        token,
                                                        repository.fullName,
                                                        branchName,
                                                        change.path,
                                                        change.content,
                                                        "Add/update ${change.path} via SuperIA",
                                                        existingSha
                                                    )
                                                }
                                                completedPaths += change.path
                                                githubSavedPaths = completedPaths.toList()
                                            }
                                            githubFilesSaved = true
                                            githubWriteStatus = "${completedPaths.size} file salvati nel branch $branchName. Nessuna modifica è stata fatta al branch principale."
                                        } catch (error: Exception) {
                                            githubWriteStatus = "Salvataggio interrotto: ${completedPaths.size}/${changes.size} file salvati. ${error.message ?: "Errore GitHub"}"
                                        } finally {
                                            githubWriteBusy = false
                                        }
                                    }
                                }
                            ) { Text(if (githubWriteBusy) "Salvataggio…" else "Conferma e salva su GitHub") }
                        }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !githubWriteBusy && !githubBuildBusy,
                            onClick = { pendingGithubCodeChanges = null }
                        ) { Text("Chiudi") }
                    }
                )
            }

            if (showGithubBuildConfirm) {
                AlertDialog(
                    onDismissRequest = { if (!githubBuildBusy) showGithubBuildConfirm = false },
                    title = { Text("Avvia compilazione APK?") },
                    text = {
                        Text(
                            "GitHub Actions eseguirà il workflow android-stable-apk.yml sul branch $githubWorkingBranch. La build usa i segreti di firma configurati nel repository e può consumare minuti Actions.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !githubBuildBusy,
                            onClick = {
                                scope.launch {
                                    githubBuildBusy = true
                                    githubBuildStatus = "Invio richiesta di compilazione a GitHub Actions…"
                                    try {
                                        val token = withContext(Dispatchers.IO) { githubTokenStore.load() }
                                            ?: throw IllegalStateException("Token GitHub non disponibile.")
                                        withContext(Dispatchers.IO) {
                                            GitHubRepositoryClient.dispatchWorkflow(
                                                token,
                                                githubWorkingRepository,
                                                "android-stable-apk.yml",
                                                githubWorkingBranch
                                            )
                                        }
                                        githubBuildStatus = "Richiesta inviata. Verifica stato e artifact nella pagina GitHub Actions del repository."
                                    } catch (error: Exception) {
                                        githubBuildStatus = error.message ?: "Avvio compilazione non riuscito. Verifica che il workflow supporti workflow_dispatch sul branch predefinito."
                                    } finally {
                                        githubBuildBusy = false
                                        showGithubBuildConfirm = false
                                    }
                                }
                            }
                        ) { Text(if (githubBuildBusy) "Avvio…" else "Conferma compilazione") }
                    },
                    dismissButton = {
                        TextButton(enabled = !githubBuildBusy, onClick = { showGithubBuildConfirm = false }) { Text("Annulla") }
                    }
                )
            }

            messages.lastOrNull { it.pending }?.let { pendingLine ->
                if (generating) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.padding(2.dp),
                            strokeWidth = 2.dp
                        )
                        Text("SuperIA sta rispondendo…", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Vuoi continuare?", style = MaterialTheme.typography.titleSmall)
                        Text("Il tuo messaggio è al sicuro. Puoi continuare senza riscriverlo.", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            enabled = initialHistory.isSuccess && !generating,
                            onClick = {
                                scope.launch {
                                    generating = true
                                    runCatching { ChatGenerationForegroundService.start(context) }
                                    generationError = null
                                    val streamPersister = StreamHistoryPersister(historyStore, scope)
                                    try {
                                        val pendingIndexBefore = messages.indexOfFirst { it.id == pendingLine.id }
                                        val staleAssistant = messages.drop((pendingIndexBefore + 1).coerceAtLeast(0))
                                            .lastOrNull { it.role == "assistant" }
                                        if (staleAssistant?.text.isNullOrBlank()) {
                                            staleAssistant?.let { messages.remove(it) }
                                        }
                                        val retryRequestId = requestIdForRetry(pendingLine.requestId)
                                        val retryMessages = pendingLine.requestMessages ?: buildRequestMessages(
                                            messages.filterNot { it.pending || it.id == staleAssistant?.id },
                                            pendingLine.text,
                                            workspaceDocumentContext
                                        )
                                        val pendingPosition = messages.indexOfFirst { it.id == pendingLine.id }
                                        if (pendingPosition >= 0) {
                                            messages[pendingPosition] = pendingLine.copy(
                                                requestId = retryRequestId,
                                                requestMessages = retryMessages
                                            )
                                            // Freeze the exact provider payload before retrying. Reusing the
                                            // same request ID with changed memory/documents would conflict server-side.
                                            persistChatHistory(historyStore, messages)
                                        }
                                        val assistantLine = staleAssistant?.takeIf { it.text.isNotBlank() }
                                            ?: ChatLine(nextChatLineId(messages.map { it.id }, System.nanoTime()), "", "assistant").also { messages.add(it) }
                                        // Persist the assistant placeholder before opening the network stream.
                                        // Recovery after process death then sees a consistent transcript.
                                        persistChatHistory(historyStore, messages)
                                        var receivedNewOutput = false
                                        val onRetryDelta: suspend (String) -> Unit = { piece ->
                                            val index = messages.indexOfFirst { it.id == assistantLine.id }
                                            if (index >= 0) {
                                                val previous = messages[index].text
                                                messages[index] = messages[index].copy(
                                                    text = mergeRetryStreamDelta(previous, piece, receivedNewOutput)
                                                )
                                                receivedNewOutput = true
                                                streamPersister.onDelta(messages.toList())
                                            }
                                        }
                                        if (onlineConfigured) {
                                            OnlineAssistantClient.streamWithRecovery(
                                                OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                retryMessages,
                                                requestId = retryRequestId
                                            ) { piece, firstInAttempt ->
                                                val index = messages.indexOfFirst { it.id == assistantLine.id }
                                                if (index >= 0) {
                                                    val previous = messages[index].text
                                                    messages[index] = messages[index].copy(
                                                        text = if (firstInAttempt) piece else previous + piece
                                                    )
                                                    receivedNewOutput = true
                                                    streamPersister.onDelta(messages.toList())
                                                }
                                            }
                                        } else {
                                            OnlineAssistantClient.streamAnonymousHorde(retryMessages, onRetryDelta)
                                        }
                                        if (ChatSpeechText.isReadAloudRequest(pendingLine.text) && assistantLine.text.isNotBlank()) {
                                            pendingSpeech = assistantLine.id to assistantLine.text
                                        }
                                        val pendingIndex = messages.indexOfFirst { it.id == pendingLine.id }
                                        if (pendingIndex >= 0) messages[pendingIndex] = messages[pendingIndex].copy(pending = false, requestMessages = null)
                                        streamPersister.flush(messages.toList())
                                        storageError = null
                                    } catch (error: CancellationException) {
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                        throw error
                                    } catch (error: OutOfMemoryError) {
                                        generationError = "Memoria insufficiente durante la preparazione della richiesta. Riprova."
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                    } catch (error: Exception) {
                                        generationError = friendlyChatFailure(error)
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                    } finally {
                                        runCatching { ChatGenerationForegroundService.stop(context) }
                                        generating = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Continua") }
                    }
                    }
                }
            }

            weatherForecast?.let { forecast ->
                WeatherForecastCard(data = forecast, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (messages.isNotEmpty()) {
                LazyColumn(
                    state = messageListState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(messages, key = { it.id }) { line ->
                        Surface(
                            color = if (line.role == "assistant")
                                MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = 20.dp,
                                bottomEnd = if (line.role == "assistant") 20.dp else 6.dp,
                                bottomStart = if (line.role == "assistant") 6.dp else 20.dp
                            ),
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .align(
                                    if (line.role == "assistant") androidx.compose.ui.Alignment.Start
                                    else androidx.compose.ui.Alignment.End
                                )
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                var showMessageActions by remember(line.id) { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (line.role == "assistant") "SuperIA" else "Tu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box {
                                        IconButton(onClick = { showMessageActions = true }) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "Azioni messaggio")
                                        }
                                        DropdownMenu(expanded = showMessageActions, onDismissRequest = { showMessageActions = false }) {
                                            DropdownMenuItem(text = { Text("Copia") }, enabled = line.text.isNotBlank(), onClick = {
                                                showMessageActions = false
                                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Messaggio SuperIA", line.text))
                                                Toast.makeText(context, "Messaggio copiato", Toast.LENGTH_SHORT).show()
                                            })
                                            if (line.role == "assistant") {
                                                DropdownMenuItem(
                                                    text = { Text("Prepara modifiche GitHub") },
                                                    enabled = line.text.contains("@@@FILE:") && !generating && !githubWriteBusy,
                                                    onClick = {
                                                        showMessageActions = false
                                                        if (!githubConnected) {
                                                            Toast.makeText(context, "Collega prima GitHub nelle Impostazioni.", Toast.LENGTH_LONG).show()
                                                        } else if (selectedGithubRepository.isBlank()) {
                                                            Toast.makeText(context, "Seleziona prima un repository GitHub nelle Impostazioni.", Toast.LENGTH_LONG).show()
                                                        } else {
                                                            runCatching { GitHubCodeChangeParser.parse(line.text) }
                                                                .onSuccess { changes ->
                                                                    pendingGithubCodeChanges = changes
                                                                    githubPreviewRepository = selectedGithubRepository
                                                                    githubWorkingRepository = ""
                                                                    githubWorkingBranch = ""
                                                                    githubFilesSaved = false
                                                                    githubSavedPaths = emptyList()
                                                                    githubWriteStatus = null
                                                                    githubBuildStatus = null
                                                                }
                                                                .onFailure { error ->
                                                                    Toast.makeText(context, error.message ?: "Codice GitHub non valido.", Toast.LENGTH_LONG).show()
                                                                }
                                                        }
                                                    }
                                                )
                                                DropdownMenuItem(text = { Text(if (speakingMessageId == line.id) "Ferma lettura" else "Ascolta") }, enabled = line.text.isNotBlank() && speechReady, onClick = {
                                                    showMessageActions = false
                                                    speakMessage(line.id, line.text)
                                                })
                                                DropdownMenuItem(text = { Text("Salva Markdown") }, enabled = line.text.isNotBlank() && !generating, onClick = {
                                                    showMessageActions = false
                                                    val title = ChatDocumentExport.suggestedFileName(activeWorkspace?.title ?: "documento-superia")
                                                    pendingMarkdownExport = ChatDocumentExport.toMarkdown(activeWorkspace?.title ?: "Documento creato con SuperIA", line.text)
                                                    exportMarkdownPicker.launch(title)
                                                })
                                                DropdownMenuItem(text = { Text("Salva PDF") }, enabled = line.text.isNotBlank() && !generating, onClick = {
                                                    showMessageActions = false
                                                    val title = activeWorkspace?.title ?: "Documento creato con SuperIA"
                                                    val markdown = ChatDocumentExport.toMarkdown(title, line.text)
                                                    scope.launch {
                                                        try {
                                                            attachmentStatus = "Preparazione delle immagini allegate per PDF…"
                                                            val images = loadChatDocumentImages(context, selectedWorkspaceId, mediaAssets)
                                                            pendingPdfExport = Triple(title, markdown, images)
                                                            exportPdfPicker.launch(ChatDocumentExport.suggestedFileName(title).removeSuffix(".md") + ".pdf")
                                                            attachmentStatus = if (images.isEmpty()) "Nessuna immagine PNG/JPEG pronta da inserire nel PDF." else "${images.size} immagini della chat verranno inserite nel PDF."
                                                        } catch (error: CancellationException) { throw error }
                                                        catch (error: Exception) { exportStatus = error.message ?: "Preparazione immagini per PDF non riuscita." }
                                                    }
                                                })
                                                DropdownMenuItem(text = { Text("Salva DOCX") }, enabled = line.text.isNotBlank() && !generating, onClick = {
                                                    showMessageActions = false
                                                    val title = activeWorkspace?.title ?: "Documento creato con SuperIA"
                                                    val markdown = ChatDocumentExport.toMarkdown(title, line.text)
                                                    scope.launch {
                                                        try {
                                                            attachmentStatus = "Preparazione delle immagini allegate per Word…"
                                                            val images = loadChatDocumentImages(context, selectedWorkspaceId, mediaAssets)
                                                            pendingDocxExport = Triple(title, markdown, images)
                                                            exportDocxPicker.launch(ChatDocumentExport.suggestedFileName(title).removeSuffix(".md") + ".docx")
                                                            attachmentStatus = if (images.isEmpty()) "Nessuna immagine PNG/JPEG pronta da inserire nel documento Word." else "${images.size} immagini della chat verranno inserite nel documento Word."
                                                        } catch (error: CancellationException) { throw error }
                                                        catch (error: Exception) { exportStatus = error.message ?: "Preparazione immagini per DOCX non riuscita." }
                                                    }
                                                })
                                                DropdownMenuItem(text = { Text("Condividi / Google Docs") }, enabled = line.text.isNotBlank(), onClick = {
                                                    showMessageActions = false
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, "Documento creato con SuperIA")
                                                        putExtra(Intent.EXTRA_TEXT, line.text)
                                                    }
                                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Condividi con")) }
                                                        .onFailure { Toast.makeText(context, "Nessuna app compatibile per condividere il testo", Toast.LENGTH_SHORT).show() }
                                                })
                                            }
                                        }
                                    }
                                }
                                line.attachmentAssetIds.mapNotNull { assetId ->
                                    mediaAssets.firstOrNull { it.id == assetId && it.workspaceId == selectedWorkspaceId }
                                }.forEach { asset ->
                                    ChatMessageAttachmentPreview(
                                        workspaceId = selectedWorkspaceId,
                                        asset = asset,
                                        context = context
                                    )
                                }
                                val expanded = remember(line.id) { mutableStateOf(false) }
                                SelectionContainer {
                                    MarkdownMessageText(
                                        markdown = line.text,
                                        maxLines = if (expanded.value) Int.MAX_VALUE else 16,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (line.text.lines().size > 16) {
                                    TextButton(onClick = { expanded.value = !expanded.value }) {
                                        Text(if (expanded.value) "Mostra meno" else "Mostra tutto")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 22.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            "S",
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "Ciao, sono SuperIA",
                        modifier = Modifier.padding(top = 18.dp),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        "Cosa vuoi fare oggi?",
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Scrivi qui sotto oppure allega foto, video, audio e documenti con il pulsante +.",
                        modifier = Modifier.padding(top = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            speechError?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            attachmentStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            if (mediaAssets.isNotEmpty()) {
                Text(
                    "${mediaAssets.count { it.mediaKind != MediaKind.OTHER }} media disponibili per l'editor",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val chatMediaAssets = mediaAssets.filter {
                it.workspaceId == selectedWorkspaceId &&
                    it.mediaKind in setOf(MediaKind.IMAGE, MediaKind.VIDEO) &&
                    it.state == MediaAssetState.READY &&
                    it.source != MediaAssetSource.AI_MASK
            }.take(8)
            if (chatMediaAssets.isNotEmpty()) {
                Text(
                    "Allegati",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chatMediaAssets.forEach { asset ->
                        EncryptedChatImagePreview(
                            workspaceId = selectedWorkspaceId,
                            asset = asset,
                            context = context,
                            onRemove = {
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            // Remove the encrypted original and metadata, not just its chat thumbnail.
                                            MediaWorkspaceRepository(context, selectedWorkspaceId).deleteAsset(asset.id)
                                        }
                                        mediaAssets = mediaAssets.filterNot { it.id == asset.id }
                                        attachmentStatus = "Allegato rimosso."
                                    } catch (error: Exception) {
                                        attachmentStatus = error.message ?: "Impossibile rimuovere l'allegato."
                                    }
                                }
                            }
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 1.dp
            ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Box {
                    IconButton(
                        enabled = !importingDocument && !selectingDocument && !generating,
                        onClick = { showAttachmentMenu = true }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Allega contenuto")
                    }
                    DropdownMenu(
                        expanded = showAttachmentMenu,
                        onDismissRequest = { showAttachmentMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Apri editor media") },
                            enabled = !importingDocument && mediaAssets.any { it.mediaKind != MediaKind.OTHER },
                            onClick = {
                                showAttachmentMenu = false
                                scope.launch {
                                    val loaded = withContext(Dispatchers.IO) {
                                        MediaWorkspaceRepository(context, selectedWorkspaceId).list()
                                    }
                                    mediaAssets = loaded
                                    val visual = loaded.filter { it.mediaKind == MediaKind.VIDEO || it.mediaKind == MediaKind.IMAGE }
                                    val audio = loaded.filter { it.mediaKind == MediaKind.AUDIO }
                                    val tracks = buildList {
                                        if (visual.isNotEmpty()) add(
                                            EditorTrack(
                                                id = "visual-track",
                                                name = "Video e foto",
                                                kind = EditorMediaKind.VIDEO,
                                                clips = visual.mapIndexed { index, asset ->
                                                    EditorClip(
                                                        id = "asset-${asset.id}",
                                                        assetId = asset.id,
                                                        kind = if (asset.mediaKind == MediaKind.VIDEO) EditorMediaKind.VIDEO else EditorMediaKind.IMAGE,
                                                        startMs = visual.take(index).sumOf { it.durationMs ?: 5_000L },
                                                        durationMs = asset.durationMs ?: 5_000L,
                                                        title = when {
                                                            asset.mediaKind == MediaKind.VIDEO && asset.durationMs == null -> "Video ${index + 1} · durata stimata"
                                                            asset.mediaKind == MediaKind.IMAGE -> "Foto ${index + 1} · 5 s iniziali"
                                                            else -> "Video ${index + 1}"
                                                        }
                                                    )
                                                }
                                            )
                                        )
                                        if (audio.isNotEmpty()) add(
                                            EditorTrack(
                                                id = "audio-track",
                                                name = "Audio",
                                                kind = EditorMediaKind.AUDIO,
                                                clips = audio.mapIndexed { index, asset ->
                                                    EditorClip(
                                                        id = "asset-${asset.id}",
                                                        assetId = asset.id,
                                                        kind = EditorMediaKind.AUDIO,
                                                        startMs = audio.take(index).sumOf { it.durationMs ?: 5_000L },
                                                        durationMs = asset.durationMs ?: 5_000L,
                                                        title = if (asset.durationMs == null) "Audio ${index + 1} · durata stimata" else "Audio ${index + 1}"
                                                    )
                                                }
                                            )
                                        )
                                    }
                                    val savedProjectResult = runCatching {
                                        withContext(Dispatchers.IO) { historyStore.loadEditorProject() }
                                    }
                                    val savedProject = savedProjectResult.getOrElse { error ->
                                        editorLoadError = error.message ?: "Archivio progetto non leggibile."
                                        editorSaveStatus = "Progetto non caricato: archivio conservato senza sovrascriverlo."
                                        return@launch
                                    }
                                    editorLoadError = null
                                    editorProject = savedProject ?: EditorProject(
                                        id = "workspace-${selectedWorkspaceId}",
                                        name = activeWorkspace?.title ?: "Progetto SuperIA",
                                        tracks = tracks
                                    ).also { initialProject ->
                                        withContext(Dispatchers.IO) {
                                            historyStore.saveEditorProject(initialProject)
                                        }
                                    }
                                    editorSaveStatus = "Progetto editor salvato in modo cifrato."
                                    showTimelineEditor = true
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Genera immagine con AI") },
                            enabled = !importingDocument && !selectingDocument && !imageGenerationBusy,
                            onClick = {
                                showAttachmentMenu = false
                                imageGenerationPrompt = ""
                                imageGenerationDatasetConsent = false
                                showImageGenerationDialog = true
                            }
                        )
                        if (mediaAssets.any { it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY }) {
                            DropdownMenuItem(
                                text = { Text("Modifica una foto con AI") },
                                enabled = !importingDocument && !selectingDocument && !imageGenerationBusy,
                                onClick = {
                                    showAttachmentMenu = false
                                    val latestImage = mediaAssets.firstOrNull {
                                        it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY
                                    }
                                    selectedAiSourceAssetId = latestImage?.id
                                    selectedAiMaskAssetId = null
                                    imageEditPrompt = ""
                                    imageEditTransferConsent = false
                                    showImageEditDialog = latestImage != null
                                }
                            )
                        }
                        if (mediaAssets.any { it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY && it.source != MediaAssetSource.AI_MASK }) {
                            DropdownMenuItem(
                                text = { Text("Modifica una zona con AI") },
                                enabled = !importingDocument && !selectingDocument && !imageGenerationBusy,
                                onClick = {
                                    showAttachmentMenu = false
                                    val sourceAsset = mediaAssets.firstOrNull {
                                        it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY && it.source != MediaAssetSource.AI_MASK
                                    }
                                    if (sourceAsset != null) {
                                        selectedAiSourceAssetId = sourceAsset.id
                                        selectedAiMaskAssetId = null
                                        val targetWorkspaceId = selectedWorkspaceId
                                        scope.launch {
                                            try {
                                                val bitmap = withContext(Dispatchers.IO) {
                                                    val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                                                    val bytes = repository.readImageForAi(sourceAsset.id)
                                                    try {
                                                        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                                                        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Foto sorgente non leggibile." }
                                                        var sample = 1
                                                        while (bounds.outWidth / sample > 3072 || bounds.outHeight / sample > 3072) sample *= 2
                                                        android.graphics.BitmapFactory.decodeByteArray(
                                                            bytes, 0, bytes.size,
                                                            android.graphics.BitmapFactory.Options().apply {
                                                                inSampleSize = sample
                                                                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                                                            }
                                                        ) ?: error("Impossibile aprire la foto per la maschera.")
                                                    } finally {
                                                        bytes.fill(0)
                                                    }
                                                }
                                                inpaintingSourceBitmap = bitmap
                                                showInpaintingMaskEditor = true
                                            } catch (error: Exception) {
                                                attachmentStatus = error.message ?: "Impossibile preparare la foto per la maschera."
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Allega foto, video o file") },
                            enabled = !importingDocument && !selectingDocument,
                            onClick = {
                                showAttachmentMenu = false
                                pendingMediaWorkspaceId = selectedWorkspaceId
                                selectingDocument = true
                                allFilesPicker.launch(arrayOf("*/*"))
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Messaggio a SuperIA") },
                    shape = RoundedCornerShape(22.dp),
                    maxLines = 4
                )
                IconButton(
                    enabled = draft.isNotBlank() && initialHistory.isSuccess && !generating && messages.none { it.pending },
                    onClick = {
                        val request = draft.trim()
                        if (request.isNotEmpty()) {
                            val currentWorkspace = activeWorkspace
                            if (currentWorkspace != null && messages.isEmpty() &&
                                currentWorkspace.title in setOf("Nuovo progetto", "Nuova chat", "Nuova conversazione")) {
                                val suggestedTitle = generatedChatTitle(request)
                                runCatching {
                                    workspaceStore.rename(selectedWorkspaceId, suggestedTitle)
                                    workspaces = workspaceStore.list(includeArchived = true)
                                }.onFailure { storageError = it.message ?: "Titolo automatico non salvato." }
                            }
                            val capability = ChatCapabilityRouter.route(request)
                            if (capability != ChatCapability.NONE) {
                                val messageAttachmentIds = mediaAssets.filter {
                                    it.workspaceId == selectedWorkspaceId && it.state == MediaAssetState.READY
                                }.map { it.id }
                                val userLine = ChatLine(
                                    nextChatLineId(messages.map { it.id }, System.nanoTime()),
                                    request, "user", attachmentAssetIds = messageAttachmentIds
                                )
                                val response = when (capability) {
                                    ChatCapability.VIDEO_MONTAGE -> if (mediaAssets.none { it.mediaKind == MediaKind.IMAGE || it.mediaKind == MediaKind.VIDEO }) {
                                        "Ho riconosciuto una richiesta di montaggio video. Allega prima foto o video con il pulsante +: li inserirò automaticamente nella timeline della chat."
                                    } else "Ho riconosciuto la richiesta di montaggio. Sto preparando la timeline con i file allegati a questa chat."
                                    ChatCapability.VIDEO_GENERATION -> "Ho riconosciuto che vuoi generare un video da un testo. La generazione video tramite IA non è ancora collegata a un provider verificato e gratuito in SuperIA; non ti mostrerò un video finto. Posso invece montare foto e video che alleghi qui."
                                    ChatCapability.IMAGE_GENERATION -> "Ho riconosciuto che vuoi generare un'immagine. La generazione immagini tramite IA non è ancora collegata a un provider verificato e gratuito in SuperIA; non ti mostrerò un'immagine finta."
                                    ChatCapability.IMAGE_EDIT -> if (mediaAssets.any {
                                        it.workspaceId == selectedWorkspaceId &&
                                            it.mediaKind == MediaKind.IMAGE && it.state == MediaAssetState.READY
                                    }) "Ho individuato la foto allegata. Avvio subito la modifica AI."
                                    else "Per modificare una foto, allegala prima a questa chat e poi descrivi la modifica."
                                    ChatCapability.NONE -> ""
                                }
                                val assistantLine = ChatLine(nextChatLineId(listOf(userLine.id), System.nanoTime()), response, "assistant")
                                messages.add(userLine)
                                messages.add(assistantLine)
                                draft = ""
                                scope.launch {
                                    generating = true
                                    try {
                                        if (capability == ChatCapability.VIDEO_MONTAGE && mediaAssets.any { it.mediaKind == MediaKind.IMAGE || it.mediaKind == MediaKind.VIDEO }) {
                                            val project = ChatMediaProjectBuilder.addAssets(editorProject, selectedWorkspaceId, activeWorkspace?.title ?: "Progetto SuperIA", mediaAssets)
                                            withContext(Dispatchers.IO) { historyStore.saveEditorProject(project) }
                                            editorProject = project
                                            editorSaveStatus = "Progetto editor salvato in modo cifrato."
                                            showTimelineEditor = true
                                            val index = messages.indexOfFirst { it.id == assistantLine.id }
                                            if (index >= 0) messages[index] = assistantLine.copy(text = "Ho preparato la timeline con ${project.tracks.sumOf { it.clips.size }} clip. Puoi regolare ordine e durata e usare Esporta per creare il file MP4.")
                                        } else if (capability == ChatCapability.IMAGE_EDIT) {
                                            val latestImage = mediaAssets.lastOrNull {
                                                it.workspaceId == selectedWorkspaceId &&
                                                    it.mediaKind == MediaKind.IMAGE &&
                                                    it.state == MediaAssetState.READY
                                            }
                                            if (latestImage != null) {
                                                selectedAiSourceAssetId = latestImage.id
                                                selectedAiMaskAssetId = null
                                                imageEditPrompt = request
                                                imageEditTransferConsent = true
                                                showImageEditDialog = false
                                                imageGenerationBusy = true
                                                attachmentStatus = "Avvio automatico della modifica AI della foto…"
                                                val targetWorkspaceId = selectedWorkspaceId
                                                val sourceAssetId = latestImage.id
                                                val maskAssetId = selectedAiMaskAssetId
                                                scope.launch {
                                                    var generatedBitmap: android.graphics.Bitmap? = null
                                                    try {
                                                        val repository = MediaWorkspaceRepository(context, targetWorkspaceId)
                                                        val editRequest = MediaAiRequest(
                                                            requestId = java.util.UUID.randomUUID().toString(),
                                                            operation = if (maskAssetId != null) MediaAiOperation.IMAGE_INPAINT else MediaAiOperation.IMAGE_EDIT,
                                                            prompt = request,
                                                            inputAssetIds = listOf(sourceAssetId),
                                                            maskAssetId = maskAssetId,
                                                            userApprovedOnlineTransfer = true
                                                        )
                                                        val outcome = withContext(Dispatchers.IO) {
                                                            MediaAiOrchestrator(listOf(AiHordeRoutedProvider(AiHordeImageProvider(
                                                                sourceAssetReader = { assetId -> repository.readImageForAi(assetId) },
                                                                sourceMaskReader = { maskId -> repository.readMaskForAi(maskId) }
                                                            )))).execute(editRequest)
                                                        }
                                                        when (outcome) {
                                                            is MediaAiOrchestrationResult.Success -> {
                                                                val output = outcome.result.outputs.first()
                                                                generatedBitmap = withContext(Dispatchers.IO) {
                                                                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                                                    android.graphics.BitmapFactory.decodeByteArray(output.bytes, 0, output.bytes.size, bounds)
                                                                    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "AI Horde ha restituito un'immagine non leggibile." }
                                                                    var sample = 1
                                                                    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                                                                    android.graphics.BitmapFactory.decodeByteArray(output.bytes, 0, output.bytes.size,
                                                                        android.graphics.BitmapFactory.Options().apply {
                                                                            inSampleSize = sample
                                                                            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                                                                        }) ?: error("Impossibile decodificare la foto modificata.")
                                                                }
                                                                val savedOutput = repository.importGenerated(output)
                                                                if (selectedWorkspaceId == targetWorkspaceId) {
                                                                    mediaAssets = withContext(Dispatchers.IO) { repository.list() }
                                                                    val assistantIndex = messages.indexOfFirst { it.id == assistantLine.id }
                                                                    if (assistantIndex >= 0) {
                                                                        messages[assistantIndex] = messages[assistantIndex].copy(
                                                                            attachmentAssetIds = listOf(savedOutput.id)
                                                                        )
                                                                        persistChatHistory(historyStore, messages)
                                                                    }
                                                                    attachmentStatus = "Modifica AI completata: originale conservato, nuova foto mostrata nella chat e salvata."
                                                                }
                                                            }
                                                            is MediaAiOrchestrationResult.NoCompatibleProvider -> attachmentStatus = outcome.reason
                                                            is MediaAiOrchestrationResult.AllProvidersFailed -> attachmentStatus =
                                                                outcome.failures.joinToString("; ") { it.message }.ifBlank { "La modifica AI non è riuscita." }
                                                        }
                                                    } catch (error: CancellationException) {
                                                        throw error
                                                    } catch (error: Exception) {
                                                        attachmentStatus = error.message ?: "Modifica AI non riuscita."
                                                    } finally {
                                                        generatedBitmap?.takeIf { !it.isRecycled }?.recycle()
                                                        if (maskAssetId != null) withContext(NonCancellable + Dispatchers.IO) {
                                                            runCatching { MediaWorkspaceRepository(context, targetWorkspaceId).deleteAsset(maskAssetId) }
                                                        }
                                                        selectedAiMaskAssetId = null
                                                        imageGenerationBusy = false
                                                    }
                                                }
                                            }
                                        }
                                        persistChatHistory(historyStore, messages)
                                        storageError = null
                                    } catch (error: Exception) {
                                        generationError = error.message ?: "Impossibile preparare il progetto multimediale."
                                    } finally {
                                        generating = false
                                    }
                                }
                            } else {
                                val contextHistory = messages.toList()
                                val messageAttachmentIds = mediaAssets.filter {
                                    it.workspaceId == selectedWorkspaceId && it.state == MediaAssetState.READY
                                }.map { it.id }
                                val userLine = ChatLine(
                                    nextChatLineId(messages.map { it.id }, System.nanoTime()),
                                    request, "user", pending = true,
                                    requestId = java.util.UUID.randomUUID().toString(),
                                    attachmentAssetIds = messageAttachmentIds
                                )
                                messages.add(userLine)
                                draft = ""
                                scope.launch {
                                    generating = true
                                    runCatching { ChatGenerationForegroundService.start(context) }
                                    generationError = null
                                    val streamPersister = StreamHistoryPersister(historyStore, scope)
                                    try {
                                        persistChatHistory(historyStore, messages)
                                        storageError = null
                                        var messagesWithHistory = buildRequestMessages(contextHistory, request, workspaceDocumentContext)
                                        val availableImageNames = mediaAssets.filter {
                                            it.workspaceId == selectedWorkspaceId &&
                                                it.state == MediaAssetState.READY &&
                                                it.mimeType in setOf("image/jpeg", "image/png")
                                        }.take(10).map { "immagine-${it.id}" }
                                        messagesWithHistory = ChatDocumentImagePromptContext.appendAvailableImages(
                                            messagesWithHistory,
                                            availableImageNames
                                        )
                                        if (ChatResearchIntent.requiresWeather(request)) {
                                            val location = ChatResearchIntent.weatherLocation(request).orEmpty()
                                            try {
                                                weatherForecast = null
                                                val weatherResult = OnlineResearchClient.fetchWeather(location)
                                                messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                    messagesWithHistory,
                                                    weatherResult.first
                                                )
                                                weatherForecast = weatherResult.second
                                                attachmentStatus = "Meteo aggiornato per $location direttamente da Open-Meteo: condizioni attuali e previsioni orarie e dei prossimi 7 giorni aggiunte alla chat."
                                            } catch (weatherFailure: Exception) {
                                                if (weatherFailure is CancellationException) throw weatherFailure
                                                weatherForecast = null
                                                messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                    messagesWithHistory,
                                                    "",
                                                    "consultazione meteo non riuscita: ${weatherFailure.message ?: "servizio non disponibile"}",
                                                    failureLabel = "Consultazione meteo non riuscita"
                                                )
                                                attachmentStatus = "Meteo non disponibile: SuperIA segnalerà che non ha potuto consultare dati aggiornati."
                                            }
                                        } else if (ChatResearchIntent.requiresTraffic(request)) {
                                            val roadOrPlace = ChatResearchIntent.trafficQuery(request).orEmpty()
                                            if (onlineConfigured) {
                                                try {
                                                    val alerts = OnlineResearchClient.searchTraffic(
                                                        OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                        roadOrPlace
                                                    )
                                                    messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                        messagesWithHistory,
                                                        alerts,
                                                        failure = if (alerts.isEmpty()) {
                                                            "Il feed CCISS non ha restituito segnalazioni per questa ricerca; questo NON significa che la strada sia libera."
                                                        } else null
                                                    )
                                                    attachmentStatus = if (alerts.isEmpty()) {
                                                        "Nessuna segnalazione CCISS trovata per $roadOrPlace. L'assenza di risultati non indica strada libera."
                                                    } else {
                                                        "Segnalazioni CCISS trovate per $roadOrPlace: ${alerts.size}. Sono avvisi pubblicati, non una garanzia di copertura completa."
                                                    }
                                                } catch (trafficFailure: Exception) {
                                                    if (trafficFailure is CancellationException) throw trafficFailure
                                                    messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                        messagesWithHistory,
                                                        "Non è stato possibile verificare il feed CCISS per $roadOrPlace. Non inventare incidenti, code, chiusure, velocità o tempi di percorrenza. Indica che il servizio è temporaneamente non disponibile e rimanda alla fonte ufficiale https://www.cciss.it/web/cciss/homepage.",
                                                        maxContextCharacters = 2_000,
                                                        failureLabel = "Traffico CCISS non disponibile"
                                                    )
                                                    attachmentStatus = "Feed CCISS temporaneamente non disponibile; nessuna condizione stradale è stata inventata."
                                                }
                                            } else {
                                                messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                    messagesWithHistory,
                                                    "L'utente chiede informazioni sul traffico per $roadOrPlace. Il backend SuperIA non è collegato: non inventare incidenti, code, chiusure o tempi. Indica la fonte ufficiale CCISS https://www.cciss.it/web/cciss/homepage.",
                                                    maxContextCharacters = 2_000,
                                                    failureLabel = "Traffico live non disponibile"
                                                )
                                                attachmentStatus = "Collega il backend SuperIA per consultare le ultime segnalazioni CCISS."
                                            }
                                        } else if (ChatResearchIntent.requiresNews(request)) {
                                            val topic = ChatResearchIntent.newsQuery(request).orEmpty()
                                            if (onlineConfigured) {
                                                try {
                                                    val articles = OnlineResearchClient.searchNews(
                                                        OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                        topic
                                                    )
                                                    messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                        messagesWithHistory,
                                                        articles,
                                                        failure = if (articles.isEmpty()) "GDELT non ha restituito articoli recenti per questo argomento" else null
                                                    )
                                                    attachmentStatus = if (articles.isEmpty()) {
                                                        "Ricerca notizie completata: nessun articolo recente trovato per $topic."
                                                    } else {
                                                        "Notizie recenti su $topic: ${articles.size} articoli aggiunti alla chat. Fonte: GDELT Project."
                                                    }
                                                } catch (newsFailure: Exception) {
                                                    if (newsFailure is CancellationException) throw newsFailure
                                                    messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                        messagesWithHistory,
                                                        emptyList(),
                                                        newsFailure.message ?: "servizio notizie non disponibile"
                                                    )
                                                    attachmentStatus = "Notizie aggiornate non disponibili; SuperIA segnalerà che non ha potuto verificarle."
                                                }
                                            } else {
                                                messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                    messagesWithHistory,
                                                    emptyList(),
                                                    "collega il dispositivo al backend gratuito SuperIA per consultare le notizie"
                                                )
                                                attachmentStatus = "Per consultare le notizie aggiornate, collega prima il backend gratuito nelle Impostazioni."
                                            }
                                        } else if (ChatResearchIntent.requiresScholarlyResearch(request)) {
                                            if (onlineConfigured) {
                                                try {
                                                    val scholarly = OnlineResearchClient.searchScholarly(
                                                        OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                        request
                                                    )
                                                    val crossref = try {
                                                        OnlineResearchClient.searchCrossref(
                                                            OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                            request
                                                        )
                                                    } catch (error: CancellationException) {
                                                        throw error
                                                    } catch (_: Exception) {
                                                        emptyList()
                                                    }
                                                    val arxiv = try {
                                                        OnlineResearchClient.searchArxiv(
                                                            OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                            request
                                                        )
                                                    } catch (error: CancellationException) {
                                                        throw error
                                                    } catch (_: Exception) {
                                                        emptyList()
                                                    }
                                                    val formatted = ChatResearchContextFormatter.format(
                                                        scholarly = scholarly,
                                                        references = crossref,
                                                        arxiv = arxiv
                                                    )
                                                    messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                        messagesWithHistory,
                                                        formatted,
                                                        if (scholarly.isEmpty() && crossref.isEmpty() && arxiv.isEmpty()) {
                                                            "nessuna pubblicazione è stata restituita dai cataloghi consultati"
                                                        } else null
                                                    )
                                                    val count = scholarly.size + crossref.size + arxiv.size
                                                    attachmentStatus = "Ricerca scientifica completata: $count risultati bibliografici aggiunti al contesto della chat."
                                                } catch (researchFailure: Exception) {
                                                    if (researchFailure is CancellationException) throw researchFailure
                                                    messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                        messagesWithHistory,
                                                        "",
                                                        researchFailure.message ?: "servizio non disponibile"
                                                    )
                                                    attachmentStatus = "Ricerca scientifica non disponibile: SuperIA segnalerà che non ha consultato fonti scientifiche aggiornate."
                                                }
                                            } else {
                                                messagesWithHistory = ChatResearchIntent.appendFormattedResearchContext(
                                                    messagesWithHistory,
                                                    "",
                                                    "collega il dispositivo al backend gratuito SuperIA per consultare le pubblicazioni"
                                                )
                                                attachmentStatus = "Per consultare studi e pubblicazioni, collega prima il backend gratuito nelle Impostazioni."
                                            }
                                        } else if (ChatResearchIntent.requiresWebResearch(request)) {
                                            if (onlineConfigured) {
                                                try {
                                                    val sources = OnlineResearchClient.searchWeb(
                                                        OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                        request
                                                    )
                                                    messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                        messagesWithHistory,
                                                        sources
                                                    )
                                                    attachmentStatus = if (sources.isEmpty()) {
                                                        "Ricerca web completata: nessuna fonte utile trovata."
                                                    } else {
                                                        "Ricerca web completata: ${sources.size} fonti aggiunte al contesto della chat."
                                                    }
                                                } catch (researchFailure: Exception) {
                                                    if (researchFailure is CancellationException) throw researchFailure
                                                    messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                        messagesWithHistory,
                                                        emptyList(),
                                                        researchFailure.message ?: "servizio non disponibile"
                                                    )
                                                    attachmentStatus = "Ricerca web non disponibile; SuperIA risponderà segnalando che non ha verificato fonti aggiornate."
                                                }
                                            } else {
                                                messagesWithHistory = ChatResearchIntent.appendResearchContext(
                                                    messagesWithHistory,
                                                    emptyList(),
                                                    "collega il dispositivo al backend gratuito SuperIA per consultare il web"
                                                )
                                                attachmentStatus = "Per consultare fonti aggiornate, collega prima il backend gratuito nelle Impostazioni."
                                            }
                                        }
                                        val payloadPendingIndex = messages.indexOfFirst { it.id == userLine.id }
                                        if (payloadPendingIndex >= 0) {
                                            messages[payloadPendingIndex] = userLine.copy(requestMessages = messagesWithHistory)
                                            persistChatHistory(historyStore, messages)
                                        }
                                        val assistantLine = ChatLine(nextChatLineId(messages.map { it.id }, System.nanoTime()), "", "assistant")
                                        messages.add(assistantLine)
                                        persistChatHistory(historyStore, messages)
                                        val onChatDelta: suspend (String) -> Unit = { piece ->
                                            val index = messages.indexOfFirst { it.id == assistantLine.id }
                                            if (index >= 0) {
                                                messages[index] = messages[index].copy(text = messages[index].text + piece)
                                                streamPersister.onDelta(messages.toList())
                                            }
                                        }
                                        if (onlineConfigured) {
                                            OnlineAssistantClient.streamWithRecovery(
                                                OnlineConnectionConfig(pairedEndpoint, backendToken),
                                                messagesWithHistory,
                                                requestId = userLine.requestId ?: java.util.UUID.randomUUID().toString()
                                            ) { piece, firstInAttempt ->
                                                val index = messages.indexOfFirst { it.id == assistantLine.id }
                                                if (index >= 0) {
                                                    val previous = messages[index].text
                                                    messages[index] = messages[index].copy(
                                                        text = if (firstInAttempt) piece else previous + piece
                                                    )
                                                    streamPersister.onDelta(messages.toList())
                                                }
                                            }
                                        } else {
                                            OnlineAssistantClient.streamAnonymousHorde(messagesWithHistory, onChatDelta)
                                        }
                                        if (ChatSpeechText.isReadAloudRequest(request) && assistantLine.text.isNotBlank()) {
                                            pendingSpeech = assistantLine.id to assistantLine.text
                                        }
                                        val pendingIndex = messages.indexOfFirst { it.id == userLine.id }
                                        if (pendingIndex >= 0) messages[pendingIndex] = userLine.copy(pending = false, requestMessages = null)
                                        streamPersister.flush(messages.toList())
                                    } catch (error: CancellationException) {
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                        throw error
                                    } catch (error: OutOfMemoryError) {
                                        generationError = "Memoria insufficiente durante l'inferenza. Chiudi le altre app e riprova."
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                    } catch (error: Exception) {
                                        generationError = friendlyChatFailure(error)
                                        runCatching { withContext(NonCancellable) { streamPersister.flush(messages) } }
                                    } finally {
                                        runCatching { ChatGenerationForegroundService.stop(context) }
                                        generating = false
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Surface(shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.Send, contentDescription = "Invia messaggio",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp))
                    }
                }
            }
            }
            exportStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            storageError?.let {
                Text("Problema con la cronologia protetta: $it", color = MaterialTheme.colorScheme.error)
            }
            generationError?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!onlineConfigured) {
                Text(
                    "Chat gratuita anonima AI Horde attiva: le richieste sono elaborate da volontari. Evita password e dati sensibili. Le altre funzioni online richiedono il backend SuperIA.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}




/** Displays the encrypted media files associated with one persisted chat message. */
@Composable
private fun ChatMessageAttachmentPreview(
    workspaceId: String,
    asset: MediaAsset,
    context: android.content.Context
) {
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = workspaceId,
        key2 = asset.id
    ) {
        value = if (asset.mediaKind != MediaKind.IMAGE) null else withContext(Dispatchers.IO) {
            runCatching {
                val bytes = MediaWorkspaceRepository(context, workspaceId)
                    .openDecrypted(asset.id).use { it.readBytes() }
                try {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null
                    else {
                        var sample = 1
                        while (bounds.outWidth / sample > 960 || bounds.outHeight / sample > 960) sample *= 2
                        android.graphics.BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.size,
                            android.graphics.BitmapFactory.Options().apply {
                                inSampleSize = sample
                                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                            }
                        )
                    }
                } finally {
                    bytes.fill(0)
                }
            }.getOrNull()
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        if (asset.mediaKind == MediaKind.IMAGE && bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Foto allegata al messaggio",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp).clickable {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(asset.contentUri), asset.mimeType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        )
                    }
                }
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    when (asset.mediaKind) {
                        MediaKind.VIDEO -> "▶"
                        MediaKind.IMAGE -> "▧"
                        else -> "📎"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                Column {
                    Text(
                        when (asset.mediaKind) {
                            MediaKind.VIDEO -> "Video allegato"
                            MediaKind.IMAGE -> "Foto allegata"
                            else -> "File allegato"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(asset.mimeType, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Renders a thumbnail from the encrypted workspace copy. The original picker
 * URI is deliberately not reopened, so previews remain available after import.
 * Decoding runs off the UI thread and downsamples large photos for chat scrolling.
 */
@Composable
private fun EncryptedChatImagePreview(
    workspaceId: String,
    asset: MediaAsset,
    context: android.content.Context,
    onRemove: () -> Unit
) {
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = workspaceId,
        key2 = asset.id
    ) {
        value = if (asset.mediaKind != MediaKind.IMAGE) null else withContext(Dispatchers.IO) {
            runCatching {
                val bytes = MediaWorkspaceRepository(context, workspaceId)
                    .openDecrypted(asset.id).use { it.readBytes() }
                try {
                    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null
                    else {
                        var sample = 1
                        while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                        android.graphics.BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.size,
                            android.graphics.BitmapFactory.Options().apply {
                                inSampleSize = sample
                                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                            }
                        )
                    }
                } finally {
                    bytes.fill(0)
                }
            }.getOrNull()
        }
    }
    Box(modifier = Modifier.size(88.dp)) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Anteprima foto allegata",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clickable {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(asset.contentUri), asset.mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    }
                }
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(if (asset.mediaKind == MediaKind.VIDEO) "Video" else "File",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Surface(
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(3.dp)
                .size(26.dp).clickable(onClick = onRemove),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.errorContainer
        ) {
            Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("×", color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/**
 * Copy Compose state on the caller context before switching to IO. Reading a
 * SnapshotStateList from a worker thread can race with UI mutations.
 */
private suspend fun persistChatHistory(store: ChatHistoryStore, messages: List<ChatLine>) {
    val snapshot = messages.toList()
    withContext(Dispatchers.IO) { store.save(snapshot) }
}

/**
 * Periodically snapshots streaming output without writing once per token.
 * Version checks prevent an older background write from overwriting a newer snapshot.
 */
private class StreamHistoryPersister(
    private val store: ChatHistoryStore,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    private val mutex = Mutex()
    private var lastSnapshotAt = 0L
    private var nextVersion = 0L
    private var persistedVersion = 0L

    fun onDelta(messages: List<ChatLine>) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastSnapshotAt < 900L) return
        lastSnapshotAt = now
        schedule(messages.toList())
    }

    suspend fun flush(messages: List<ChatLine>) {
        val snapshot = messages.toList()
        val version = synchronized(this) { ++nextVersion }
        withContext(Dispatchers.IO) {
            mutex.withLock {
                if (version > persistedVersion) {
                    store.save(snapshot)
                    persistedVersion = version
                }
            }
        }
    }

    private fun schedule(snapshot: List<ChatLine>) {
        val version = synchronized(this) { ++nextVersion }
        scope.launch(Dispatchers.IO) {
            mutex.withLock {
                if (version > persistedVersion) {
                    try {
                        store.save(snapshot)
                        persistedVersion = version
                    } catch (_: Exception) {
                        // A later snapshot or the final flush will retry persistence.
                    }
                }
            }
        }
    }
}
