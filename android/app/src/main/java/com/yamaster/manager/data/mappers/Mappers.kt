package com.yamaster.manager.data.mappers

import com.yamaster.manager.data.local.dao.OrderWithRelations
import com.yamaster.manager.data.local.dao.WorkItemWithPhotos
import com.yamaster.manager.data.local.entities.OrderEntity
import com.yamaster.manager.data.local.entities.ProfileEntity
import com.yamaster.manager.data.local.entities.ServiceEntity
import com.yamaster.manager.data.local.entities.WorkItemEntity
import com.yamaster.manager.data.local.entities.WorkPhotoEntity
import com.yamaster.manager.domain.model.CompanyProfile
import com.yamaster.manager.domain.model.MkuBinding
import com.yamaster.manager.domain.model.MkuOrganization
import com.yamaster.manager.domain.model.Order
import com.yamaster.manager.domain.model.OrderStatus
import com.yamaster.manager.domain.model.ProfileType
import com.yamaster.manager.domain.model.ServiceItem
import com.yamaster.manager.domain.model.WorkItem
import com.yamaster.manager.domain.model.WorkPhoto

// ---------- Заявки ----------

fun OrderWithRelations.toDomain(): Order {
    val items = items
        .sortedBy { it.work.position }
        .map { it.toDomain() }
    return Order(
        id = order.id,
        customerName = order.customerName,
        customerPhone = order.customerPhone,
        customerAddress = order.customerAddress,
        customerFloor = order.customerFloor,
        notes = order.notes,
        status = OrderStatus.fromKey(order.status),
        items = items,
        photos = photos.map { it.toDomain() },
        mkuOrganization = MkuOrganization.fromKey(order.mkuOrganization),
        mkuObjectId = order.mkuObjectId,
        paymentPurpose = order.paymentPurpose,
        profileId = order.profileId,
        invoiceNumber = order.invoiceNumber,
        invoiceDate = order.invoiceDate,
        createdAt = order.createdAt,
        updatedAt = order.updatedAt
    )
}

fun WorkItemWithPhotos.toDomain(): WorkItem = WorkItem(
    id = work.id,
    orderId = work.orderId,
    name = work.name,
    unit = work.unit,
    quantity = work.quantity,
    price = work.price,
    position = work.position,
    photos = photos.sortedBy { it.createdAt }.map { it.toDomain() }
)

fun WorkPhotoEntity.toDomain(): WorkPhoto = WorkPhoto(
    id = id, workItemId = workItemId, orderId = orderId, path = path, createdAt = createdAt
)

fun Order.toEntity(): OrderEntity = OrderEntity(
    id = id,
    customerName = customerName,
    customerPhone = customerPhone,
    customerAddress = customerAddress,
    customerFloor = customerFloor,
    notes = notes,
    status = status.key,
    mkuOrganization = mkuOrganization?.key,
    mkuObjectId = mkuObjectId,
    paymentPurpose = paymentPurpose,
    profileId = profileId,
    invoiceNumber = invoiceNumber,
    invoiceDate = invoiceDate,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WorkItem.toEntity(orderId: String, position: Int): WorkItemEntity = WorkItemEntity(
    id = id,
    orderId = orderId,
    name = name.trim(),
    unit = unit,
    quantity = quantity,
    price = price,
    position = position
)

fun WorkPhoto.toEntity(orderId: String): WorkPhotoEntity = WorkPhotoEntity(
    id = id,
    workItemId = workItemId,
    orderId = orderId,
    path = path,
    createdAt = createdAt
)

// ---------- Каталог ----------

fun ServiceEntity.toDomain(): ServiceItem = ServiceItem(
    id = id, name = name, unit = unit, price = price,
    category = category, binding = MkuBinding.fromKey(binding)
)

fun ServiceItem.toEntity(): ServiceEntity = ServiceEntity(
    id = id.ifBlank { java.util.UUID.randomUUID().toString() },
    name = name.trim(),
    unit = unit,
    price = price,
    category = category,
    binding = binding.key
)

// ---------- Профили ----------

fun ProfileEntity.toDomain(): CompanyProfile = CompanyProfile(
    id = id,
    type = ProfileType.fromKey(type),
    companyName = companyName,
    fullCompanyName = fullCompanyName,
    inn = inn,
    kpp = kpp,
    ogrn = ogrn,
    ogrnip = ogrnip,
    legalAddress = legalAddress,
    postalAddress = postalAddress,
    bankName = bankName,
    bankAddress = bankAddress,
    bik = bik,
    correspondentAccount = correspondentAccount,
    checkingAccount = checkingAccount,
    phone = phone,
    email = email,
    taxSystem = taxSystem,
    address = address,
    paymentPurpose = paymentPurpose,
    isActive = isActive
)

fun CompanyProfile.toEntity(): ProfileEntity = ProfileEntity(
    id = id.ifBlank { java.util.UUID.randomUUID().toString() },
    type = type.key,
    companyName = companyName.trim(),
    fullCompanyName = fullCompanyName.trim(),
    inn = inn.trim(),
    kpp = kpp.trim(),
    ogrn = ogrn.trim(),
    ogrnip = ogrnip.trim(),
    legalAddress = legalAddress.trim(),
    postalAddress = postalAddress.trim(),
    bankName = bankName.trim(),
    bankAddress = bankAddress.trim(),
    bik = bik.trim(),
    correspondentAccount = correspondentAccount.trim(),
    checkingAccount = checkingAccount.trim(),
    phone = phone.trim(),
    email = email.trim(),
    taxSystem = taxSystem.trim(),
    address = address.trim(),
    paymentPurpose = paymentPurpose.trim(),
    isActive = isActive
)
