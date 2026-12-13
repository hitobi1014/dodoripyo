package com.dodoripyo.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar

// 편집 창이 새 카테고리를 만드는 중이라는 표시.
private const val NEW_CATEGORY = ""

@Composable
fun CategoriesScreen(onBack: () -> Unit, viewModel: CategoriesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmingId by rememberSaveable { mutableStateOf<String?>(null) }

    editingId?.let { id ->
        val target = uiState.categories.firstOrNull { it.id == id }
        CategoryDialog(
            category = target,
            onSave = { name ->
                viewModel.onSave(target?.id, name)
                editingId = null
            },
            onArchive = {
                // 항목이 있으면 함께 보관된다고 한 번 더 묻는다.
                if (target != null && target.itemCount > 0) confirmingId = id else viewModel.onArchive(id)
                editingId = null
            },
            onDismiss = { editingId = null }
        )
    }
    uiState.categories.firstOrNull { it.id == confirmingId }?.let { category ->
        ArchiveConfirmDialog(
            category = category,
            onConfirm = {
                viewModel.onArchive(category.id)
                confirmingId = null
            },
            onDismiss = { confirmingId = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(DodoSpacing.screen)
                .padding(bottom = DodoSpacing.fabClearance),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            DodoTopBar(stringResource(R.string.categories_title), stringResource(R.string.back), onBack)
            ReorderableCategories(uiState.categories, onClick = { editingId = it }, onReorder = viewModel::onReorder)
            if (uiState.archived.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.categories_archived),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                uiState.archived.forEach { category ->
                    CategoryCard(category.name) {
                        TextButton(onClick = { viewModel.onUnarchive(category.id) }) {
                            Text(stringResource(R.string.categories_unarchive))
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { editingId = NEW_CATEGORY },
            icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.categories_add)) },
            text = { Text(stringResource(R.string.categories_add)) },
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.align(Alignment.BottomEnd).padding(DodoSpacing.screen)
        )
    }
}
