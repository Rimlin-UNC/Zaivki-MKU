package com.yamaster.manager.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.yamaster.manager.domain.model.MkuObject
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.repository.MkuRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Справочник объектов МКУ — статичные данные из assets/mku_objects.json
 * (8 объектов МКУ «УС» и 3 объекта МКУ «УЗНТ»).
 */
@Singleton
class MkuRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gson: Gson
) : MkuRepository {

    private val mutex = Mutex()
    private var cache: List<MkuObject>? = null

    override suspend fun objects(org: MkuOrganization?): List<MkuObject> {
        val all = load()
        return if (org == null) all else all.filter { it.organization == org }
    }

    override suspend fun findById(id: String): MkuObject? = load().firstOrNull { it.id == id }

    private suspend fun load(): List<MkuObject> = withContext(Dispatchers.IO) {
        cache?.let { return@withContext it }
        mutex.withLock {
            cache?.let { return@withContext it }
            val json = context.assets.open("mku_objects.json").bufferedReader().use { it.readText() }
            val type = object : TypeToken<List<MkuObjectRaw>>() {}.type
            val raw: List<MkuObjectRaw> = gson.fromJson(json, type)
            raw.mapNotNull { it.toDomain() }.also { cache = it }
        }
    }

    /** Сырой формат JSON, чтобы не зависеть от имён полей в доменной модели. */
    private data class MkuObjectRaw(
        val id: String?,
        val name: String?,
        val fullName: String?,
        val address: String?,
        val phone: String?,
        val organization: String?
    ) {
        fun toDomain(): MkuObject? {
            val org = MkuOrganization.fromKey(organization) ?: return null
            val objectId = id ?: return null
            return MkuObject(
                id = objectId,
                name = name.orEmpty(),
                fullName = fullName.orEmpty(),
                address = address.orEmpty(),
                phone = phone.orEmpty(),
                organization = org
            )
        }
    }
}
