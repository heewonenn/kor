package com.team5.movieguide.ui.subscriptions

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.team5.movieguide.MovieGuideApp
import com.team5.movieguide.data.streaming.SubscriptionTier

@Composable
fun SubscriptionsScreen() {
    val app = LocalContext.current.applicationContext as MovieGuideApp
    val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Подписки KÖR",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Смотрите фильмы и сериалы без рекламы, скачивайте в дорогу и открывайте комнаты Watch Party.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Текущий тариф: ${settings.activeTier.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${settings.activeTier.priceLabel} · Активна",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        items(SubscriptionTier.entries, key = { it.name }) { tier ->
            PlanCard(tier, tier == settings.activeTier) {
                app.container.userPreferences.setSubscriptionTier(tier)
            }
        }
    }
}

@Composable
internal fun PlanCard(tier: SubscriptionTier, isActive: Boolean, select: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val popular = tier == SubscriptionTier.PLUS
    val accent = if (popular) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainer
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainer,
        border = when {
            isActive -> BorderStroke(2.dp, colors.primary)
            popular -> BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f))
            else -> null
        }
    ) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(accent, colors.surfaceContainer)))
            .padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = RoundedCornerShape(50),
                color = if (popular || isActive) colors.primaryContainer else colors.surfaceContainerHighest) {
                Text(if (isActive) "✓ Активен · ${tier.badge}" else tier.badge,
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            Text(tier.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(tier.priceLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            HorizontalDivider(color = colors.outlineVariant)
            tier.features.forEach { feature ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.CheckCircle, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text(feature, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (!isActive) {
                Button(onClick = select, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = if (popular) ButtonDefaults.buttonColors() else ButtonDefaults.filledTonalButtonColors()) {
                    Text("Выбрать «${tier.title}»")
                }
            }
        }
    }
}
