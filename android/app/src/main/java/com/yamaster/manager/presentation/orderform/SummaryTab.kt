package com.yamaster.manager.presentation.orderform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yamaster.manager.shared.util.Formatters
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.presentation.components.AppCard
import com.yamaster.manager.presentation.components.AppDropdown
import com.yamaster.manager.presentation.components.AppTextField
import com.yamaster.manager.presentation.components.DangerButton
import com.yamaster.manager.presentation.components.InfoRow
import com.yamaster.manager.presentation.components.SectionTitle
import com.yamaster.manager.presentation.components.StatusChip
import com.yamaster.manager.presentation.theme.AppIcons

/** Вкладка 3 — «Итог». */
@Composable
fun SummaryTab(
    state: OrderFormUiState,
    profiles: List<CompanyProfile>,
    onStatusChange: (OrderStatus) -> Unit,
    onNotes: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = profiles.firstOrNull { it.id == state.profileId }
    val validItems = state.items.filter { it.isValid }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Ошибки валидации
        if (state.errors.isNotEmpty()) {
            AppCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(AppIcons.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        state.errors.forEach { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // ---------- Статус и номер счёта ----------
        AppCard {
            SectionTitle(text = "Статус заявки", icon = AppIcons.Receipt)
            AppDropdown(
                items = OrderStatus.entries,
                selected = state.status,
                onSelect = onStatusChange,
                itemLabel = { it.title },
                label = "Статус",
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusChip(state.status)
                if (state.status == OrderStatus.DONE) {
                    Text(
                        text = "Счёт № ${state.invoiceNumber ?: state.nextInvoiceNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ---------- Исполнитель ----------
        AppCard {
            SectionTitle(text = "Исполнитель", icon = AppIcons.Business)
            InfoRow("Организация", profile?.displayName ?: "—")
            if (!profile?.inn.isNullOrBlank()) InfoRow("ИНН / КПП", listOfNotNull(profile?.inn, profile?.kpp?.takeIf { it.isNotBlank() }).joinToString(" / "))
            if (!profile?.checkingAccount.isNullOrBlank()) InfoRow("Р/С", profile?.checkingAccount ?: "")
            if (!profile?.bik.isNullOrBlank()) InfoRow("БИК", profile?.bik ?: "")
            if (!profile?.phone.isNullOrBlank()) InfoRow("Телефон", profile?.phone ?: "")
        }

        // ---------- Заказчик ----------
        AppCard {
            SectionTitle(text = "Заказчик", icon = Icons.Default.Person)
            InfoRow("Заказчик", state.customerName.ifBlank { "—" })
            if (state.isMkuCustomer) {
                InfoRow("Организация", state.mkuOrganization?.title ?: "—")
                val obj = state.mkuObjects.firstOrNull { it.id == state.mkuObjectId }
                InfoRow("Объект", obj?.name ?: "—")
                InfoRow("Адрес", obj?.address ?: state.customerAddress)
            } else {
                InfoRow("Телефон", state.customerPhone.ifBlank { "—" })
                InfoRow("Адрес", state.customerAddress.ifBlank { "—" })
                if (state.customerFloor.isNotBlank()) InfoRow("Этаж/кв.", state.customerFloor)
            }
            InfoRow("Назначение платежа", state.paymentPurpose)
        }

        // ---------- Перечень работ ----------
        AppCard {
            SectionTitle(text = "Работы", icon = AppIcons.Description)
            validItems.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${index + 1}. ${item.name}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${Formatters.quantity(item.quantity)} ${item.unit} × ${Formatters.moneyShort(item.price)}" +
                                if (item.photos.isNotEmpty()) " · фото: ${item.photos.size}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.moneyShort(item.sum),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (index < validItems.lastIndex) HorizontalDivider()
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.AttachMoney, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Итого",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Text(
                    text = Formatters.money(state.total),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // ---------- Примечание ----------
        AppCard {
            AppTextField(
                value = state.notes,
                onValueChange = onNotes,
                label = "Примечание к заявке",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.orderId != null) {
            DangerButton(
                text = "Удалить заявку",
                onClick = onDelete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
