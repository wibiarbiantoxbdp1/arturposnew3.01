package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.Product
import com.example.ui.theme.Brand700
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Navy900
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate800
import com.example.util.MediaAndQrHelper
import com.example.util.productDrawableRes

@Composable
fun ProductImageBox(
    product: Product,
    showMenuImagesGlobal: Boolean = true,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val shouldShowPhoto = showMenuImagesGlobal && product.showImage
    val localBitmap = remember(product.imagePath, shouldShowPhoto) {
        if (shouldShowPhoto && product.imagePath.isNotBlank()) {
            MediaAndQrHelper.decodeSampledBitmap(product.imagePath, if (compact) 256 else 512)
        } else null
    }
    val drawableRes = remember(product.drawableKey, shouldShowPhoto) {
        if (shouldShowPhoto) productDrawableRes(product.drawableKey) else null
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                if (product.division == "FNB") listOf(Navy900, Brand700)
                else listOf(Slate800, Slate600)
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        when {
            localBitmap != null -> Image(
                bitmap = localBitmap.asImageBitmap(),
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            drawableRes != null -> Image(
                painter = painterResource(id = drawableRes),
                contentDescription = product.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (product.division == "FNB") Icons.Filled.RestaurantMenu else Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = Cyan400,
                    modifier = Modifier.size(if (compact) 22.dp else 30.dp)
                )
                if (!compact) {
                    Spacer(Modifier.height(4.dp))
                    Text(product.sku, style = MaterialTheme.typography.labelSmall, color = Slate200)
                }
            }
        }
    }
}
