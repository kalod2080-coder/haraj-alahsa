package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.HarajConstants
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary

/**
 * Reusable searchable & grouped picker for all 60 Eastern Province cities,
 * Al-Ahsa city districts, and eastern/northern Al-Ahsa villages & towns.
 */
@Composable
fun LocationPickerDialog(
    selectedLocation: String,
    includeAllOption: Boolean = false,
    title: String = "اختر المدينة أو الحي أو القرية",
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val normalizedQuery = query.trim()

    val filteredGroups = remember(normalizedQuery) {
        HarajConstants.DISTRICT_GROUPS.mapNotNull { (groupTitle, items) ->
            val matched = if (normalizedQuery.isEmpty()) {
                items
            } else {
                items.filter {
                    it.name.contains(normalizedQuery, ignoreCase = true) ||
                        groupTitle.contains(normalizedQuery, ignoreCase = true)
                }
            }
            if (matched.isNotEmpty()) groupTitle to matched else null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = HarajBlue, modifier = Modifier.size(22.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = HarajTextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    placeholder = { Text("ابحث عن مدينة أو حي أو قرية...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = HarajBlue) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HarajBlue,
                        unfocusedBorderColor = HarajDivider
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_picker_search_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (includeAllOption && (normalizedQuery.isEmpty() || "كل الأحياء".contains(normalizedQuery))) {
                        item(key = "all_locations") {
                            LocationOptionRow(
                                label = "كل الأحياء والمدن والقرى",
                                selected = selectedLocation == "كل الأحياء",
                                onClick = {
                                    onSelect("كل الأحياء")
                                    onDismiss()
                                }
                            )
                        }
                    }

                    filteredGroups.forEach { (groupTitle, locations) ->
                        item(key = "header_$groupTitle") {
                            Column(modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)) {
                                Text(
                                    text = "$groupTitle (${locations.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = HarajBlue
                                )
                                HorizontalDivider(
                                    color = HarajBlue.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        items(locations, key = { "${groupTitle}_${it.name}" }) { dist ->
                            LocationOptionRow(
                                label = dist.name,
                                selected = selectedLocation == dist.name,
                                onClick = {
                                    onSelect(dist.name)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    if (filteredGroups.isEmpty() && (!includeAllOption || !"كل الأحياء".contains(normalizedQuery))) {
                        item(key = "empty") {
                            Text(
                                text = "لا توجد نتائج مطابقة للبحث.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HarajTextSecondary,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = HarajTextSecondary)
            }
        }
    )
}

@Composable
private fun LocationOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) HarajBlueSoft else Color(0xFFF8FAFC),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.6.dp,
            color = if (selected) HarajBlue else HarajDivider
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = if (selected) HarajBlue else HarajTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) HarajBlue else HarajTextPrimary
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = HarajPriceGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
