package com.yamaster.manager.presentation.orderform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.ProfileType
import com.yamaster.manager.presentation.components.AccordionItem
import com.yamaster.manager.presentation.components.AnimatedSection
import com.yamaster.manager.presentation.components.AppCard
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTextField
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.theme.AppIcons

/** Вкладка 1 — «Заказчик». */
@Composable
fun CustomerTab(
    state: OrderFormUiState,
    profiles: List<CompanyProfile>,
    onCustomerName: (String) -> Unit,
    onCustomerPhone: (String) -> Unit,
    onCustomerAddress: (String) -> Unit,
    onCustomerFloor: (String) -> Unit,
    onMkuToggle: (Boolean) -> Unit,
    onMkuOrganization: (MkuOrganization) -> Unit,
    onMkuObject: (String?) -> Unit,
    onObjectExpanded: (String?) -> Unit,
    onProfileSelected: (CompanyProfile) -> Unit,
    onPaymentPurpose: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // ---------- Профиль исполнителя ----------
        AppCard {
            SectionTitle(text = "Профиль исполнителя", icon = AppIcons.Business)
            AppDropdown(
                items = profiles,
                selected = profiles.firstOrNull { it.id == state.profileId },
                onSelect = onProfileSelected,
                itemLabel = { "${it.type.title} · ${it.displayName}" },
                label = "Исполнитель",
                supportingText = { it.inn.ifBlank { "ИНН не указан" } }
            )

            val selectedProfile = profiles.firstOrNull { it.id == state.profileId }
            AnimatedSection(visible = selectedProfile?.type == ProfileType.FL) {
                AppTextField(
                    value = state.paymentPurpose,
                    onValueChange = onPaymentPurpose,
                    label = "Назначение платежа",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    leadingIcon = AppIcons.AccountBalance
                )
            }
        }

        // ---------- Данные заказчика ----------
        AppCard {
            SectionTitle(text = "Данные заказчика", icon = Icons.Default.Person)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = state.isMkuCustomer,
                    onCheckedChange = onMkuToggle,
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "Заказчик — МКУ (муниципальное казённое учреждение)",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            AnimatedSection(visible = state.isMkuCustomer) {
                MkuOrganizationSelector(
                    selected = state.mkuOrganization,
                    onSelect = onMkuOrganization
                )

                AnimatedSection(visible = state.mkuOrganization != null) {
                    Text(
                        text = "Объекты ${state.mkuOrganization?.title.orEmpty()}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    state.mkuObjects
                        .filter { it.organization == state.mkuOrganization }
                        .forEach { obj ->
                            AccordionItem(
                                title = obj.name,
                                subtitle = obj.fullName,
                                expanded = state.expandedObjectId == obj.id,
                                onClick = { onObjectExpanded(if (state.expandedObjectId == obj.id) null else obj.id) }
                            ) {
                                Text(
                                    text = obj.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = obj.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = state.mkuObjectId == obj.id,
                                        onCheckedChange = { checked -> onMkuObject(if (checked) obj.id else null) },
                                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                                    )
                                    Text("Выбрать этот объект", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                }
            }

            AnimatedSection(visible = !state.isMkuCustomer) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(
                        value = state.customerName,
                        onValueChange = onCustomerName,
                        label = "ФИО заказчика",
                        leadingIcon = Icons.Default.Person,
                        error = if (state.customerName.isBlank()) null else null
                    )
                    AppTextField(
                        value = state.customerPhone,
                        onValueChange = { input -> onCustomerPhone(Formatters.phoneMask(input)) },
                        label = "Телефон",
                        keyboardType = KeyboardType.Phone
                    )
                    AppTextField(
                        value = state.customerAddress,
                        onValueChange = onCustomerAddress,
                        label = "Адрес объекта"
                    )
                    AppTextField(
                        value = state.customerFloor,
                        onValueChange = onCustomerFloor,
                        label = "Этаж / квартира / офис"
                    )
                }
            }
        }
    }
}

/** Переключатель организаций МКУ. */
@Composable
private fun MkuOrganizationSelector(
    selected: MkuOrganization?,
    onSelect: (MkuOrganization) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        MkuOrganization.entries.forEach { org ->
            val isSelected = org == selected
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickableCompat { onSelect(org) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Text(
                    text = org.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

private fun Modifier.clickableCompat(onClick: () -> Unit): Modifier = this.clickable { onClick() }
