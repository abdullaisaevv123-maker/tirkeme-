package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ArticleItem
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalV2Strings
import com.example.data.PaymentBankItem
import com.example.data.RecipeItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.ui.screens.rememberBase64Bitmap

// ---------------- Admin Articles Publisher (with linked content picker) ----------------

@Composable
fun AdminArticlesSection(
    articles: List<ArticleItem>,
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allCourses: List<SharedCourseItem>,
    allRecipes: List<RecipeItem>,
    allAudios: List<com.example.data.SharedAudioItem> = emptyList(),
    allExercises: List<com.example.data.ExerciseTimerItem> = emptyList(),
    isPublishing: Boolean,
    onPublishArticle: (
        title: String,
        subtitle: String,
        body: String,
        language: String,
        isPinned: Boolean,
        imageUri: Uri?,
        linkedType: String,
        linkedItemId: String,
        linkedItemTitle: String
    ) -> Unit,
    onDeleteArticle: (ArticleItem) -> Unit
) {
    val s = LocalAppStrings.current
    val ns = LocalNewsStrings.current
    val v2 = LocalV2Strings.current

    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf("ALL") }
    var pinned by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var linkedType by remember { mutableStateOf("") }
    var linkedId by remember { mutableStateOf("") }
    var linkedTitle by remember { mutableStateOf("") }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v2.adminCatArticle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(140) },
                        label = { Text(ns.adminTitleLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it.take(300) },
                        label = { Text(ns.adminSummaryLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it.take(6000) },
                        label = { Text(ns.adminBodyLabel) },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("ALL", "KY", "RU", "UZ")) { code ->
                            FilterChip(
                                selected = lang == code,
                                onClick = { lang = code },
                                label = { Text(if (code == "ALL") ns.adminLangAll else code) }
                            )
                        }
                    }

                    // Link to existing Book / Video / Course / Recipe
                    Text(v2.adminLinkContentLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val types = listOf(
                            "" to v2.adminLinkNone,
                            "PDF" to "PDF",
                            "VIDEO" to "Видео",
                            "AUDIO" to "Аудио",
                            "COURSE" to "Курс",
                            "RECIPE" to "Рецепт",
                            "EXERCISE" to "Көнүгүү"
                        )
                        items(types) { (code, lbl) ->
                            FilterChip(
                                selected = linkedType == code,
                                onClick = {
                                    linkedType = code
                                    linkedId = ""
                                    linkedTitle = ""
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    val linkCandidates: List<Pair<String, String>> = when (linkedType) {
                        "PDF" -> allPdfs.map { it.id to it.title }
                        "VIDEO" -> allVideos.map { it.id to it.title }
                        "AUDIO" -> allAudios.map { it.id to it.title }
                        "COURSE" -> allCourses.map { it.id to it.title }
                        "RECIPE" -> allRecipes.map { it.id to it.title }
                        "EXERCISE" -> allExercises.map { it.id to it.title }
                        else -> emptyList()
                    }
                    if (linkCandidates.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(linkCandidates, key = { it.first }) { (cid, ctitle) ->
                                FilterChip(
                                    selected = linkedId == cid,
                                    onClick = {
                                        linkedId = cid
                                        linkedTitle = ctitle
                                    },
                                    label = { Text(ctitle.take(22), maxLines = 1) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ns.adminPinLabel, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }

                    OutlinedButton(
                        onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageUri != null) ns.adminCoverSelected else ns.adminCoverBtn)
                    }

                    Button(
                        onClick = {
                            onPublishArticle(title, subtitle, body, lang, pinned, imageUri, linkedType, linkedId, linkedTitle)
                            title = ""; subtitle = ""; body = ""; imageUri = null; linkedType = ""; linkedId = ""; linkedTitle = ""
                        },
                        enabled = !isPublishing && title.isNotBlank() && body.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_article_btn")
                    ) {
                        if (isPublishing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(ns.adminPublishBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        items(articles, key = { it.id }) { a ->
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (a.linkedItemTitle.isNotBlank()) {
                            Text("→ ${a.linkedItemTitle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { onDeleteArticle(a) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

// ---------------- Admin Recipes Publisher ----------------

@Composable
fun AdminRecipesSection(
    recipes: List<RecipeItem>,
    defaultLanguage: AppLanguage,
    isPublishing: Boolean,
    onPublishRecipe: (
        title: String,
        summary: String,
        ingredients: String,
        instructions: String,
        prepMinutes: Int,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean,
        imageUri: Uri?
    ) -> Unit,
    onDeleteRecipe: (RecipeItem) -> Unit
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val ns = LocalNewsStrings.current
    val v2 = LocalV2Strings.current

    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var prepText by remember { mutableStateOf("15") }
    var priceText by remember { mutableStateOf("0") }
    var lang by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var adult by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v2.adminCatRecipe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text(ns.adminTitleLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it.take(600) }, label = { Text(ns.adminSummaryLabel) }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ingredients, onValueChange = { ingredients = it.take(3000) }, label = { Text(v2.recipesIngredientsLabel) }, minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it.take(5000) }, label = { Text(v2.recipesInstructionsLabel) }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = prepText,
                            onValueChange = { prepText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Мүнөт") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter(Char::isDigit).take(6) },
                            label = { Text("Баасы (сом)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { l ->
                            FilterChip(selected = lang == l, onClick = { lang = l }, label = { Text(l.nativeLabel) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(ex.studioAdultSwitch, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = adult, onCheckedChange = { adult = it })
                    }
                    OutlinedButton(
                        onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageUri != null) ns.adminCoverSelected else ns.adminCoverBtn)
                    }
                    Button(
                        onClick = {
                            onPublishRecipe(
                                title, summary, ingredients, instructions,
                                prepText.toIntOrNull()?.coerceIn(1, 600) ?: 15,
                                priceText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                lang, adult, imageUri
                            )
                            title = ""; summary = ""; ingredients = ""; instructions = ""; priceText = "0"; imageUri = null
                        },
                        enabled = !isPublishing && title.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_recipe_btn")
                    ) {
                        if (isPublishing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(ns.adminPublishBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        items(recipes, key = { it.id }) { r ->
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${r.language.shortCode} • ${r.prepMinutes} мүн • ${r.priceKgs} сом", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteRecipe(r) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

// ---------------- Admin Dynamic Banks & QR Manager ----------------

@Composable
fun AdminBanksManagerCard(
    banks: List<PaymentBankItem>,
    onSaveBank: (name: String, accountNumber: String, recipientName: String, qrUri: Uri?) -> Unit,
    onDeleteBank: (PaymentBankItem) -> Unit
) {
    val s = LocalAppStrings.current
    val v2 = LocalV2Strings.current
    var name by remember { mutableStateOf("") }
    var account by remember { mutableStateOf("") }
    var recipient by remember { mutableStateOf("") }
    var qrUri by remember { mutableStateOf<Uri?>(null) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) qrUri = uri
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(v2.walletAdminAddBankTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("Тез тандоо (логотип автоматтык түрдө коюлат):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val presets = listOf(
                    "MBANK", "BAKAI", "O!Банк", "MegaPay", "DemirBank",
                    "Optima24", "Элдик Банк", "Баланс", "Pay24", "ABank",
                    "Элкарт", "Компаньон", "ККВ Банк", "Мой дом", "KICB"
                )
                items(presets) { preset ->
                    FilterChip(
                        selected = name.equals(preset, ignoreCase = true),
                        onClick = { name = preset },
                        leadingIcon = { BankLogoBadge(bankName = preset, size = 24.dp) },
                        label = { Text(preset, maxLines = 1) }
                    )
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it.take(80) }, label = { Text(v2.walletAdminBankNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = account, onValueChange = { account = it.take(60) }, label = { Text(v2.walletAdminBankAccountLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = recipient, onValueChange = { recipient = it.take(80) }, label = { Text(v2.walletAdminBankRecipientLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = { qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (qrUri != null) v2.walletAdminQrPicked else v2.walletAdminPickQrBtn)
            }
            Button(
                onClick = {
                    onSaveBank(name.trim(), account.trim(), recipient.trim(), qrUri)
                    name = ""; account = ""; recipient = ""; qrUri = null
                },
                enabled = name.isNotBlank() && (account.isNotBlank() || qrUri != null),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_bank_btn")
            ) {
                Text(v2.walletAdminSaveBankBtn, fontWeight = FontWeight.Bold)
            }

            if (banks.isEmpty()) {
                Text(v2.walletAdminBanksEmpty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                HorizontalDivider()
                banks.forEach { bank ->
                    val qrBmp by rememberBase64Bitmap(bank.qrThumbBase64)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BankLogoBadge(bankName = bank.name, size = 44.dp)
                        val decoded = qrBmp
                        if (decoded != null && !decoded.isRecycled) {
                            Image(
                                bitmap = decoded.asImageBitmap(),
                                contentDescription = "${bank.name} QR",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bank.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (bank.accountNumber.isNotBlank()) {
                                Text(bank.accountNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDeleteBank(bank) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
