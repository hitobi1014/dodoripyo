package com.dodoripyo.app.core.designsystem

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

/** 목록 묶음의 제목. 개수를 옆에 두고, 그 묶음에만 해당하는 버튼은 [actions]로 오른쪽 끝에 둔다. */
@Composable
fun ListHeading(
    title: String,
    count: Int?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(modifier = modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() }
        )
        if (count != null) {
            Text(
                text = numberText(count.toString()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = DodoSpacing.small)
            )
        }
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** [ListHeading] 오른쪽의 작은 버튼. */
@Composable
fun HeadingButton(text: String, onClick: () -> Unit, @DrawableRes icon: Int? = null) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = DodoSpacing.small)) {
        icon?.let {
            Icon(
                painterResource(it),
                contentDescription = null,
                modifier = Modifier.padding(end = DodoSpacing.tiny).size(18.dp)
            )
        }
        Text(text)
    }
}

/** 보관함을 보는 중이라는 제목. 뒤로 가기를 누르면 원래 목록으로 돌아간다. */
@Composable
fun ArchiveHeading(title: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(text = title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    }
}
