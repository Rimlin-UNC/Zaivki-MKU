package com.yamaster.manager.presentation.profiles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.ProfileType
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTextField
import com.yamaster.manager.presentation.components.ConfirmDialog
import com.yamaster.manager.presentation.components.EmptyState
import com.yamaster.manager.presentation.components.PrimaryButton
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.navigation.AppTab
import com.yamaster.manager.presentation.navigation.MainScaffold
import com.yamaster.manager.presentation.theme.Brand
import com.yamaster.manager.presentation.theme.AppIcons

/** Экран профилей компаний-исполнителей. */
@Composable
fun ProfilesScreen(
    onOpenTab: (AppTab) -> Unit,
    viewModel: ProfilesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var profileToDelete by remember { mutableStateOf<CompanyProfile?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    MainScaffold(
        title = "Профили",
        subtitle = "Реквизиты для счетов",
        selectedTab = AppTab.PROFILES,
        onTabSelected = onOpenTab,
        fabText = "Добавить профиль",
        onFabClick = { viewModel.startEditing(viewModel.newProfile()) },
        snackbarHost = { SnackbarHost(hostState = snackbar) }
    ) { padding ->
        if (state.profiles.isEmpty()) {
            EmptyState(
                text = "Профилей пока нет. Добавьте реквизиты своей компании.",
                icon = AppIcons.Business,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = state.profiles, key = { it.id }) { profile ->
                    ProfileCard(
                        profile = profile,
                        onEdit = { viewModel.startEditing(profile) },
                        onDelete = { profileToDelete = profile },
                        onActivate = { viewModel.setActive(profile) }
                    )
                }
            }
        }
    }

    profileToDelete?.let { profile ->
        ConfirmDialog(
            title = "Удалить профиль?",
            text = "Профиль «${profile.displayName}» будет удалён.",
            onConfirm = {
                viewModel.delete(profile)
                profileToDelete = null
            },
            onDismiss = { profileToDelete = null }
        )
    }

    state.editing?.let { profile ->
        ProfileEditSheet(
            profile = profile,
            onSave = viewModel::save,
            onDismiss = { viewModel.startEditing(null) }
        )
    }
}

