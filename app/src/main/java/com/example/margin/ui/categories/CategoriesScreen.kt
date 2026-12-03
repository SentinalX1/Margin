package com.example.margin.ui.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.Category
import com.example.margin.domain.model.CategoryType
import com.example.margin.ui.components.CategoryIconMapper
import com.example.margin.ui.components.MarginCard
import com.example.margin.ui.theme.MarginThemeTokens
import com.example.margin.ui.theme.marginGlass
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoriesViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val categories: StateFlow<List<Category>> = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createCategory(name: String, type: CategoryType, iconKey: String, colorHex: Long) {
        viewModelScope.launch {
            container.categoryRepository.createCategory(name, type, iconKey, colorHex)
        }
    }

    fun updateCategory(id: Long, name: String, iconKey: String, colorHex: Long) {
        viewModelScope.launch {
            container.categoryRepository.updateCategory(id, name, iconKey, colorHex)
        }
    }

    fun setArchived(id: Long, archived: Boolean) {
        viewModelScope.launch {
            container.categoryRepository.setArchived(id, archived)
        }
    }

    fun deleteCustomCategory(id: Long) {
        viewModelScope.launch {
            container.categoryRepository.deleteCustomCategory(id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CategoriesViewModel(container) as T
    }
}

@Composable
fun ManageCategoriesScreen(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
) {
    val allCategories by viewModel.categories.collectAsStateWithLifecycle()
    val colors = MarginThemeTokens.colors
    var selectedTab by remember { mutableStateOf(CategoryType.EXPENSE) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }

    val filtered = allCategories.filter { it.type == selectedTab }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                    }
                    Text("Categories", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                }
                Button(
                    onClick = {
                        editingCategory = null
                        showCreateSheet = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryType.entries.forEach { t ->
                    val selected = selectedTab == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.primary.copy(alpha = 0.2f) else colors.surface)
                            .border(1.dp, if (selected) colors.primary else colors.divider, RoundedCornerShape(14.dp))
                            .clickable { selectedTab = t }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (t == CategoryType.EXPENSE) "Expense" else "Income",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.primary else colors.textPrimary,
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { cat ->
            val catColor = Color(cat.colorHex)
            MarginCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(catColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CategoryIconMapper.iconFor(cat.iconKey),
                                contentDescription = null,
                                tint = catColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (cat.isArchived) colors.textSecondary else colors.textPrimary,
                            )
                            Text(
                                text = if (cat.isArchived) "Archived" else if (cat.isDefault) "Default" else "Custom",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = {
                                editingCategory = cat
                                showCreateSheet = true
                            }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.setArchived(cat.id, !cat.isArchived) }) {
                            Icon(
                                imageVector = if (cat.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = if (cat.isArchived) "Unarchive" else "Archive",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (!cat.isDefault) {
                            IconButton(onClick = { viewModel.deleteCustomCategory(cat.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.coral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        AddEditCategorySheet(
            existing = editingCategory,
            defaultType = selectedTab,
            onDismiss = { showCreateSheet = false },
            onSave = { name, type, iconKey, colorHex ->
                val target = editingCategory
                if (target == null) {
                    viewModel.createCategory(name, type, iconKey, colorHex)
                } else {
                    viewModel.updateCategory(target.id, name, iconKey, colorHex)
                }
                showCreateSheet = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditCategorySheet(
    existing: Category?,
    defaultType: CategoryType,
    onDismiss: () -> Unit,
    onSave: (name: String, type: CategoryType, iconKey: String, colorHex: Long) -> Unit,
) {
    val colors = MarginThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "category") }
    var colorHex by remember(existing) { mutableStateOf(existing?.colorHex ?: CategoryIconMapper.presetColorPalette.first()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 12.dp)
                .marginGlass(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tintColor = colors.surface.copy(alpha = 0.96f),
                )
                .navigationBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (existing == null) "New category" else "Edit category",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Color", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryIconMapper.presetColorPalette.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (colorHex == hex) 2.5.dp else 0.dp, colors.textPrimary, CircleShape)
                            .clickable { colorHex = hex },
                    )
                }
            }

            Text("Icon", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryIconMapper.availableIcons.forEach { (key, icon) ->
                    val selected = iconKey == key
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) Color(colorHex).copy(alpha = 0.25f) else colors.surfaceElevated)
                            .border(1.dp, if (selected) Color(colorHex) else colors.divider, RoundedCornerShape(12.dp))
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = key, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Button(
                    onClick = { onSave(name, existing?.type ?: defaultType, iconKey, colorHex) },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                    modifier = Modifier.weight(1.4f).height(50.dp),
                ) {
                    Text("Save")
                }
            }
        }
    }
}
