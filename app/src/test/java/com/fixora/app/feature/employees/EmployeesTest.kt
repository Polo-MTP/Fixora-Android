package com.fixora.app.feature.employees

import com.fixora.app.core.network.ApiError
import com.fixora.app.core.network.ApiResult
import com.fixora.app.core.session.Roles
import com.fixora.app.feature.employees.data.EmployeesRepository
import com.fixora.app.feature.employees.data.toBody
import com.fixora.app.feature.employees.domain.BranchOption
import com.fixora.app.feature.employees.domain.DraftField
import com.fixora.app.feature.employees.domain.Employee
import com.fixora.app.feature.employees.domain.EmployeeDraft
import com.fixora.app.feature.employees.domain.EmployeeManager
import com.fixora.app.feature.employees.domain.EmployeeRules
import com.fixora.app.feature.employees.ui.EmployeeNotice
import com.fixora.app.feature.employees.ui.EmployeesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EmployeesTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val ownerRow = Employee("1", "10", "2", "dueno@fixora.test", "Misael", "Torres", Roles.PROVIDER)
    private val tech = Employee("4", "40", "2", "juan@fixora.test", "Juan", "Pérez", Roles.EMPLOYEE)
    private val boss = Employee("5", "50", "2", "ana@fixora.test", "Ana", "López", Roles.MANAGER)

    @Test
    fun `el dueño y el gerente tienen permisos distintos`() {
        val owner = EmployeeManager("10", Roles.PROVIDER)
        val manager = EmployeeManager("50", Roles.MANAGER)
        assertEquals(listOf(Roles.EMPLOYEE, Roles.MANAGER), owner.creatableRoles)
        assertEquals(listOf(Roles.EMPLOYEE), manager.creatableRoles)
        assertTrue(owner.canDeactivate(tech))
        assertTrue(owner.canDeactivate(boss))
        assertFalse(owner.canDeactivate(ownerRow))
        assertTrue(manager.canDeactivate(tech))
        assertFalse(manager.canDeactivate(boss))
        assertTrue(owner.canMove(tech, branches = 2))
        assertFalse(owner.canMove(tech, branches = 1))
        assertFalse(manager.canMove(tech, branches = 2))
        assertTrue(EmployeeRules.canManage("gerente"))
        assertFalse(EmployeeRules.canManage("empleado"))
    }

    @Test
    fun `marca los campos que la API rechazaria y arma el cuerpo limpio`() {
        val bad = EmployeeDraft(" ", "", "", "123", "correo", "corta", Roles.EMPLOYEE)
        assertEquals(setOf(DraftField.Name, DraftField.LastnameP, DraftField.Phone, DraftField.Email, DraftField.Password), EmployeeRules.problems(bad))
        val good = EmployeeDraft(" Juan ", "Pérez", " ", "", " Juan@Correo.com ", "segura123", Roles.EMPLOYEE)
        assertTrue(EmployeeRules.problems(good).isEmpty())
        val body = good.toBody()
        assertEquals("juan@correo.com", body.email)
        assertEquals("Juan", body.name)
        assertNull(body.lastnameM)
        assertNull(body.phone)
    }

    private class FakeRepository : EmployeesRepository {
        var branches = listOf(BranchOption("2", "Matriz"), BranchOption("3", "Norte"))
        val employeesByBranch = mutableMapOf<String, MutableList<Employee>>()
        val created = mutableListOf<Pair<String, EmployeeDraft>>()
        val deactivated = mutableListOf<String>()
        val moved = mutableListOf<Triple<String, String, String>>()
        var deactivateError: ApiError? = null

        override suspend fun myBranches() = ApiResult.Success(branches)
        override suspend fun employees(branchId: String) = ApiResult.Success(employeesByBranch[branchId].orEmpty().toList())
        override suspend fun create(branchId: String, draft: EmployeeDraft): ApiResult<Employee> {
            created += branchId to draft
            val employee = Employee("9", "90", branchId, draft.email, draft.name, draft.lastnameP, draft.role)
            employeesByBranch.getOrPut(branchId) { mutableListOf() } += employee
            return ApiResult.Success(employee)
        }
        override suspend fun deactivate(branchId: String, employeeId: String): ApiResult<Unit> {
            deactivateError?.let { return ApiResult.Failure(it) }
            deactivated += employeeId
            employeesByBranch[branchId]?.removeAll { it.id == employeeId }
            return ApiResult.Success(Unit)
        }
        override suspend fun move(branchId: String, employeeId: String, toBranchId: String): ApiResult<Unit> {
            moved += Triple(branchId, employeeId, toBranchId)
            val employee = employeesByBranch[branchId]?.first { it.id == employeeId }!!
            employeesByBranch[branchId]?.remove(employee)
            employeesByBranch.getOrPut(toBranchId) { mutableListOf() } += employee.copy(branchId = toBranchId)
            return ApiResult.Success(Unit)
        }
    }

    private fun viewModel(repository: FakeRepository, role: String = Roles.PROVIDER, userId: String = "10") =
        EmployeesViewModel(repository) { EmployeeManager(userId, role) }

    @Test
    fun `carga la primera sucursal y cambia de sucursal`() {
        val repository = FakeRepository().apply {
            employeesByBranch["2"] = mutableListOf(ownerRow, tech)
            employeesByBranch["3"] = mutableListOf(boss)
        }
        val vm = viewModel(repository)
        assertEquals("2", vm.uiState.value.selectedBranchId)
        assertEquals(listOf(ownerRow, tech), vm.uiState.value.employees)
        vm.selectBranch("3")
        assertEquals(listOf(boss), vm.uiState.value.employees)
    }

    @Test
    fun `no manda el alta con datos mal y el gerente no puede dar de alta gerentes`() {
        val repository = FakeRepository()
        val vm = viewModel(repository, role = Roles.MANAGER, userId = "50")
        vm.startAdd()
        vm.add(EmployeeDraft("", "", "", "", "x", "1", Roles.EMPLOYEE))
        assertTrue(DraftField.Email in vm.uiState.value.adding!!.problems)
        vm.add(EmployeeDraft("Juan", "Pérez", "", "", "juan@correo.com", "segura123", Roles.MANAGER))
        assertTrue(repository.created.isEmpty())
        vm.add(EmployeeDraft("Juan", "Pérez", "", "", "juan@correo.com", "segura123", Roles.EMPLOYEE))
        assertEquals("2", repository.created.single().first)
        assertNull(vm.uiState.value.adding)
        assertEquals(EmployeeNotice.Added("Juan Pérez"), vm.uiState.value.notice)
    }

    @Test
    fun `dar de baja pide confirmar, y si la API se niega muestra el motivo`() {
        val repository = FakeRepository().apply { employeesByBranch["2"] = mutableListOf(ownerRow, tech) }
        val vm = viewModel(repository)
        repository.deactivateError = ApiError.Http(409, "EMPLOYEE_HAS_OPEN_SERVICES", "Tiene servicios abiertos")
        vm.askDeactivate(tech)
        vm.confirmDeactivate()
        assertEquals("EMPLOYEE_HAS_OPEN_SERVICES", (vm.uiState.value.actionError as ApiError.Http).code)
        assertEquals(tech, vm.uiState.value.confirmDeactivate)

        repository.deactivateError = null
        vm.confirmDeactivate()
        assertEquals(listOf("4"), repository.deactivated)
        assertNull(vm.uiState.value.confirmDeactivate)
        assertEquals(listOf(ownerRow), vm.uiState.value.employees)
    }

    @Test
    fun `cambiar de sucursal lo quita de la lista y avisa a donde paso`() {
        val repository = FakeRepository().apply { employeesByBranch["2"] = mutableListOf(ownerRow, tech) }
        val vm = viewModel(repository)
        vm.startMove(tech)
        vm.move("3")
        assertEquals(Triple("2", "4", "3"), repository.moved.single())
        assertEquals(listOf(ownerRow), vm.uiState.value.employees)
        assertEquals(EmployeeNotice.Moved("Juan Pérez", "Norte"), vm.uiState.value.notice)
    }

    @Test
    fun `el proveedor independiente no ve dar de alta`() {
        val repository = FakeRepository().apply {
            branches = listOf(BranchOption("2", "Matriz", canAddEmployees = false))
            employeesByBranch["2"] = mutableListOf(ownerRow)
        }
        val vm = viewModel(repository)
        assertFalse(vm.uiState.value.canAdd)
        vm.startAdd()
        assertNull(vm.uiState.value.adding)
    }

    @Test
    fun `una empresa sí da de alta`() {
        val vm = viewModel(FakeRepository())
        assertTrue(vm.uiState.value.canAdd)
        vm.startAdd()
        assertTrue(vm.uiState.value.adding != null)
    }
}
