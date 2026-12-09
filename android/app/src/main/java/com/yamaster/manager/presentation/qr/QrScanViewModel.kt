package com.yamaster.manager.presentation.qr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yamaster.manager.domain.repository.OrderRepository
import com.yamaster.manager.presentation.navigation.DeepLinks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QrScanViewModel @Inject constructor(
    private val orderRepository: OrderRepository
) : ViewModel() {

    /**
     * Разбирает содержимое QR-кода и ищет заявку:
     *  • yamaster://order/<id>
     *  • yamaster://invoice/<номер>
     *  • просто номер счёта
     */
    fun resolve(raw: String, onFound: (String) -> Unit, onUnknown: (String) -> Unit) {
        viewModelScope.launch {
            val value = raw.trim()
            val orderId = when {
                value.startsWith(DeepLinks.ORDER_PREFIX) ->
                    value.removePrefix(DeepLinks.ORDER_PREFIX).takeIf { it != "new" }

                value.startsWith(DeepLinks.INVOICE_PREFIX) ->
                    orderRepository.getByInvoiceNumber(value.removePrefix(DeepLinks.INVOICE_PREFIX))?.id

                else -> null
            } ?: orderRepository.getByInvoiceNumber(value)?.id
                ?: orderRepository.getById(value)?.id

            if (orderId != null) onFound(orderId) else onUnknown(value)
        }
    }
}
