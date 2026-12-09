package com.yamaster.manager.data.seed

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.yamaster.manager.data.local.dao.ProfileDao
import com.yamaster.manager.data.local.dao.ServiceDao
import com.yamaster.manager.data.local.entities.ProfileEntity
import com.yamaster.manager.data.local.entities.ServiceEntity
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.ProfileType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Первичное наполнение базы:
 *  • каталог услуг (144 позиции из веб-версии, файл assets/services.json);
 *  • профиль по умолчанию — реквизиты ООО «Ямастер».
 *
 * Вызывается один раз при первом запуске.
 */
@Singleton
class DatabaseSeeder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val serviceDao: ServiceDao,
    private val profileDao: ProfileDao,
    private val gson: Gson
) {

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        runCatching {
            if (serviceDao.count() == 0) {
                val services = readServices()
                if (services.isNotEmpty()) serviceDao.upsertAll(services)
            }
            if (profileDao.count() == 0) {
                profileDao.upsert(defaultProfile())
            }
        }
    }

    /** Каталог по умолчанию из assets. */
    suspend fun defaultServices(): List<ServiceEntity> = withContext(Dispatchers.IO) { readServices() }

    private fun readServices(): List<ServiceEntity> {
        val json = context.assets.open(FILE_SERVICES).bufferedReader().use { it.readText() }
        val type = object : TypeToken<List<ServiceRaw>>() {}.type
        val raw: List<ServiceRaw> = gson.fromJson(json, type)
        return raw.map { it.toEntity() }
    }

    /** Профиль по умолчанию (реквизиты из веб-версии). */
    fun defaultProfile(): ProfileEntity = ProfileEntity(
        id = "default-ooo",
        type = ProfileType.OOO.key,
        companyName = "ООО «Ямастер»",
        fullCompanyName = "Общество с ограниченной ответственностью «Ямастер»",
        inn = "4712030034",
        kpp = "471201001",
        ogrn = "1204700012483",
        ogrnip = "",
        legalAddress = "188760, г. Приозерск, ул. Гастелло, д. 4",
        postalAddress = "188760, г. Приозерск, ул. Гастелло, д. 4",
        bankName = "ООО «Банк Точка»",
        bankAddress = "109044, Российская Федерация, г. Москва",
        bik = "044525104",
        correspondentAccount = "30101810745374525104",
        checkingAccount = "40702810210500002601",
        phone = "+7 (812) 988-80-80",
        email = "info@ymaster.ru",
        taxSystem = "Упрощённая система налогообложения (УСН)",
        address = "188760, г. Приозерск, ул. Гастелло, д. 4",
        paymentPurpose = "Возврат займа",
        isActive = true
    )

    private data class ServiceRaw(
        val name: String?,
        val unit: String?,
        val price: Double?,
        val category: String?,
        val mku: String?
    ) {
        fun toEntity() = ServiceEntity(
            id = UUID.randomUUID().toString(),
            name = name.orEmpty(),
            unit = unit ?: "шт.",
            price = price ?: 0.0,
            category = category ?: "Разное",
            binding = MkuBinding.fromKey(mku).key
        )
    }

    private companion object {
        const val FILE_SERVICES = "services.json"
    }
}
