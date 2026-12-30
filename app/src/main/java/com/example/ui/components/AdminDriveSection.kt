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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DriveConnectionItem
import com.example.data.DriveFileSummary
import com.example.data.DriveFolderTarget
import com.example.data.FirebaseSafety
import com.example.data.GOOGLE_DRIVE_APP_FILE_SCOPE
import com.example.data.GOOGLE_DRIVE_FILE_SCOPE
import com.example.data.GoogleDriveRepository
import com.example.data.LocalAppStrings
import com.example.data.LocalV4Strings
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.firebase.auth.OAuthCredential
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.launch

/**
 * Takrir-style Multi-Admin Google Drive Settings & Upload helper:
 * - Connects/disconnects the admin's Google Drive account via Play Services AuthorizationClient
 * - Lets admins pick separate Google Drive folders in Settings for Videos, PDFs, and Audio
 * - Includes an interactive folder browser (`My Drive / ...`, drill-down, search, `+ Жаңы`, `Тандоо ›`)
 * - Opens selected folders directly in Google Drive (`↗️`)
 * - Lists up to 1000 files from a folder OR synced via `appProperties`
 */
@Composable
fun AdminDriveSection(
    currentAdminEmail: String,
    driveConnections: List<DriveConnectionItem>,
    driveTypedFolders: Map<DriveFolderTarget, Pair<String, String>> = emptyMap(),
    activeAccessToken: String?,
    isSettingsMode: Boolean = false,
    folderTarget: DriveFolderTarget = DriveFolderTarget.VIDEO,
    onAccessTokenObtained: (String) -> Unit,
    onDisconnectDrive: () -> Unit = {},
    onEnsureFolder: suspend (accessToken: String, folderName: String) -> Result<DriveFileSummary>,
    onListFolderFiles: suspend (accessToken: String, folderId: String) -> Result<List<DriveFileSummary>>,
    onListAppFiles: (suspend (accessToken: String, mediaTypeTag: String?) -> Result<List<DriveFileSummary>>)? = null,
    onSaveConnection: (folderId: String, folderName: String) -> Unit,
    onSaveTypedFolder: (target: DriveFolderTarget, folderId: String, folderName: String) -> Unit = { _, id, name ->
        onSaveConnection(id, name)
    },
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
    val isConnected = !activeAccessToken.isNullOrBlank()

    fun folderFor(target: DriveFolderTarget): Pair<String, String>? {
        val typed = driveTypedFolders[target]
        if (typed != null && typed.first.isNotBlank()) return typed
        val fallbackId = myConnection?.folderId?.takeIf { it.isNotBlank() } ?: return null
        return fallbackId to myConnection.folderName.ifBlank { target.defaultFolderName }
    }

    var activePickerTarget by remember { mutableStateOf<DriveFolderTarget?>(null) }
    var editingManualTarget by remember { mutableStateOf<DriveFolderTarget?>(null) }
    var manualInput by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var connectErrorText by remember { mutableStateOf<String?>(null) }
    var lastRequestedScope by remember { mutableStateOf<String?>(null) }
    var fullScopeBlocked by remember { mutableStateOf(false) }
    var folderFiles by remember { mutableStateOf<List<DriveFileSummary>>(emptyList()) }
    var filesDialogTitle by remember { mutableStateOf("") }
    var showFilesDialog by remember { mutableStateOf(false) }

    fun autoEnsureMissingFolder(token: String, target: DriveFolderTarget) {
        scope.launch {
            val res = onEnsureFolder(token, target.defaultFolderName)
            res.onSuccess { folder ->
                onSaveTypedFolder(target, folder.id, folder.name)
                Toast.makeText(context, "${folder.name} ✓", Toast.LENGTH_SHORT).show()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: v4.driveConnectFailedToast
                connectErrorText = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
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
                    connectErrorText = null
                    fullScopeBlocked = false
                    onAccessTokenObtained(token)
                    if (myConnection == null) {
                        autoEnsureMissingFolder(token, folderTarget)
                        return@rememberLauncherForActivityResult
                    } else {
                        Toast.makeText(context, v4.driveConnectedToast(currentAdminEmail), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    connectErrorText = "Google Дисктен токен алынган жок. Кайра аракет кылып көрүңүз."
                    Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
                }
            }.onFailure { err ->
                val detail = err.localizedMessage?.take(180).orEmpty().ifBlank { err.javaClass.simpleName }
                connectErrorText = "${v4.driveConnectFailedToast} ($detail)"
                Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
            }
        } else if (result.resultCode == Activity.RESULT_CANCELED) {
            if (lastRequestedScope == GOOGLE_DRIVE_FILE_SCOPE) {
                fullScopeBlocked = true
                connectErrorText = "Google толук Диск уруксатын берген жок (терезе жабылган же 7 күндүк мөөнөт аяктаган болушу мүмкүн). Төмөндөгү «drive.file» баскычы менен чектөөсүз туташа аласыз."
            } else {
                connectErrorText = "Google уруксат терезеси жабылды. Кайра басып, аккаунтту тандап «Уруксат берүү / Продолжить» баскычын басыңыз."
            }
        } else {
            connectErrorText = "Уруксат берилген жок (code=${result.resultCode}). Төмөндөгү «drive.file» баскычы менен туташып көрүңүз."
            fullScopeBlocked = true
        }
        isBusy = false
    }

    fun launchDriveConnectWithScope(scopeUri: String) {
        if (activity == null) {
            connectErrorText = v4.driveConnectFailedToast
            Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            return
        }
        connectErrorText = null
        lastRequestedScope = scopeUri
        isBusy = true
        val req = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(scopeUri)))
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
                            val detail = err.localizedMessage?.take(140).orEmpty().ifBlank { err.javaClass.simpleName }
                            connectErrorText = "${v4.driveConnectFailedToast} ($detail)"
                            Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        isBusy = false
                        connectErrorText = "${v4.driveConnectFailedToast} (pendingIntent=null)"
                        Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
                    }
                } else {
                    val token = res.accessToken
                    if (!token.isNullOrBlank()) {
                        connectErrorText = null
                        fullScopeBlocked = false
                        onAccessTokenObtained(token)
                        if (myConnection == null) {
                            autoEnsureMissingFolder(token, folderTarget)
                        } else {
                            isBusy = false
                            Toast.makeText(context, v4.driveConnectedToast(currentAdminEmail), Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        isBusy = false
                        connectErrorText = "${v4.driveConnectFailedToast} (accessToken=null)"
                        Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener { err ->
                isBusy = false
                if (scopeUri == GOOGLE_DRIVE_FILE_SCOPE) {
                    fullScopeBlocked = true
                }
                val msg = err.localizedMessage?.take(180).orEmpty().ifBlank { err.javaClass.simpleName }
                connectErrorText = "${v4.driveConnectFailedToast} ($msg)"
                Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
            }
    }

    fun launchBrowserOAuthConnect(scopeUri: String = GOOGLE_DRIVE_APP_FILE_SCOPE) {
        if (activity == null) {
            connectErrorText = v4.driveConnectFailedToast
            Toast.makeText(context, v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            return
        }
        val fbUser = FirebaseSafety.authOrNull(context)?.currentUser
        if (fbUser == null) {
            connectErrorText = "Google аккаунтка кириңиз ($currentAdminEmail), анан кайра басыңыз."
            return
        }
        connectErrorText = null
        lastRequestedScope = scopeUri
        isBusy = true
        val provider = OAuthProvider.newBuilder("google.com")
            .setScopes(listOf(scopeUri))
            .addCustomParameter("prompt", "consent")
            .apply {
                if (currentAdminEmail.isNotBlank()) {
                    addCustomParameter("login_hint", currentAdminEmail)
                }
            }
            .build()
        fbUser.startActivityForReauthenticateWithProvider(activity, provider)
            .addOnSuccessListener { authRes ->
                val token = (authRes.credential as? OAuthCredential)?.accessToken
                if (!token.isNullOrBlank()) {
                    connectErrorText = null
                    fullScopeBlocked = false
                    onAccessTokenObtained(token)
                    if (myConnection == null) {
                        autoEnsureMissingFolder(token, folderTarget)
                    } else {
                        isBusy = false
                        Toast.makeText(context, v4.driveConnectedToast(currentAdminEmail), Toast.LENGTH_SHORT).show()
                    }
                } else {
                    isBusy = false
                    connectErrorText = "Браузерден Google Drive токени келген жок. Кайра аракет кылып көрүңүз."
                }
            }
            .addOnFailureListener { err ->
                isBusy = false
                val msg = err.localizedMessage?.take(180).orEmpty().ifBlank { err.javaClass.simpleName }
                connectErrorText = when {
                    msg.contains("mismatch", ignoreCase = true) || msg.contains("different", ignoreCase = true) ->
                        "Тандалган аккаунт тиркемеге кирген аккаунт ($currentAdminEmail) менен бирдей болушу керек."
                    msg.contains("cancel", ignoreCase = true) ->
                        "Терезе жабылды. Кайра басып «Уруксат берүү / Продолжить» баскычын басыңыз."
                    else -> "${v4.driveConnectFailedToast} ($msg)"
                }
                Toast.makeText(context, connectErrorText, Toast.LENGTH_LONG).show()
            }
    }

    fun launchDriveConnect() {
        launchBrowserOAuthConnect(GOOGLE_DRIVE_APP_FILE_SCOPE)
    }

    fun openDriveFolderUrl(folderId: String) {
        val url = "https://drive.google.com/drive/folders/$folderId"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            Toast.makeText(context, url, Toast.LENGTH_SHORT).show()
        }
    }

    fun loadFilesFromFolder(folderId: String, titleLabel: String) {
        val tok = activeAccessToken ?: return
        isBusy = true
        scope.launch {
            val res = onListFolderFiles(tok, folderId)
            isBusy = false
            res.onSuccess { list ->
                folderFiles = list
                filesDialogTitle = titleLabel
                showFilesDialog = true
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun loadAllSyncedAppFiles(mediaTypeTag: String?, titleLabel: String) {
        val tok = activeAccessToken ?: return
        val loader = onListAppFiles ?: return
        isBusy = true
        scope.launch {
            val res = loader(tok, mediaTypeTag)
            isBusy = false
            res.onSuccess { list ->
                folderFiles = list
                filesDialogTitle = titleLabel
                showFilesDialog = true
            }.onFailure { err ->
                Toast.makeText(context, err.localizedMessage ?: v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isConnected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            1.dp,
            if (isConnected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Google Account status
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudQueue,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSettingsMode) "Google Диск (Настройка)" else targetFolderLabel(folderTarget),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isConnected && currentAdminEmail.isNotBlank() -> "$currentAdminEmail • Туташкан ✓"
                            isConnected -> "Туташкан ✓"
                            currentAdminEmail.isNotBlank() -> "$currentAdminEmail • ${v4.driveNotConnected}"
                            else -> v4.driveNotConnected
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isConnected) {
                    IconButton(
                        enabled = !isBusy,
                        onClick = ::launchDriveConnect,
                        modifier = Modifier.testTag("admin_drive_refresh_token_btn")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Токенди жаңылоо", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (isSettingsMode) {
                        IconButton(
                            enabled = !isBusy,
                            onClick = {
                                onDisconnectDrive()
                                Toast.makeText(context, "Google Диск ажыратылды", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("admin_drive_disconnect_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Чыгуу", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (!isConnected) {
                Button(
                    onClick = { launchBrowserOAuthConnect(GOOGLE_DRIVE_APP_FILE_SCOPE) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_drive_connect_btn")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Браузер аркылуу туташуу", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!connectErrorText.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = connectErrorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = { launchBrowserOAuthConnect(GOOGLE_DRIVE_FILE_SCOPE) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_drive_connect_full_browser_btn")
                ) {
                    Text("Толук Диск (браузер)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { launchDriveConnectWithScope(GOOGLE_DRIVE_APP_FILE_SCOPE) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_drive_connect_app_scope_btn")
                ) {
                    Text("Play Services (drive.file)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                val targetsToShow = if (isSettingsMode) {
                    DriveFolderTarget.entries
                } else {
                    listOf(folderTarget)
                }

                targetsToShow.forEachIndexed { idx, target ->
                    if (isSettingsMode && idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                    val savedPair = folderFor(target)
                    val isCustomSet = driveTypedFolders[target]?.first?.isNotBlank() == true
                    val displayFolderName = savedPair?.second ?: target.defaultFolderName
                    val displaySubtitle = when {
                        savedPair != null && isCustomSet -> "ID: ${savedPair.first.take(18)}…"
                        savedPair != null -> "Жалпы папка (${savedPair.first.take(14)}…)"
                        else -> "Тандала элек — автоматтык түзүлөт"
                    }

                    DriveTargetFolderRow(
                        target = target,
                        folderName = displayFolderName,
                        subtitle = displaySubtitle,
                        hasFolder = savedPair != null,
                        isBusy = isBusy,
                        isManualEditing = editingManualTarget == target,
                        onPickFolder = { activePickerTarget = target },
                        onOpenInDrive = savedPair?.first?.let { id -> { openDriveFolderUrl(id) } },
                        onToggleManual = {
                            if (editingManualTarget == target) {
                                editingManualTarget = null
                            } else {
                                manualInput = savedPair?.second.orEmpty()
                                editingManualTarget = target
                            }
                        }
                    )

                    if (editingManualTarget == target) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = manualInput,
                                onValueChange = { manualInput = it.take(120) },
                                label = { Text(v4.driveFolderLabel) },
                                leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    enabled = !isBusy && manualInput.isNotBlank(),
                                    onClick = {
                                        val pastedId = GoogleDriveRepository.extractDriveId(manualInput)
                                        val tok = activeAccessToken ?: return@OutlinedButton
                                        if (pastedId.isNotBlank()) {
                                            onSaveTypedFolder(target, pastedId, manualInput.trim().take(60))
                                            editingManualTarget = null
                                            Toast.makeText(context, "✓", Toast.LENGTH_SHORT).show()
                                        } else {
                                            isBusy = true
                                            scope.launch {
                                                val res = onEnsureFolder(tok, manualInput.trim())
                                                isBusy = false
                                                res.onSuccess { folder ->
                                                    onSaveTypedFolder(target, folder.id, folder.name)
                                                    editingManualTarget = null
                                                    Toast.makeText(context, "${folder.name} ✓", Toast.LENGTH_SHORT).show()
                                                }.onFailure { err ->
                                                    Toast.makeText(context, err.localizedMessage ?: v4.driveConnectFailedToast, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(v4.driveFolderSaveBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(
                                    onClick = { editingManualTarget = null },
                                    modifier = Modifier.height(48.dp)
                                ) { Text(s.close) }
                            }
                        }
                    }
                }

                // File browser / sync buttons inside upload forms
                if (onPickDriveFile != null && !isSettingsMode) {
                    val currentFolder = folderFor(folderTarget)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (currentFolder != null) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = { loadFilesFromFolder(currentFolder.first, currentFolder.second) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(v4.drivePickFromFolderBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (onListAppFiles != null) {
                            OutlinedButton(
                                enabled = !isBusy,
                                onClick = { loadAllSyncedAppFiles(folderTarget.mediaTypeTag, "Google Диск • ${targetFolderLabel(folderTarget)}") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Баары", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    val targetForPicker = activePickerTarget
    if (targetForPicker != null && !activeAccessToken.isNullOrBlank()) {
        val currentId = folderFor(targetForPicker)?.first.orEmpty()
        DriveFolderPickerDialog(
            title = targetFolderLabel(targetForPicker),
            accessToken = activeAccessToken,
            activeFolderId = currentId,
            onListSubfolders = onListSubfolders,
            onCreateSubfolder = onCreateSubfolder,
            onSelectFolder = { id, name ->
                onSaveTypedFolder(targetForPicker, id, name)
                activePickerTarget = null
                Toast.makeText(context, "$name ✓", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { activePickerTarget = null }
        )
    }

    if (showFilesDialog) {
        AlertDialog(
            onDismissRequest = { showFilesDialog = false },
            title = {
                Text(
                    text = if (filesDialogTitle.isNotBlank()) "$filesDialogTitle (${folderFiles.size})"
                    else v4.drivePickFromFolderBtn,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                if (folderFiles.isEmpty()) {
                    Text("Бул жерде файлдар жок.")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(folderFiles, key = { it.id }) { file ->
                            val sizeLabel = when {
                                file.sizeBytes >= 1_073_741_824L -> " • %.2f GB".format(file.sizeBytes / 1_073_741_824.0)
                                file.sizeBytes > 0L -> " • %.1f MB".format(file.sizeBytes / 1_048_576.0)
                                else -> ""
                            }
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
                                        Text("${file.mimeType.substringAfterLast('/')}$sizeLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

private fun targetFolderLabel(target: DriveFolderTarget): String = when (target) {
    DriveFolderTarget.VIDEO -> "Видео папкасы"
    DriveFolderTarget.PDF -> "PDF папкасы"
    DriveFolderTarget.AUDIO -> "Аудио папкасы"
}

private fun targetFolderIcon(target: DriveFolderTarget): ImageVector = when (target) {
    DriveFolderTarget.VIDEO -> Icons.Outlined.VideoLibrary
    DriveFolderTarget.PDF -> Icons.Outlined.PictureAsPdf
    DriveFolderTarget.AUDIO -> Icons.Outlined.AudioFile
}

@Composable
private fun DriveTargetFolderRow(
    target: DriveFolderTarget,
    folderName: String,
    subtitle: String,
    hasFolder: Boolean,
    isBusy: Boolean,
    isManualEditing: Boolean,
    onPickFolder: () -> Unit,
    onOpenInDrive: (() -> Unit)?,
    onToggleManual: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = targetFolderIcon(target),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${targetFolderLabel(target)}: $folderName",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasFolder && onOpenInDrive != null) {
                IconButton(
                    onClick = onOpenInDrive,
                    modifier = Modifier.testTag("admin_drive_open_${target.key}_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Папканы ачуу",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                enabled = !isBusy,
                onClick = onPickFolder,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_drive_pick_${target.key}_btn")
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Папка тандоо", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                enabled = !isBusy,
                onClick = onToggleManual,
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isManualEditing) "Жабуу" else "ID/Линк", maxLines = 1)
            }
        }
    }
}

@Composable
private fun DriveFolderPickerDialog(
    title: String,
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(60) },
                    placeholder = { Text("Папка издөө...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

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
