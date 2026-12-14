package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar

/** 오픈소스 목록. 누르면 라이선스 원문을 보여 준다. 바뀌는 데이터가 없어 ViewModel을 두지 않는다. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    var openedIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    openedIndex?.let { LicenseDialog(OPEN_SOURCES[it]) { openedIndex = null } }
    Column(
        modifier = Modifier.fillMaxSize().padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        DodoTopBar(stringResource(R.string.settings_licenses), stringResource(R.string.back), onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            items(OPEN_SOURCES) { source ->
                DodoCard(modifier = Modifier.fillMaxWidth().clickable { openedIndex = OPEN_SOURCES.indexOf(source) }) {
                    Column(modifier = Modifier.padding(DodoSpacing.card)) {
                        Text(text = stringResource(source.name), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(source.owner) + " · " + stringResource(source.license),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseDialog(source: OpenSource, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val text = remember(source) {
        resources.openRawResource(source.text).bufferedReader().use { it.readText() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(source.name)) },
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } }
    )
}
