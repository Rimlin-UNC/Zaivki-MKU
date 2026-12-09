package com.yamaster.manager.data.local

import androidx.room.TypeConverter
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.ProfileType

/** Конвертеры enum ⇄ String для Room. */
class Converters {

    @TypeConverter
    fun fromStatus(value: String?): OrderStatus = OrderStatus.fromKey(value)

    @TypeConverter
    fun toStatus(status: OrderStatus): String = status.key

    @TypeConverter
    fun fromProfileType(value: String?): ProfileType = ProfileType.fromKey(value)

    @TypeConverter
    fun toProfileType(type: ProfileType): String = type.key

    @TypeConverter
    fun fromMku(value: String?): MkuOrganization? = MkuOrganization.fromKey(value)

    @TypeConverter
    fun toMku(org: MkuOrganization?): String? = org?.key

    @TypeConverter
    fun fromBinding(value: String?): MkuBinding = MkuBinding.fromKey(value)

    @TypeConverter
    fun toBinding(binding: MkuBinding): String = binding.key
}
