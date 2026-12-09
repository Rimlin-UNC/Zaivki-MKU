package com.yamaster.manager.domain.model

/**
 * Доменные модели приложения.
 * Ничего не знают ни о Room, ни о Compose — чистый Kotlin.
 */

/** Режим оформления темы (хранится в настройках). */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Статус заявки (совпадает с веб-версией: new / in_progress / done / cancelled). */
enum class OrderStatus(val key: String, val title: String) {
    NEW("new", "Новая"),
    IN_PROGRESS("in_progress", "В работе"),
    DONE("done", "Выполнена"),
    CANCELLED("cancelled", "Отменена");

    companion object {
        fun fromKey(key: String?): OrderStatus =
            entries.firstOrNull { it.key == key } ?: NEW
    }
}

/** Организация-заказчик МКУ. */
enum class MkuOrganization(val key: String, val title: String) {
    US("us", "МКУ «УС»"),
    UZNT("uznt", "МКУ «УЗНТ»");

    companion object {
        fun fromKey(key: String?): MkuOrganization? = entries.firstOrNull { it.key == key }
    }
}

/** Объект МКУ (справочник зашит в assets/mku_objects.json). */
data class MkuObject(
    val id: String,
    val name: String,
    val fullName: String,
    val address: String,
    val phone: String,
    val organization: MkuOrganization
)

/** Тип профиля исполнителя. */
enum class ProfileType(val key: String, val title: String) {
    OOO("ooo", "ООО"),
    IP("ip", "ИП"),
    SELF_EMPLOYED("self_employed", "Самозанятый"),
    FL("fl", "Физ. лицо");

    companion object {
        fun fromKey(key: String?): ProfileType = entries.firstOrNull { it.key == key } ?: OOO
    }
}

/** Привязка услуги к МКУ (для фильтра каталога). */
enum class MkuBinding(val key: String, val title: String) {
    COMMON("common", "Общие"),
    US("us", "УС"),
    UZNT("uznt", "УЗНТ");

    companion object {
        fun fromKey(key: String?): MkuBinding = entries.firstOrNull { it.key == key } ?: COMMON
    }
}

/** Позиция работы внутри заявки. */
data class WorkItem(
    val id: String,
    val orderId: String = "",
    val name: String = "",
    val unit: String = "шт.",
    val quantity: Double = 1.0,
    val price: Double = 0.0,
    val position: Int = 0,
    val photos: List<WorkPhoto> = emptyList()
) {
    /** Сумма по позиции: количество × цена. */
    val sum: Double
        get() = quantity * price

    /** Заполнена ли позиция (пустые позиции не сохраняются). */
    val isValid: Boolean
        get() = name.isNotBlank()
}

/** Фотография, закреплённая за позицией работы. */
data class WorkPhoto(
    val id: String,
    val workItemId: String,
    val orderId: String = "",
    val path: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** Заявка (заказ-наряд). */
data class Order(
    val id: String,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val customerFloor: String = "",
    val notes: String = "",
    val status: OrderStatus = OrderStatus.NEW,
    val items: List<WorkItem> = emptyList(),
    val photos: List<WorkPhoto> = emptyList(),
    val mkuOrganization: MkuOrganization? = null,
    val mkuObjectId: String? = null,
    val paymentPurpose: String = "Возврат займа",
    val profileId: String? = null,
    val invoiceNumber: String? = null,
    val invoiceDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /** Общая сумма заявки. */
    val total: Double
        get() = items.sumOf { it.sum }

    /** Количество позиций. */
    val itemsCount: Int
        get() = items.count { it.isValid }

    /** Количество фотографий по заявке. */
    val photosCount: Int
        get() = photos.size + items.sumOf { it.photos.size }

    /** Короткий номер для списка: № счёта либо первые символы id. */
    val displayNumber: String
        get() = invoiceNumber ?: id.take(8).uppercase()
}

/** Услуга каталога. */
data class ServiceItem(
    val id: String = "",
    val name: String = "",
    val unit: String = "шт.",
    val price: Double = 0.0,
    val category: String = "Разное",
    val binding: MkuBinding = MkuBinding.COMMON
)

/** Профиль компании-исполнителя (реквизиты для счёта). */
data class CompanyProfile(
    val id: String = "",
    val type: ProfileType = ProfileType.OOO,
    val companyName: String = "",
    val fullCompanyName: String = "",
    val inn: String = "",
    val kpp: String = "",
    val ogrn: String = "",
    val ogrnip: String = "",
    val legalAddress: String = "",
    val postalAddress: String = "",
    val bankName: String = "",
    val bankAddress: String = "",
    val bik: String = "",
    val correspondentAccount: String = "",
    val checkingAccount: String = "",
    val phone: String = "",
    val email: String = "",
    val taxSystem: String = "",
    val address: String = "",
    val paymentPurpose: String = "Возврат займа",
    val isActive: Boolean = false
) {
    /** Короткое название для списка профилей. */
    val displayName: String
        get() = companyName.ifBlank { fullCompanyName }.ifBlank { "Без названия" }
}

/** Пользовательские настройки приложения. */
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val currencySymbol: String = "₽",
    val datePattern: String = "dd.MM.yyyy",
    val hapticEnabled: Boolean = true,
    val biometricEnabled: Boolean = false,
    val remindersEnabled: Boolean = true,
    val lastBackupAt: Long? = null
)
