package com.example.ui.components

import android.app.Activity
import android.content.IntentSender
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
 * - Creates or links a shared folder for large 1-hour videos, PDFs, and audio
 * - Previews files inside the folder so admins can pick an existing Drive file directly
 * - Also works even without OAuth by pasting any public Google Drive share link!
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
    var isEditingFolder by remember(myConnection?.folderId) { mutableStateOf(myConnection == null) }
    var isBusy by remember { mutableStateOf(false) }
    var folderFiles by remember { mutableStateOf<List<DriveFileSummary>>(emptyList()) }
    var showFilesDialog by remember { mutableStateOf(false) }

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
                    TextButton(onClick = { isEditingFolder = true }) {
                        Text("Папка", style = MaterialTheme.typography.labelMedium)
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

    if (showFilesDialog) {
        AlertDialog(
            onDismissRequest = { showFilesDialog = false },
            title = { Text(v4.drivePickFromFolderBtn) },
            text = {
                if (folderFiles.isEmpty()) {
                    Text("Бул папкада файлдар жок.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        folderFiles.take(15).forEach { file ->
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
