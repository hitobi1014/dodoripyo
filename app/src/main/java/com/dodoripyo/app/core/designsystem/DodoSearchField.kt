package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import com.dodoripyo.app.R

/** 목록 위에 늘 보이는 검색창. 입력하면 바로 걸러지므로 키보드의 검색 키는 키보드만 닫는다. */
@Composable
fun DodoSearchField(query: String, onQueryChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        shape = MaterialTheme.shapes.medium,
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(hint) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.search_clear))
                }
            }
        },
        singleLine = true,
        colors = dodoFieldColors(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = modifier.fillMaxWidth()
    )
}

/** 검색어가 바뀌면 목록을 맨 위로 올린다. 그대로 두면 위쪽에 다시 생긴 줄이 화면 밖에 숨는다. */
@Composable
fun ScrollToTopOnSearch(listState: LazyListState, query: String) {
    // 다른 화면에서 돌아왔을 때는 보던 자리를 지킨다.
    var shownQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query == shownQuery) return@LaunchedEffect
        shownQuery = query
        listState.scrollToItem(0)
    }
}
