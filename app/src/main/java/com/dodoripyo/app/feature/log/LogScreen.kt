package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

@Composable
fun LogScreen() {
    Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text(text = stringResource(R.string.tab_log), style = MaterialTheme.typography.headlineMedium)
    }
}