/** Карточка профиля с цветной левой рамкой. */
@Composable
private fun ProfileCard(
    profile: CompanyProfile,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onActivate: () -> Unit
) {
    val accent = when (profile.type) {
        ProfileType.OOO -> Brand.Orange
        ProfileType.IP -> Brand.Info
        ProfileType.SELF_EMPLOYED -> Brand.Warning
        ProfileType.FL -> Brand.Success
    }
    Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 2.dp, shadowElevation = 1.dp) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(width = 6.dp, height = 96.dp)
                    .background(accent, MaterialTheme.shapes.extraSmall)
            )
            Column(modifier = Modifier.weight(1f).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = accent.copy(alpha = 0.15f),
                        contentColor = accent
                    ) {
                        Text(
                            text = profile.type.title,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (profile.isActive) {
                        Text(
                            text = "· активный",
                            style = MaterialTheme.typography.labelMedium,
                            color = Brand.Success,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
                Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                if (profile.inn.isNotBlank()) Text("ИНН ${profile.inn}", style = MaterialTheme.typography.bodySmall)
                if (profile.checkingAccount.isNotBlank()) Text("Р/С ${profile.checkingAccount}", style = MaterialTheme.typography.bodySmall)
                if (profile.phone.isNotBlank()) Text(profile.phone, style = MaterialTheme.typography.bodySmall)
            }
            Column {
                IconButton(onClick = onActivate) {
                    Icon(
                        imageVector = if (profile.isActive) Icons.Default.Star else AppIcons.StarBorder,
                        contentDescription = "Сделать активным",
                        tint = Brand.OrangeAccent
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Редактировать", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Форма профиля (диалог). */
@Composable
fun ProfileEditSheet(
    profile: CompanyProfile,
    onSave: (CompanyProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember(profile.id) { mutableStateOf(profile.type) }
    var companyName by remember(profile.id) { mutableStateOf(profile.companyName) }
    var fullName by remember(profile.id) { mutableStateOf(profile.fullCompanyName) }
    var inn by remember(profile.id) { mutableStateOf(profile.inn) }
    var kpp by remember(profile.id) { mutableStateOf(profile.kpp) }
    var ogrn by remember(profile.id) { mutableStateOf(profile.ogrn) }
    var ogrnip by remember(profile.id) { mutableStateOf(profile.ogrnip) }
    var taxSystem by remember(profile.id) { mutableStateOf(profile.taxSystem) }
    var paymentPurpose by remember(profile.id) { mutableStateOf(profile.paymentPurpose) }
    var bankName by remember(profile.id) { mutableStateOf(profile.bankName) }
    var bik by remember(profile.id) { mutableStateOf(profile.bik) }
    var checking by remember(profile.id) { mutableStateOf(profile.checkingAccount) }
    var correspondent by remember(profile.id) { mutableStateOf(profile.correspondentAccount) }
    var phone by remember(profile.id) { mutableStateOf(profile.phone) }
    var email by remember(profile.id) { mutableStateOf(profile.email) }
    var address by remember(profile.id) { mutableStateOf(profile.address) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 6.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionTitle(text = if (profile.companyName.isBlank()) "Новый профиль" else "Редактирование профиля", icon = AppIcons.AccountBalance)
                AppDropdown(
                    items = ProfileType.entries,
                    selected = type,
                    onSelect = { type = it },
                    itemLabel = { it.title },
                    label = "Тип",
                    modifier = Modifier.fillMaxWidth()
                )
                AppTextField(value = companyName, onValueChange = { companyName = it }, label = "Наименование / ФИО", modifier = Modifier.fillMaxWidth())
                AppTextField(value = fullName, onValueChange = { fullName = it }, label = "Полное наименование", modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = inn,
                        onValueChange = { inn = it.filter { ch -> ch.isDigit() } },
                        label = "ИНН",
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number
                    )
                    if (type == ProfileType.OOO) {
                        AppTextField(
                            value = kpp,
                            onValueChange = { kpp = it.filter { ch -> ch.isDigit() } },
                            label = "КПП",
                            modifier = Modifier.weight(1f),
                            keyboardType = KeyboardType.Number
                        )
                    }
                }
                if (type == ProfileType.OOO) {
                    AppTextField(value = ogrn, onValueChange = { ogrn = it }, label = "ОГРН", modifier = Modifier.fillMaxWidth())
                }
                if (type == ProfileType.IP || type == ProfileType.SELF_EMPLOYED) {
                    AppTextField(value = ogrnip, onValueChange = { ogrnip = it }, label = "ОГРНИП", modifier = Modifier.fillMaxWidth())
                }
                if (type != ProfileType.FL) {
                    AppDropdown(
                        items = listOf("УСН (упрощённая)", "ОСНО (общая)", "ПСН (патент)", "НПД (самозанятый)"),
                        selected = taxSystem.takeIf { it.isNotBlank() },
                        onSelect = { taxSystem = it },
                        itemLabel = { it },
                        label = "Налоговый режим",
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    AppTextField(
                        value = paymentPurpose,
                        onValueChange = { paymentPurpose = it },
                        label = "Назначение платежа",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                AppTextField(value = bankName, onValueChange = { bankName = it }, label = "Банк", modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = bik, onValueChange = { bik = it.filter { ch -> ch.isDigit() } }, label = "БИК", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    AppTextField(value = correspondent, onValueChange = { correspondent = it.filter { ch -> ch.isDigit() } }, label = "К/С", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                AppTextField(value = checking, onValueChange = { checking = it.filter { ch -> ch.isDigit() } }, label = "Расчётный счёт", modifier = Modifier.fillMaxWidth(), keyboardType = KeyboardType.Number)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = phone, onValueChange = { phone = it }, label = "Телефон", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Phone)
                    AppTextField(value = email, onValueChange = { email = it }, label = "E-mail", modifier = Modifier.weight(1f))
                }
                AppTextField(value = address, onValueChange = { address = it }, label = "Адрес", modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Отмена") }
                    PrimaryButton(
                        text = "Сохранить",
                        onClick = {
                            onSave(
                                profile.copy(
                                    type = type,
                                    companyName = companyName.trim(),
                                    fullCompanyName = fullName.trim(),
                                    inn = inn,
                                    kpp = kpp,
                                    ogrn = ogrn,
                                    ogrnip = ogrnip,
                                    taxSystem = taxSystem,
                                    paymentPurpose = paymentPurpose,
                                    bankName = bankName,
                                    bik = bik,
                                    checkingAccount = checking,
                                    correspondentAccount = correspondent,
                                    phone = phone,
                                    email = email,
                                    address = address
                                )
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
