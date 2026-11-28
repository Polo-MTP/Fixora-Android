package com.fixora.app.feature.income.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.income.domain.IncomeFilters
import com.fixora.app.feature.income.domain.IncomePage
import com.fixora.app.feature.income.domain.IncomeRules
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import java.time.LocalDate
import javax.inject.Singleton

/** Registro de ingresos (ANDROID-34, API-46). Interfaz para probar sin red. */
interface IncomeRepository {
    /** [today] es para calcular el periodo; la API lo interpreta en la zona de la sucursal. */
    suspend fun income(filters: IncomeFilters, today: LocalDate, page: Int): ApiResult<IncomePage>
}

class RemoteIncomeRepository(
    private val api: IncomeApi,
    private val json: Json,
) : IncomeRepository {

    override suspend fun income(filters: IncomeFilters, today: LocalDate, page: Int) = safeApiCall(json) {
        val range = IncomeRules.range(filters.period, today)
        api.income(
            from = range?.first?.toString(),
            to = range?.second?.toString(),
            branchId = filters.branchId,
            commissionStatus = filters.settlement.apiValue,
            page = page,
            limit = PAGE_SIZE,
        ).toDomain()
    }

    companion object {
        const val PAGE_SIZE = 20
    }
}

@Module
@InstallIn(SingletonComponent::class)
object IncomeModule {
    @Provides
    @Singleton
    fun provideIncomeApi(retrofit: Retrofit): IncomeApi = retrofit.create()

    @Provides
    fun provideIncomeRepository(api: IncomeApi, json: Json): IncomeRepository = RemoteIncomeRepository(api, json)
}
