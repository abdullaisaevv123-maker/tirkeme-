package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DriveConnectionItem
import com.example.data.DriveFileSummary
import com.example.data.GOOGLE_DRIVE_FILE_SCOPE
import com.example.data.GoogleDriveRepository
import com.example.data.LocalAppStrings
import com.example.data.LocalV4Strings
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.launch

/**
 * Multi-Admin Google Drive connection card:
 * - Connects the current admin's own Google Drive via Play Services AuthorizationClient (`drive.file` scope)
 * - Includes an interactive folder picker browser (`My Drive / ...`, drill-down, search, `+ Жаңы папка`, `Тандоо ›`)
 * - Opens the selected folder directly in Google Drive (`↗️ Папканы ачуу`)
 * - Previews files inside the folder so admins can pick an existing Drive file directly
 */
@Composable
fun AdminDriveSection(
    currentAdminEmail: String,
    driveConnections: List<DriveConnectionItem>,
    activeAccessToken: String?,
    onAccessTokenObtained: (String) -> Unit,
    onEnsureFolder: suspend (accessToken: String, folderName: String) -> Result<DriveFileSummary>,
    onListFolderFiles: suspend (accessToken: String, folderId: String) -> Result<List<DriveFileSummary>>,
    onSaveConnection: (folderId: String, folderName: String) -> Unit,
    onListSubfolders: suspend (accessToken: String, parentFolderId: String?) -> Result<List<DriveFileSummary>> = { _, _ -> Result.success(emptyList()) },
    onCreateSubfolder: suspend (accessToken: String, folderName: String, parentFolderId: String?) -> Result<DriveFileSummary> = { _, _, _ -> Result.failure(IllegalStateException("Folder creation unavailable")) },
    onPickDriveFile: ((DriveFileSummary) -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val s = LocalAppStrings.current
    val v4 = LocalV4Strings.current
    val scope = rememberCoroutineScope()

    val myConnection = remember(driveConnections, currentAdminEmail) {
        driveConnections.find { it.email.equals(currentAdminEmail, ignoreCase = true) }
    }

    var folderInput by remember(myConnection?.folderName, myConnection?.folderId) {
        mutableStateOf(myConnection?.folderName?.ifBlank { "ChempionMen" } ?: "ChempionMen")
    }
    var isEditingFolder by remember(myConnection?.folderId) { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    var folderFiles by remember { mutableStateOf<List<DriveFileSummary>>(emptyList()) }
    var showFilesDialog by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }

    fun autoEnsureAndSaveFolder(token: String) {
        val targetName = folderInput.trim().ifBlank { "ChempionMen" }
        scope.launch {
            val res = onEnsureFolder(token, targetName)
            res.onSuccess { folder ->
                onSaveConnection(folder.id, folder.name)
                isEditingFolder = false
                Toast.makeText(context, "${folder.name} ✓", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            }
            isBusy = false
        }
    }

    val authLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && activity != null) {
            runCatching {
                val authRes = Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(result.data)
                val token = authRes.accessToken
                if (!token.isNullOrBlank()) {
                    onAccessTokenObtained(token)
                    if (myConnection == null) {
                        autoEnsureAndSaveFolder(token)
                        return@rememberLauncherForActivityResult
                    } else {
                        Toast.makeText(context, v4.driveConnectedToast(currentAdminEmail), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                val detail = err.localizedMessage?.take(120).orEmpty()
                Toast.makeText(context, if (detail.isNotBlank()) "${v4.driveConnectFailedToast} ($detail)" else v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            }
        }
        isBusy = false
    }

    fun launchDriveConnect() {
        if (activity == null) {
            Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            return
        }
        isBusy = true
        val req = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(GOOGLE_DRIVE_FILE_SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(req)
            .addOnSuccessListener { res ->
                if (res.hasResolution()) {
                    val pi = res.pendingIntent
                    if (pi != null) {
                        runCatching {
                            authLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                        }.onFailure { err ->
                            isBusy = false
                            Toast.makeText(context, "${v4.driveConnectFailedToast} (${err.localizedMessage?.take(80).orEmpty()})", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        isBusy = false
                        Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
                    }
                } else {
                    val token = res.accessToken
                    if (!token.isNullOrBlank()) {
                        onAccessTokenObtained(token)
                        if (myConnection == null) {
                            autoEnsureAndSaveFolder(token)
                        } else {
                            isBusy = false
                            Toast.makeText(context, v4.driveConnectedToast(currentAdminEmail), Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        isBusy = false
                        Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener { err ->
                isBusy = false
                val msg = err.localizedMessage?.take(120).orEmpty()
                Toast.makeText(context, if (msg.isNotBlank()) "${v4.driveConnectFailedToast} ($msg)" else v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!activeAccessToken.isNullOrBlank() && myConnection != null) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            1.dp,
            if (!activeAccessToken.isNullOrBlank() && myConnection != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (!activeAccessToken.isNullOrBlank()) Icons.Outlined.CloudDone else Icons.Outlined.CloudQueue,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (myConnection != null) {
                            "Google Диск: ${myConnection.folderName.ifBlank { "ChempionMen" }}"
                        } else {
                            v4.driveCardTitle
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (!activeAccessToken.isNullOrBlank() && myConnection != null) {
                            "${myConnection.email} ✓"
                        } else if (myConnection != null) {
                            myConnection.email
                        } else {
                            v4.driveNotConnected
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (myConnection != null && !isEditingFolder) {
                    IconButton(
                        onClick = {
                            val folderUrl = "https://drive.google.com/drive/folders/${myConnection.folderId}"
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(folderUrl)))
                            }.onFailure {
                                Toast.makeText(context, folderUrl, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.testTag("admin_drive_open_folder_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = "Папканы ачуу",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (activeAccessToken.isNullOrBlank() || myConnection == null) {
                Button(
                    onClick = ::launchDriveConnect,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_drive_connect_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(v4.driveConnectBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = { showFolderPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_drive_browse_folders_btn")
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Папка тандоо", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    TextButton(
                        enabled = !isBusy,
                        onClick = { isEditingFolder = !isEditingFolder },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isEditingFolder) s.close else "ID/Линк")
                    }
                }
            }

            if (isEditingFolder) {
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it.take(120) },
                    label = { Text(v4.driveFolderLabel) },
                    leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        enabled = !isBusy && folderInput.isNotBlank(),
                        onClick = {
                            val pastedId = GoogleDriveRepository.extractDriveId(folderInput)
                            val token = activeAccessToken
                            if (!token.isNullOrBlank() && pastedId.isBlank()) {
                                isBusy = true
                                autoEnsureAndSaveFolder(token)
                            } else if (pastedId.isNotBlank()) {
                                onSaveConnection(pastedId, folderInput.trim().take(60))
                                isEditingFolder = false
                                Toast.makeText(context, "✓", Toast.LENGTH_SHORT).show()
                            } else {
                                launchDriveConnect()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(v4.driveFolderSaveBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (myConnection != null) {
                        TextButton(
                            onClick = { isEditingFolder = false },
                            modifier = Modifier.height(48.dp)
                        ) { Text(s.close) }
                    }
                }
            }

            if (onPickDriveFile != null && !activeAccessToken.isNullOrBlank() && myConnection != null && !isEditingFolder) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = {
                        isBusy = true
                        scope.launch {
                            val res = onListFolderFiles(activeAccessToken, myConnection.folderId)
                            isBusy = false
                            res.onSuccess { list ->
                                folderFiles = list
                                showFilesDialog = true
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(v4.drivePickFromFolderBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    if (showFolderPicker && !activeAccessToken.isNullOrBlank()) {
        DriveFolderPickerDialog(
            accessToken = activeAccessToken,
            activeFolderId = myConnection?.folderId.orEmpty(),
            onListSubfolders = onListSubfolders,
            onCreateSubfolder = onCreateSubfolder,
            onSelectFolder = { id, name ->
                onSaveConnection(id, name)
                folderInput = name
                isEditingFolder = false
                showFolderPicker = false
                Toast.makeText(context, "$name ✓", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showFolderPicker = false }
        )
    }

    if (showFilesDialog) {
        AlertDialog(
            onDismissRequest = { showFilesDialog = false },
            title = { Text(v4.drivePickFromFolderBtn) },
            text = {
                if (folderFiles.isEmpty()) {
                    Text("Бул папкада файлдар жок.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(folderFiles, key = { it.id }) { file ->
                            val sizeMb = if (file.sizeBytes > 0L) " • %.1f MB".format(file.sizeBytes / 1_048_576f) else ""
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPickDriveFile?.invoke(file)
                                        showFilesDialog = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${file.mimeType.substringAfterLast('/')}$sizeMb", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilesDialog = false }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun DriveFolderPickerDialog(
    accessToken: String,
    activeFolderId: String,
    onListSubfolders: suspend (accessToken: String, parentFolderId: String?) -> Result<List<DriveFileSummary>>,
    onCreateSubfolder: suspend (accessToken: String, folderName: String, parentFolderId: String?) -> Result<DriveFileSummary>,
    onSelectFolder: (id: String, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var pathStack by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var folders by remember { mutableStateOf<List<DriveFileSummary>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateInput by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var isCreating by remember { mutableStateOf(false) }

    val currentParentId = pathStack.lastOrNull()?.first
    val currentParentName = pathStack.lastOrNull()?.second ?: "My Drive"

    fun reloadFolders(parentId: String?) {
        isLoading = true
        errorText = null
        scope.launch {
            val res = onListSubfolders(accessToken, parentId)
            isLoading = false
            res.onSuccess { list ->
                folders = list
            }.onFailure { err ->
                folders = emptyList()
                errorText = err.localizedMessage ?: "Папкаларды жүктөөдө ката кетти."
            }
        }
    }

    LaunchedEffect(currentParentId) {
        searchQuery = ""
        reloadFolders(currentParentId)
    }

    val filteredFolders = remember(folders, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) folders
        else folders.filter { it.name.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Google Диск папкасы",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Breadcrumb bar: My Drive / Subfolder / ...
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (pathStack.isEmpty()) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable { pathStack = emptyList() }
                    ) {
                        Text(
                            text = "My Drive",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    pathStack.forEachIndexed { idx, (_, name) ->
                        Text("/", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (idx == pathStack.lastIndex) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable {
                                pathStack = pathStack.take(idx + 1)
                            }
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (idx == pathStack.lastIndex) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Controls: ← Артка, Refresh, + Жаңы папка
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        enabled = pathStack.isNotEmpty() && !isLoading,
                        onClick = { pathStack = pathStack.dropLast(1) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Артка", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Артка", maxLines = 1)
                    }
                    OutlinedButton(
                        enabled = !isLoading,
                        onClick = { showCreateInput = !showCreateInput },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+ Жаңы", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        enabled = !isLoading,
                        onClick = { reloadFolders(currentParentId) }
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Жаңылоо")
                    }
                }

                if (showCreateInput) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it.take(80) },
                            placeholder = { Text("Жаңы папканын аты") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = !isCreating && newFolderName.isNotBlank(),
                            onClick = {
                                val nameToCreate = newFolderName.trim()
                                isCreating = true
                                scope.launch {
                                    val res = onCreateSubfolder(accessToken, nameToCreate, currentParentId)
                                    isCreating = false
                                    res.onSuccess { created ->
                                        newFolderName = ""
                                        showCreateInput = false
                                        folders = (listOf(created) + folders).distinctBy { it.id }
                                    }.onFailure { err ->
                                        errorText = err.localizedMessage ?: "Папка түзүлгөн жок."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            if (isCreating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Түзүү")
                            }
                        }
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(60) },
                    placeholder = { Text("Папка издөө...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Folder list
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    errorText != null -> {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    filteredFolders.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Бул жерде папка жок.\n'+ Жаңы' баскычы менен түзө аласыз.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredFolders, key = { it.id }) { folder ->
                                val isActive = activeFolderId.isNotBlank() && activeFolderId == folder.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { pathStack = pathStack + (folder.id to folder.name) }
                                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isActive) Icons.Outlined.CheckCircle else Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { onSelectFolder(folder.id, folder.name) },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Тандоо ›", fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currentParentId != null) {
                Button(onClick = { onSelectFolder(currentParentId, currentParentName) }) {
                    Text("Ушуну тандоо", maxLines = 1)
                }
            } else {
                TextButton(onClick = onDismiss) { Text(s.close) }
            }
        },
        dismissButton = {
            if (currentParentId != null) {
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

