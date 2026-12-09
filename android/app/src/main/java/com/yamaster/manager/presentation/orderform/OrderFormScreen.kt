package com.yamaster.manager.presentation.orderform

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.domain.model.WorkPhoto
import com.yamaster.manager.presentation.components.AppTopBar
import com.yamaster.manager.presentation.components.ConfirmDialog
import com.yamaster.manager.presentation.components.FullscreenPhotoDialog
import com.yamaster.manager.presentation.components.PrimaryButton
import com.yamaster.manager.presentation.theme.Brand
import java.io.File
import com.yamaster.manager.presentation.theme.AppIcons

/**
 * Экран создания/редактирования заявки — три шага:
 * 1. Заказчик, 2. Работы, 3. Итог.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderFormScreen(
    orderId: String?,
    onBack: () -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: OrderFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val services by viewModel.services.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val context = LocalContext.current

    var step by remember { mutableIntStateOf(1) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var fullscreenPhoto by remember { mutableStateOf<WorkPhoto?>(null) }
    var photoTargetWork by remember { mutableStateOf<String?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var showPhotoSourceDialog by remember { mutableStateOf<String?>(null) }

    // Камера: сохраняем во временный файл, затем сжимаем и переносим в хранилище
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            val uri = cameraUri
            val workId = photoTargetWork
            if (uri != null && workId != null) viewModel.addPhoto(workId, uri)
        }
        cameraUri = null
        photoTargetWork = null
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val workId = photoTargetWork
        if (uri != null && workId != null) viewModel.addPhoto(workId, uri)
        photoTargetWork = null
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    // Автосохранение черновика при выходе из формы
    DisposableEffect(Unit) {
        onDispose { viewModel.saveDraft() }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (orderId == null) "Новая заявка" else "Заявка №${state.invoiceNumber ?: "черновик"}",
                subtitle = when (step) {
                    1 -> "Шаг 1 из 3 · Заказчик"
                    2 -> "Шаг 2 из 3 · Работы"
                    else -> "Шаг 3 из 3 · Итог"
                },
                onBack = {
                    if (step > 1) step-- else onBack()
                }
            )
        },
        bottomBar = {
            FormBottomBar(
                step = step,
                isSaving = state.isSaving,
                onStepChange = { step = it },
                onSave = viewModel::save
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            StepsIndicator(current = step, onStepClick = { step = it })
            when (step) {
                1 -> CustomerTab(
                    state = state,
                    profiles = profiles,
                    onCustomerName = viewModel::onCustomerName,
                    onCustomerPhone = viewModel::onCustomerPhone,
                    onCustomerAddress = viewModel::onCustomerAddress,
                    onCustomerFloor = viewModel::onCustomerFloor,
                    onMkuToggle = viewModel::onMkuToggle,
                    onMkuOrganization = viewModel::onMkuOrganization,
                    onMkuObject = viewModel::onMkuObject,
                    onObjectExpanded = viewModel::onObjectExpanded,
                    onProfileSelected = viewModel::onProfileSelected,
                    onPaymentPurpose = viewModel::onPaymentPurpose,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                )

                2 -> WorksTab(
                    state = state,
                    services = services,
                    onAddFromCatalog = viewModel::addFromCatalog,
                    onAddEmpty = viewModel::addEmptyWork,
                    onUpdateWork = { id, name, unit, qty, price ->
                        viewModel.updateWork(id, name, unit, qty, price)
                    },
                    onRemoveWork = viewModel::removeWork,
                    onMoveWork = viewModel::moveWork,
                    onAddPhoto = { workId ->
                        photoTargetWork = workId
                        showPhotoSourceDialog = workId
                    },
                    onRemovePhoto = viewModel::removePhoto,
                    onOpenPhoto = { fullscreenPhoto = it },
                    onOpenCatalog = onOpenCatalog,
                    modifier = Modifier.fillMaxSize()
                )

                else -> SummaryTab(
                    state = state,
                    profiles = profiles,
                    onStatusChange = viewModel::onStatusChange,
                    onNotes = viewModel::onNotes,
                    onDelete = { showDeleteDialog = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                )
            }
        }
    }

    // Диалог выбора источника фото
    showPhotoSourceDialog?.let { workId ->
        PhotoSourceDialog(
            onCamera = {
                showPhotoSourceDialog = null
                val file = File(context.cacheDir, "images").apply { mkdirs() }
                    .let { File(it, "photo_${System.currentTimeMillis()}.jpg") }
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                cameraUri = uri
                takePicture.launch(uri)
            },
            onGallery = {
                showPhotoSourceDialog = null
                pickImage.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showPhotoSourceDialog = null }
        )
    }

    fullscreenPhoto?.let { photo ->
        FullscreenPhotoDialog(photoPath = photo.path, onDismiss = { fullscreenPhoto = null })
    }

    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Удалить заявку?",
            text = "Действие необратимо: заявка и все её фотографии будут удалены.",
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

/** Индикатор шагов (три кружочка с соединительными линиями). */
@Composable
private fun StepsIndicator(current: Int, onStepClick: (Int) -> Unit) {
    val steps = listOf(
        Triple(1, "Заказчик", Icons.Default.Person),
        Triple(2, "Работы", AppIcons.Description),
        Triple(3, "Итог", AppIcons.Save)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, (number, label, icon) ->
            StepCircle(
                number = number,
                label = label,
                icon = icon,
                active = current == number,
                completed = current > number,
                onClick = { onStepClick(number) }
            )
            if (index < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .size(height = 2.dp, width = 0.dp)
                        .fillMaxWidth()
                        .background(
                            if (current > number) Brand.Success else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun StepCircle(
    number: Int,
    label: String,
    icon: ImageVector,
    active: Boolean,
    completed: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(if (active) 44.dp else 38.dp)
                .background(
                    color = when {
                        completed -> Brand.Success
                        active -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = CircleShape
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Text("✓", color = Color.White, style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (active || completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Нижняя панель формы: навигация по шагам и сохранение. */
@Composable
private fun FormBottomBar(
    step: Int,
    isSaving: Boolean,
    onStepChange: (Int) -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (step > 1) {
            Button(
                onClick = { onStepChange(step - 1) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Назад") }
        }
        if (step < 3) {
            PrimaryButton(
                text = "Далее",
                onClick = { onStepChange(step + 1) },
                modifier = Modifier.weight(1f)
            )
        } else {
            PrimaryButton(
                text = "Сохранить заявку",
                onClick = onSave,
                loading = isSaving,
                icon = AppIcons.Save,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
