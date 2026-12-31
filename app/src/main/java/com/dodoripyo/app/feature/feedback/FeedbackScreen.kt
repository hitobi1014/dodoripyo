package com.dodoripyo.app.feature.feedback

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoLoading
import com.dodoripyo.app.core.designsystem.DodoSegments
import com.dodoripyo.app.core.designsystem.DodoSnackbarHost
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FEEDBACK_MAX_LENGTH
import com.dodoripyo.app.domain.model.FeedbackError
import com.dodoripyo.app.domain.model.FeedbackType
import kotlinx.coroutines.launch

private val PhotoOnly = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)

/** 버그나 바라는 점을 앱 안에서 바로 보낸다. 꼭 써야 하는 것은 내용 한 칸뿐이다. */
@Composable
fun FeedbackScreen(onClose: () -> Unit, viewModel: FeedbackViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(viewModel::onPhotoPicked)
    }
    FeedbackEffects(viewModel, snackbar, onClose)
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
        ) {
            DodoTopBar(stringResource(R.string.feedback_title), stringResource(R.string.back), onClose)
            DodoSegments(
                options = listOf(
                    FeedbackType.BUG to stringResource(R.string.feedback_type_bug),
                    FeedbackType.IMPROVEMENT to stringResource(R.string.feedback_type_improvement)
                ),
                selected = uiState.draft.type,
                onSelect = viewModel::onTypeChange
            )
            ContentField(uiState, viewModel::onContentChange)
            PhotoSection(
                photo = uiState.draft.photo,
                isReading = uiState.isReadingPhoto,
                isEnabled = !uiState.isSending && !uiState.isReadingPhoto,
                onPick = { pickPhoto.launch(PhotoOnly) },
                onRemove = viewModel::onPhotoRemove
            )
            DodoTextField(
                value = uiState.draft.replyEmail,
                onValueChange = viewModel::onReplyEmailChange,
                label = stringResource(R.string.feedback_email),
                error = stringResource(R.string.feedback_email_invalid).takeIf { uiState.isEmailRejected },
                keyboardType = KeyboardType.Email
            )
            Notice(uiState.appInfo)
            uiState.error?.let { ErrorText(it) }
            SendButton(uiState, viewModel::onSend)
        }
        DodoSnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun FeedbackEffects(viewModel: FeedbackViewModel, snackbar: SnackbarHostState, onClose: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                // 화면을 떠나므로 스낵바 대신 토스트를 쓴다.
                is FeedbackEffect.Sent -> {
                    Toast.makeText(context, resources.getString(effect.text), Toast.LENGTH_LONG).show()
                    onClose()
                }

                is FeedbackEffect.Message -> launch { snackbar.showSnackbar(resources.getString(effect.text)) }
            }
        }
    }
}

@Composable
private fun ContentField(uiState: FeedbackUiState, onChange: (String) -> Unit) {
    val label = when (uiState.draft.type) {
        FeedbackType.BUG -> R.string.feedback_content_bug
        FeedbackType.IMPROVEMENT -> R.string.feedback_content_improvement
    }
    DodoTextField(
        value = uiState.draft.content,
        onValueChange = onChange,
        label = stringResource(label),
        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp),
        warning = stringResource(R.string.feedback_content_count, uiState.draft.content.length, FEEDBACK_MAX_LENGTH),
        singleLine = false
    )
}

/** 무엇이 함께 가는지 보내기 전에 그대로 보여 준다. */
@Composable
private fun Notice(appInfo: AppInfo) {
    Text(
        text = stringResource(R.string.feedback_notice, appInfo.appVersion, appInfo.osVersion, appInfo.device),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ErrorText(error: FeedbackError) {
    val text = when (error) {
        FeedbackError.UNREACHABLE -> R.string.feedback_error_unreachable
        FeedbackError.NOT_ACCEPTED -> R.string.feedback_error_not_accepted
        FeedbackError.TOO_MANY -> R.string.feedback_error_too_many
        FeedbackError.REJECTED -> R.string.feedback_error_rejected
    }
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun SendButton(uiState: FeedbackUiState, onSend: () -> Unit) {
    val label = when {
        uiState.isSending -> R.string.feedback_sending
        uiState.error != null -> R.string.feedback_resend
        else -> R.string.feedback_send
    }
    DodoButton(
        onClick = onSend,
        enabled = uiState.canSend,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    ) {
        if (uiState.isSending) {
            DodoLoading(Modifier.padding(end = DodoSpacing.small), color = LocalContentColor.current)
        }
        Text(stringResource(label))
    }
}
