package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.NoxszMode
import com.example.ui.theme.NoxszAmber
import com.example.ui.theme.NoxszCyan
import com.example.ui.theme.NoxszEmerald
import com.example.ui.theme.NoxszViolet

@Composable
fun WelcomeHero(
    onStarterPrompt: (String, NoxszMode) -> Unit,
    onPickFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NoxszCyan.copy(alpha = 0.28f),
                            NoxszViolet.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_noxsz_icon_1796841203252),
                contentDescription = "Logotipo de Noxsz",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(NoxszCyan, NoxszViolet)),
                        shape = RoundedCornerShape(22.dp)
                    )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Hola, soy Noxsz",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Tu IA rápida para conversar, crear imágenes, diseñar modelos 3D bonitos y scripts de Roblox Studio, conectar apps y revisar archivos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarterActionCard(
                    icon = Icons.Rounded.ViewInAr,
                    tint = NoxszAmber,
                    title = "Modelo 3D Roblox",
                    subtitle = "Casa moderna o portal detallado (.rbxmx)",
                    onClick = {
                        onStarterPrompt(
                            "Crea un modelo 3D bonito y muy detallado para Roblox Studio (.rbxmx) de una casa moderna de dos pisos con ventanales de cristal, terraza, piscina iluminada con neón cian y puerta principal.",
                            NoxszMode.ROBLOX_MODEL
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_roblox_model_card")
                )
                StarterActionCard(
                    icon = Icons.Rounded.Image,
                    tint = NoxszViolet,
                    title = "Crear imagen",
                    subtitle = "Ciudad futurista neón bajo la lluvia",
                    onClick = {
                        onStarterPrompt(
                            "Crea una imagen espectacular de una ciudad futurista cyberpunk bajo la lluvia con luces neón cian y violeta, estilo cinematográfico",
                            NoxszMode.IMAGE
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_image_card")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StarterActionCard(
                    icon = Icons.Rounded.Code,
                    tint = NoxszCyan,
                    title = "Script Roblox",
                    subtitle = "Tienda con monedas y DataStore",
                    onClick = {
                        onStarterPrompt(
                            "Crea un sistema completo para Roblox Studio en Luau con monedas, guardado seguro con DataStoreService y una tienda de objetos en ServerScriptService",
                            NoxszMode.ROBLOX
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_roblox_card")
                )
                StarterActionCard(
                    icon = Icons.Rounded.Description,
                    tint = NoxszEmerald,
                    title = "Revisar archivo",
                    subtitle = "Sube un archivo para corregir faltas",
                    onClick = onPickFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_file_card")
                )
            }
        }
    }
}

@Composable
private fun StarterActionCard(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            shape = RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2
            )
        }
    }
}
