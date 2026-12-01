package com.fixora.app.feature.employees.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.session.SessionRepository
import com.fixora.app.feature.employees.data.EmployeesRepository
import com.fixora.app.feature.employees.domain.BranchOption
import com.fixora.app.feature.employees.domain.DraftField
import com.fixora.app.feature.employees.domain.Employee
import com.fixora.app.feature.employees.domain.EmployeeDraft
import com.fixora.app.feature.employees.domain.EmployeeManager
import com.fixora.app.feature.employees.domain.EmployeeRules
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Quién tiene la sesión, para saber qué puede hacer con cada empleado. Interfaz para probar. */
fun interface EmployeeManagerSource {
    suspend fun manager(): EmployeeManager?
}

@Module
@InstallIn(SingletonComponent::class)
object EmployeeManagerModule {
    @Provides
    fun provideEmployeeManagerSource(session: SessionRepository) = EmployeeManagerSource {
        session.session.first()?.let { EmployeeManager(it.userId, it.role.trim().lowercase()) }
    }
}

/** La hoja para dar de alta: lo escrito, qué campos están mal y si se está mandando. */
data class AddEmployeeState(
    val problems: Set<DraftField> = emptySet(),
    val isSaving: Boolean = false,
    val error: ApiError? = null,
)

data class EmployeesUiState(
    val isLoading: Boolean = true,
    val error: ApiError? = null,
    val manager: EmployeeManager? = null,
    val branches: List<BranchOption> = emptyList(),
    val selectedBranchId: String? = null,
    val employees: List<Employee> = emptyList(),
    val isLoadingEmployees: Boolean = false,
    val employeesError: ApiError? = null,
    val adding: AddEmployeeState? = null,
    val confirmDeactivate: Employee? = null,
    val moving: Employee? = null,
    val isWorking: Boolean = false,
    val actionError: ApiError? = null,
    /** Lo que acaba de pasar, para avisarlo arriba de la lista. */
    val notice: EmployeeNotice? = null,
) {
    val selectedBranch: BranchOption? get() = branches.firstOrNull { it.id == selectedBranchId }

    /** El independiente atiende él mismo: no da de alta empleados (ANDROID-51). */
    val canAdd: Boolean get() = selectedBranch?.canAddEmployees == true
}

sealed interface EmployeeNotice {
    data class Added(val name: String) : EmployeeNotice
    data class Removed(val name: String) : EmployeeNotice
    data class Moved(val name: String, val branch: String) : EmployeeNotice
}

/**
 * Gestión de empleados (ANDROID-35, API-59): el dueño y el gerente ven los empleados de su
 * sucursal, dan de alta y de baja; el dueño además los cambia entre sus sucursales.
 */
