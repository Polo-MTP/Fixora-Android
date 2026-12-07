package com.fixora.app.feature.agenda.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.agenda.domain.Agenda
import com.fixora.app.feature.agenda.domain.BlockDraft
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Singleton

/** Agenda del proveedor (ANDROID-33, API-45). Interfaz para probar sin red. */
interface AgendaRepository {
    suspend fun agenda(from: LocalDate, days: Int): ApiResult<Agenda>

    /** [zone] es la de la sucursal: el técnico escribe las horas como las ve en la agenda. */
    suspend fun createBlock(draft: BlockDraft, zone: ZoneId): ApiResult<Unit>

    suspend fun updateBlock(id: String, draft: BlockDraft, zone: ZoneId): ApiResult<Unit>

    suspend fun deleteBlock(id: String): ApiResult<Unit>
}

class RemoteAgendaRepository(
    private val api: AgendaApi,
    private val json: Json,
) : AgendaRepository {

    override suspend fun agenda(from: LocalDate, days: Int) = safeApiCall(json) {
        api.agenda(from.toString(), days).data.toDomain()
    }

    override suspend fun createBlock(draft: BlockDraft, zone: ZoneId) = safeApiCall(json) {
        api.createBlock(draft.toBody(zone))
        Unit
    }

    override suspend fun updateBlock(id: String, draft: BlockDraft, zone: ZoneId) = safeApiCall(json) {
        api.updateBlock(id, draft.toBody(zone))
        Unit
    }

    override suspend fun deleteBlock(id: String) = safeApiCall(json) { api.deleteBlock(id) }
}

/** La API guarda en UTC; se manda el instante exacto que corresponde a la hora de la sucursal. */
internal fun BlockDraft.toBody(zone: ZoneId) = BlockBody(
    startsAt = start.atZone(zone).toInstant().toString(),
    endsAt = end.atZone(zone).toInstant().toString(),
    note = note.trim().replace(Regex("\\s+"), " "),
)

@Module
@InstallIn(SingletonComponent::class)
object AgendaModule {
    @Provides
    @Singleton
    fun provideAgendaApi(retrofit: Retrofit): AgendaApi = retrofit.create()

    @Provides
    fun provideAgendaRepository(api: AgendaApi, json: Json): AgendaRepository = RemoteAgendaRepository(api, json)
}
