package com.fixora.app.feature.reports.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.fixora.app.R
import com.fixora.app.core.designsystem.component.FixoraPrimaryButton
import com.fixora.app.core.designsystem.theme.FixoraTheme
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.ui.message
import com.fixora.app.feature.account.ui.components.AccountScaffold
import com.fixora.app.feature.account.ui.components.FormErrorText
import com.fixora.app.feature.auth.ui.components.AuthTextField
import com.fixora.app.feature.payment.ui.ChoiceChip
import com.fixora.app.feature.payment.ui.OutlineActionButton
import com.fixora.app.feature.reports.domain.ReportCategory
import com.fixora.app.feature.reports.domain.ReportRules
import com.fixora.app.feature.reports.domain.ReportType
import com.fixora.app.feature.servicerequest.data.EvidenceProblem
import com.fixora.app.feature.servicerequest.ui.trip.EvidenceRow
import java.io.File

/**
 * Reportar un problema de un servicio (ANDROID-30). Al levantarlo se abre su detalle con el folio,
 * y «atrás» ya no regresa al formulario.
 */
@Composable
fun ReportProblemScreen(
    onBack: () -> Unit,
    onCreated: (reportId: String) -> Unit,
    viewModel: ReportProblemViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val noCamera = stringResource(R.string.profile_photo_no_camera)
    LaunchedEffect(state.createdId) { state.createdId?.let(onCreated) }

    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) viewModel.onEvidencePicked(cameraUri)
    }
    // Selector del sistema: no pide permiso de almacenamiento.
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onEvidencePicked(uri)
    }

    ReportProblemContent(
        state = state,
        onBack = onBack,
        onSelectType = viewModel::selectType,
        onSelectCategory = viewModel::selectCategory,
        onDescriptionChange = viewModel::onDescriptionChange,
        onTakePhoto = {
            val uri = newReportPhotoUri(context)
            cameraUri = uri
            try {
                takePhoto.launch(uri)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noCamera, Toast.LENGTH_SHORT).show()
            }
        },
        onPickMedia = { pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
        onRemoveEvidence = viewModel::removeEvidence,
        onSubmit = viewModel::submit,
    )
}

@Composable
private fun ReportProblemContent(
    state: ReportProblemUiState,
    onBack: () -> Unit,
    onSelectType: (ReportType) -> Unit,
    onSelectCategory: (ReportCategory) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickMedia: () -> Unit,
    onRemoveEvidence: (Long) -> Unit,
    onSubmit: () -> Unit,
) {
    AccountScaffold(
        title = stringResource(R.string.report_form_title),
        onBack = { if (!state.isSending) onBack() },
        bottomBar = {
            FixoraPrimaryButton(text = stringResource(R.string.report_form_send), onClick = onSubmit, loading = state.isSending)
        },
    ) {
        Text(stringResource(R.string.report_form_hint), style = MaterialTheme.typography.bodyMedium, color = Slate500)

        // Garantía y reclamación solo aparecen cuando proceden.
        if (state.allowedTypes.size > 1) {
            Label(stringResource(R.string.report_form_type))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.allowedTypes.forEach { type ->
                    ChoiceChip(reportTypeLabel(type), selected = type == state.type, onClick = { onSelectType(type) }, modifier = Modifier.weight(1f))
                }
            }
        }

        Label(stringResource(R.string.report_form_category))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportCategory.entries.forEach { category ->
                CategoryRow(reportCategoryLabel(category), selected = category == state.category, onClick = { onSelectCategory(category) })
            }
        }
        if (state.categoryMissing) FormErrorText(stringResource(R.string.report_form_category_missing))

        AuthTextField(
            value = state.description,
            onValueChange = onDescriptionChange,
            label = stringResource(R.string.report_form_description),
            placeholder = stringResource(R.string.report_form_description_placeholder),
            minLines = 4,
            error = stringResource(R.string.report_form_description_invalid, ReportRules.MIN_DESCRIPTION).takeIf { state.descriptionInvalid },
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Label(stringResource(R.string.report_form_evidence))
            Text(
                stringResource(R.string.report_form_evidence_hint, ReportRules.MAX_EVIDENCE),
                style = MaterialTheme.typography.bodySmall,
                color = Slate500,
            )
        }
        state.evidence.forEach { item ->
            EvidenceRow(item, enabled = !state.isSending, onRemove = { onRemoveEvidence(item.id) })
        }
        if (state.evidence.size < ReportRules.MAX_EVIDENCE) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlineActionButton(
                    text = stringResource(R.string.review_take_photo),
                    onClick = onTakePhoto,
                    enabled = state.canAddEvidence,
                    modifier = Modifier.weight(1f),
                )
                OutlineActionButton(
                    text = stringResource(R.string.review_pick_media),
                    onClick = onPickMedia,
                    enabled = state.canAddEvidence,
                    loading = state.isReading,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        state.problem?.let { FormErrorText(evidenceProblemText(it)) }
        state.error?.let { FormErrorText(it.message()) }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = Navy900)
}

@Composable
private fun CategoryRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = Navy900,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) Navy900 else Mist200, RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

@Composable
internal fun reportTypeLabel(type: ReportType): String = stringResource(
    when (type) {
        ReportType.Report -> R.string.report_type_report
        ReportType.Warranty -> R.string.report_type_warranty
        ReportType.Claim -> R.string.report_type_claim
    },
)

@Composable
internal fun reportCategoryLabel(category: ReportCategory): String = stringResource(
    when (category) {
        ReportCategory.Incomplete -> R.string.report_category_incomplete
        ReportCategory.Overcharge -> R.string.report_category_overcharge
        ReportCategory.Damage -> R.string.report_category_damage
        ReportCategory.Misconduct -> R.string.report_category_misconduct
        ReportCategory.Other -> R.string.report_category_other
    },
)

@Composable
private fun evidenceProblemText(problem: EvidenceProblem): String = when (problem) {
    EvidenceProblem.WrongType -> stringResource(R.string.trip_cancel_evidence_wrong_type)
    EvidenceProblem.TooLarge -> stringResource(R.string.trip_cancel_evidence_too_large)
    EvidenceProblem.Unreadable -> stringResource(R.string.trip_cancel_evidence_unreadable)
}

/** Archivo nuevo en la caché para la foto de la cámara; borra los de reportes anteriores. */
private fun newReportPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    dir.listFiles()?.filter { it.name.startsWith("reporte-") }?.forEach { it.delete() }
    val file = File(dir, "reporte-${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Preview(widthDp = 390, heightDp = 1100)
@Composable
private fun ReportProblemPreview() {
    FixoraTheme {
        ReportProblemContent(
            state = ReportProblemUiState(
                allowedTypes = listOf(ReportType.Report, ReportType.Warranty, ReportType.Claim),
                category = ReportCategory.Overcharge,
            ),
            onBack = {}, onSelectType = {}, onSelectCategory = {}, onDescriptionChange = {},
            onTakePhoto = {}, onPickMedia = {}, onRemoveEvidence = {}, onSubmit = {},
        )
    }
}
