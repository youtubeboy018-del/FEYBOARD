package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MelodyViewModel
import com.example.data.FeatureCatalog
import com.example.data.FeatureCategory
import com.example.data.FeatureItem
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuminousTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.WarmAmber

@Composable
fun FeaturesScreen(
    viewModel: MelodyViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FeatureCategory?>(null) }
    var newSnippet by remember { mutableStateOf("") }

    val filteredFeatures by remember(query, selectedCategory) {
        derivedStateOf {
            FeatureCatalog.allFeatures.filter { item ->
                val matchesCat = selectedCategory == null || item.category == selectedCategory
                val q = query.trim().lowercase()
                val matchesText = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.number.toString() == q
                matchesCat && matchesText
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("45 Unique Features", style = MaterialTheme.typography.headlineLarge, color = InkPrimary)
                    Text(
                        "Exclusive audio, video, Bangla typing & ringtone powers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ElectricCoral.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "${settings.enabledFeatures.size}/45",
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = ElectricCoral,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Preset buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.enableAllFeatures() },
                    colors = ButtonDefaults.buttonColors(containerColor = LuminousTeal, contentColor = ObsidianBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("enable_all_features_button")
                ) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Enable All 45", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { viewModel.resetFeatureDefaults() },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Defaults", maxLines = 1)
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search features (guitar, video, bangla...)") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("features_search_input")
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All (45)") }
                )
                FeatureCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCoral.copy(alpha = 0.22f),
                            selectedLabelColor = ElectricCoral
                        )
                    )
                }
            }
        }

        // Quick Add Phrase to Clipboard Vault
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newSnippet,
                        onValueChange = { newSnippet = it },
                        placeholder = { Text("Add quick phrase to clipboard vault") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newSnippet.isNotBlank()) {
                                viewModel.addClipboardSnippet(newSnippet)
                                newSnippet = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WarmAmber, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add snippet", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        items(filteredFeatures, key = { it.id }) { feature ->
            val enabled = settings.hasFeature(feature.id)
            FeatureToggleCard(
                feature = feature,
                enabled = enabled,
                onToggle = { viewModel.toggleFeature(feature.id) }
            )
        }
    }
}

@Composable
private fun FeatureToggleCard(
    feature: FeatureItem,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val accent = when (feature.category) {
        FeatureCategory.AUDIO -> ElectricCoral
        FeatureCategory.VISUAL -> LuminousTeal
        FeatureCategory.TYPING -> WarmAmber
        FeatureCategory.STUDIO -> Color(0xFFA78BFA)
        FeatureCategory.ERGONOMICS -> Color(0xFF34D399)
    }

    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) StudioSurfaceElevated else StudioSurface,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.42f) else StudioBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feature_card_${feature.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = if (enabled) 0.22f else 0.1f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = feature.number.toString().padStart(2, '0'),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = accent
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                Text(
                    text = feature.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                Text(
                    text = feature.category.label.uppercase(),
                    fontFamily = MonoFontFamily,
                    fontSize = 9.sp,
                    color = accent.copy(alpha = 0.85f)
                )
            }

            Switch(
                checked = enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBg,
                    checkedTrackColor = accent
                )
            )
        }
    }
}
