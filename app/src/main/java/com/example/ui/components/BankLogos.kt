package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Matches an Admin-configured bank name (KY/RU/EN) to its authentic cropped emblem drawable.
 */
fun bankLogoResFor(bankName: String): Int? {
    val n = bankName.trim().lowercase()
    return when {
        n.contains("mbank") || n.contains("мбанк") || n.contains("m-bank") -> R.drawable.ic_bank_mbank
        n.contains("bakai") || n.contains("бакай") -> R.drawable.ic_bank_bakai
        n.contains("o!bank") || n.contains("о!банк") || n.contains("o! bank") || n.contains("obank") || n.contains("о!деньги") || n.contains("o!dengi") -> R.drawable.ic_bank_obank
        n.contains("megapay") || n.contains("мегапей") || n.contains("mega pay") -> R.drawable.ic_bank_megapay
        n.contains("demir") || n.contains("демир") -> R.drawable.ic_bank_demirbank
        n.contains("optima") || n.contains("оптима") -> R.drawable.ic_bank_optima24
        n.contains("eldik") || n.contains("элдик") || n.contains("рск") || n.contains("rsk") -> R.drawable.ic_bank_eldik
        n.contains("balance") || n.contains("баланс") -> R.drawable.ic_bank_balance
        n.contains("pay24") || n.contains("пей24") || n.contains("пэй24") -> R.drawable.ic_bank_pay24
        n.contains("abank") || n.contains("абанк") || n.contains("а-банк") || n.contains("айыл") -> R.drawable.ic_bank_abank
        n.contains("elkart") || n.contains("элкарт") -> R.drawable.ic_bank_elkart
        n.contains("kompanion") || n.contains("компаньон") || n.contains("companion") -> R.drawable.ic_bank_kompanion
        n.contains("kkb") || n.contains("ккб") || n.contains("ккв") -> R.drawable.ic_bank_kkb
        n.contains("мой дом") || n.contains("moidom") || n.contains("moi dom") || n.contains("менин үй") -> R.drawable.ic_bank_moidom
        n.contains("kicb") || n.contains("кисб") -> R.drawable.ic_bank_kicb
        else -> null
    }
}

@Composable
fun BankLogoBadge(
    bankName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val logoRes = bankLogoResFor(bankName)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier.size(size)
    ) {
        if (logoRes != null) {
            Image(
                painter = painterResource(id = logoRes),
                contentDescription = bankName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalance,
                    contentDescription = bankName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}