@HiltViewModel
class EmployeesViewModel @Inject constructor(
    private val repository: EmployeesRepository,
    private val managerSource: EmployeeManagerSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmployeesUiState())
    val uiState: StateFlow<EmployeesUiState> = _uiState.asStateFlow()

    private var employeesJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    private fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val manager = managerSource.manager()
            when (val result = repository.myBranches()) {
                is ApiResult.Success -> {
                    val branches = result.data
                    val selected = _uiState.value.selectedBranchId?.takeIf { id -> branches.any { it.id == id } } ?: branches.firstOrNull()?.id
                    _uiState.update { it.copy(isLoading = false, manager = manager, branches = branches, selectedBranchId = selected) }
                    selected?.let(::loadEmployees)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoading = false, manager = manager, error = result.error) }
            }
        }
    }

    fun selectBranch(branchId: String) {
        if (branchId == _uiState.value.selectedBranchId) return
        _uiState.update { it.copy(selectedBranchId = branchId, employees = emptyList(), notice = null, actionError = null) }
        loadEmployees(branchId)
    }

    /** Al volver a la pantalla o después de un cambio. */
    fun refresh() {
        _uiState.value.selectedBranchId?.let(::loadEmployees)
    }

    private fun loadEmployees(branchId: String) {
        employeesJob?.cancel()
        _uiState.update { it.copy(isLoadingEmployees = true, employeesError = null) }
        employeesJob = viewModelScope.launch {
            when (val result = repository.employees(branchId)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoadingEmployees = false, employees = result.data) }
                is ApiResult.Failure -> _uiState.update { it.copy(isLoadingEmployees = false, employeesError = result.error) }
            }
        }
    }

    // --- Alta --------------------------------------------------------------------------------

    fun startAdd() {
        if (!_uiState.value.canAdd) return
        _uiState.update { it.copy(adding = AddEmployeeState(), notice = null) }
    }

    fun dismissAdd() {
        if (_uiState.value.adding?.isSaving == true) return
        _uiState.update { it.copy(adding = null) }
    }

    fun add(draft: EmployeeDraft) {
        val state = _uiState.value
        val adding = state.adding ?: return
        val branchId = state.selectedBranchId ?: return
        if (adding.isSaving) return
        val problems = EmployeeRules.problems(draft)
        val allowedRole = draft.role in (state.manager?.creatableRoles ?: emptyList())
        if (problems.isNotEmpty() || !allowedRole) {
            _uiState.update { it.copy(adding = adding.copy(problems = problems, error = null)) }
            return
        }
        _uiState.update { it.copy(adding = adding.copy(problems = emptySet(), isSaving = true, error = null)) }
        viewModelScope.launch {
            when (val result = repository.create(branchId, draft)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(adding = null, notice = EmployeeNotice.Added(result.data.fullName)) }
                    loadEmployees(branchId)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(adding = it.adding?.copy(isSaving = false, error = result.error)) }
            }
        }
    }

    // --- Baja --------------------------------------------------------------------------------

    fun askDeactivate(employee: Employee) = _uiState.update { it.copy(confirmDeactivate = employee, actionError = null, notice = null) }

    fun cancelDeactivate() {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(confirmDeactivate = null, actionError = null) }
    }

    fun confirmDeactivate() {
        val state = _uiState.value
        val employee = state.confirmDeactivate ?: return
        val branchId = state.selectedBranchId ?: return
        if (state.isWorking) return
        _uiState.update { it.copy(isWorking = true, actionError = null) }
        viewModelScope.launch {
            when (val result = repository.deactivate(branchId, employee.id)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isWorking = false,
                            confirmDeactivate = null,
                            employees = it.employees.filterNot { e -> e.id == employee.id },
                            notice = EmployeeNotice.Removed(employee.fullName),
                        )
                    }
                    loadEmployees(branchId)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isWorking = false, actionError = result.error) }
            }
        }
    }

    // --- Cambio de sucursal ------------------------------------------------------------------

    fun startMove(employee: Employee) = _uiState.update { it.copy(moving = employee, actionError = null, notice = null) }

    fun cancelMove() {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(moving = null, actionError = null) }
    }

    fun move(toBranchId: String) {
        val state = _uiState.value
        val employee = state.moving ?: return
        val branchId = state.selectedBranchId ?: return
        if (state.isWorking || toBranchId == branchId) return
        val target = state.branches.firstOrNull { it.id == toBranchId } ?: return
        _uiState.update { it.copy(isWorking = true, actionError = null) }
        viewModelScope.launch {
            when (val result = repository.move(branchId, employee.id, toBranchId)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isWorking = false,
                            moving = null,
                            employees = it.employees.filterNot { e -> e.id == employee.id },
                            notice = EmployeeNotice.Moved(employee.fullName, target.name),
                        )
                    }
                    loadEmployees(branchId)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(isWorking = false, actionError = result.error) }
            }
        }
    }
}

/** Si la cuenta ve la entrada a Empleados en Mi negocio: solo el dueño y el gerente. */
@HiltViewModel
class EmployeesAccessViewModel @Inject constructor(
    session: SessionRepository,
) : ViewModel() {
    val canSee: StateFlow<Boolean> = session.session
        .map { EmployeeRules.canManage(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
}
