package com.fixora.app.feature.requestform.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.requestform.domain.AvailabilityDay
import com.fixora.app.feature.requestform.domain.RequestDraft
import com.fixora.app.feature.requestform.domain.ScheduleAvailability
import com.fixora.app.feature.requestform.domain.TimeSlot
import com.fixora.app.feature.servicerequest.domain.parseApiInstant
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.create
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Singleton

/** Interfaz para probar el formulario sin red. */
interface RequestFormRepository {
    /** Sube las fotos (JPEG) y regresa sus llaves. */
    suspend fun uploadPhotos(photos: List<ByteArray>): ApiResult<List<String>>

    /** Los próximos [days] días con sus horarios libres (API-80). */
    suspend fun availability(branchId: String, categoryId: String, days: Int): ApiResult<ScheduleAvailability>

    /** Regresa el id de la solicitud creada. */
    suspend fun create(draft: RequestDraft): ApiResult<String>
}

class RemoteRequestFormRepository(
    private val api: RequestFormApi,
    private val json: Json,
) : RequestFormRepository {

    override suspend fun uploadPhotos(photos: List<ByteArray>): ApiResult<List<String>> {
        val keys = mutableListOf<String>()
        for ((index, photo) in photos.withIndex()) {
            val part = MultipartBody.Part.createFormData("file", "solicitud-${index + 1}.jpg", photo.toRequestBody(JPEG))
            when (val upload = safeApiCall(json) { api.uploadFile(PHOTOS, part) }) {
                is ApiResult.Success -> keys += upload.data.data.fileKey
                is ApiResult.Failure -> return upload
            }
        }
        return ApiResult.Success(keys)
    }

    override suspend fun availability(branchId: String, categoryId: String, days: Int) = safeApiCall(json) {
        val data = api.availabilityDays(branchId, categoryId, days).data
        val zone = runCatching { ZoneId.of(data.timezone) }.getOrDefault(ZoneId.systemDefault())
        ScheduleAvailability(
            zone = zone,
            days = data.days.mapNotNull { day ->
                val date = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
                val slots = day.slots.mapNotNull { slot ->
                    val start = parseApiInstant(slot.startsAt) ?: return@mapNotNull null
                    val end = parseApiInstant(slot.endsAt) ?: return@mapNotNull null
                    TimeSlot(start, end)
                }
                AvailabilityDay(date, day.open, slots)
            },
        )
    }

    override suspend fun create(draft: RequestDraft) = safeApiCall(json) {
        val body = CreateRequestBody(
            clientUuid = draft.clientUuid,
            branchId = draft.branchId,
            categoryId = draft.categoryId,
            description = draft.description,
            addressId = draft.savedAddressId,
            address = draft.currentAddress?.takeIf { draft.savedAddressId == null }?.let {
                NewAddressDto(
                    street = it.street,
                    numExt = it.number.ifBlank { "S/N" },
                    colony = it.colony,
                    municipality = it.municipality,
                    state = it.state,
                    postalCode = it.postalCode,
                    latitude = it.position.latitude,
                    longitude = it.position.longitude,
                )
            },
            attachmentKeys = draft.photoKeys.takeIf { it.isNotEmpty() },
            scheduledAt = draft.scheduledAt?.toString(),
        )
        api.create(body).data.id
    }

    private companion object {
        val JPEG = "image/jpeg".toMediaType()
        val PHOTOS = "photos".toRequestBody("text/plain".toMediaType())
    }
}

@Module
@InstallIn(SingletonComponent::class)
object RequestFormModule {
    @Provides
    @Singleton
    fun provideRequestFormApi(retrofit: Retrofit): RequestFormApi = retrofit.create()

    @Provides
    @Singleton
    fun provideRequestFormRepository(api: RequestFormApi, json: Json): RequestFormRepository = RemoteRequestFormRepository(api, json)
}
