package com.fixora.app.feature.employees.data

import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.network.DataResponse
import com.fixora.app.core.network.safeApiCall
import com.fixora.app.feature.employees.domain.BranchOption
import com.fixora.app.feature.employees.domain.Employee
import com.fixora.app.feature.employees.domain.EmployeeDraft
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.create
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import javax.inject.Singleton

/** Empleados de las sucursales (API-19 y API-59). */
interface EmployeesApi {
    @GET("branches/mine")
    suspend fun myBranches(): DataResponse<List<BranchOptionDto>>

    @GET("branches/{id}/employees")
    suspend fun employees(@Path("id") branchId: String): DataResponse<List<EmployeeDto>>

    @POST("branches/{id}/employees")
    suspend fun create(@Path("id") branchId: String, @Body body: CreateEmployeeBody): DataResponse<EmployeeDto>

    @DELETE("branches/{id}/employees/{employeeId}")
    suspend fun deactivate(@Path("id") branchId: String, @Path("employeeId") employeeId: String)

    @PATCH("branches/{id}/employees/{employeeId}")
    suspend fun move(@Path("id") branchId: String, @Path("employeeId") employeeId: String, @Body body: MoveEmployeeBody)
}

@Serializable
data class BranchOptionDto(
    val id: String,
    val name: String = "",
    @SerialName("can_add_employees") val canAddEmployees: Boolean = true,
)

@Serializable
data class EmployeeDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("branch_id") val branchId: String,
    val email: String = "",
    val name: String = "",
    @SerialName("lastname_p") val lastnameP: String = "",
    val role: String = "",
) {
    fun toDomain() = Employee(id, userId, branchId, email, name.trim(), lastnameP.trim(), role.trim().lowercase())
}

@Serializable
data class CreateEmployeeBody(
    val email: String,
    val password: String,
    val name: String,
    @SerialName("lastname_p") val lastnameP: String,
    @SerialName("lastname_m") val lastnameM: String? = null,
    val phone: String? = null,
    val role: String,
)

@Serializable
data class MoveEmployeeBody(@SerialName("branch_id") val branchId: String)

internal fun EmployeeDraft.toBody() = CreateEmployeeBody(
    email = email.trim().lowercase(),
    password = password,
    name = name.trim(),
    lastnameP = lastnameP.trim(),
    lastnameM = lastnameM.trim().takeIf { it.isNotEmpty() },
    phone = phone.trim().takeIf { it.isNotEmpty() },
    role = role,
)

interface EmployeesRepository {
    suspend fun myBranches(): ApiResult<List<BranchOption>>
    suspend fun employees(branchId: String): ApiResult<List<Employee>>
    suspend fun create(branchId: String, draft: EmployeeDraft): ApiResult<Employee>
    suspend fun deactivate(branchId: String, employeeId: String): ApiResult<Unit>
    suspend fun move(branchId: String, employeeId: String, toBranchId: String): ApiResult<Unit>
}

class RemoteEmployeesRepository(private val api: EmployeesApi, private val json: Json) : EmployeesRepository {
    override suspend fun myBranches() = safeApiCall(json) { api.myBranches().data.map { BranchOption(it.id, it.name, it.canAddEmployees) } }

    override suspend fun employees(branchId: String) = safeApiCall(json) { api.employees(branchId).data.map { it.toDomain() } }

    override suspend fun create(branchId: String, draft: EmployeeDraft) = safeApiCall(json) {
        api.create(branchId, draft.toBody()).data.toDomain()
    }

    override suspend fun deactivate(branchId: String, employeeId: String) = safeApiCall(json) { api.deactivate(branchId, employeeId) }

    override suspend fun move(branchId: String, employeeId: String, toBranchId: String) = safeApiCall(json) {
        api.move(branchId, employeeId, MoveEmployeeBody(toBranchId))
    }
}

@Module
@InstallIn(SingletonComponent::class)
object EmployeesModule {
    @Provides
    @Singleton
    fun provideEmployeesApi(retrofit: Retrofit): EmployeesApi = retrofit.create()

    @Provides
    fun provideEmployeesRepository(api: EmployeesApi, json: Json): EmployeesRepository = RemoteEmployeesRepository(api, json)
}
