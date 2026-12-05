package com.intolerance.tracker

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.diary.LogMealFormState
import com.intolerance.tracker.ui.diary.LogMealViewModel
import com.intolerance.tracker.ui.diary.LogOutcomeViewModel
import com.intolerance.tracker.ui.organizer.AddCustomIngredientViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LogViewModelsTest {
    private lateinit var env: TestEnvironment

    @Before
    fun setUp() {
        env = TestEnvironment()
        env.seedIngredients()
    }

    @After
    fun tearDown() = env.close()

    private fun mealViewModel(handle: SavedStateHandle = SavedStateHandle()) =
        LogMealViewModel(handle, env.diary, env.ingredients)

    private fun LogMealViewModel.form(): LogMealFormState = (state.value.form as UiState.Content).value

    private fun <T> waitFor(block: suspend () -> T): T = runBlocking { withTimeout(5_000) { block() } }

    @Test
    fun mealSave_calledTwice_logsOneMeal() {
        val vm = mealViewModel()
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        vm.addIngredient(apple)

        vm.save()
        vm.save()
        waitFor { vm.state.first { it.saved } }

        val meals = runBlocking { env.db.mealDao().getMealsInRange(0, Long.MAX_VALUE) }
        assertEquals(1, meals.size)
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun mealSave_whenTheDatabaseFails_reportsAFailureInsteadOfCrashing() {
        val vm = mealViewModel()
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        vm.addIngredient(apple)
        // The form's own queries must be over, or closing the database crashes them instead of the save.
        waitFor { vm.viewModelScope.coroutineContext.job.children.toList().joinAll() }
        env.db.close()

        vm.save()
        waitFor { vm.state.first { it.saveFailed } }

        assertFalse(vm.state.value.saved)
        assertFalse(vm.state.value.isSaving)
        vm.saveFailureShown()
        assertFalse(vm.state.value.saveFailed)
    }

    @Test
    fun mealDraft_survivesRecreationWithTheSameSavedState() {
        val handle = SavedStateHandle()
        val first = mealViewModel(handle)
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        first.addIngredient(apple)
        first.setNotes("after the gym")
        first.setMealType(MealType.DINNER)

        val second = mealViewModel(handle)
        waitFor { second.state.first { (it.form as? UiState.Content)?.value?.selectedIngredients?.isNotEmpty() == true } }

        val restored = second.form()
        assertEquals("after the gym", restored.notes)
        assertEquals(MealType.DINNER, restored.mealType)
        assertEquals(listOf(apple.id), restored.selectedIngredients.map { it.id })
    }

    @Test
    fun ingredientCreatedFromTheMealForm_isSelectedAndTheRestIsKept() {
        val vm = mealViewModel()
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        vm.addIngredient(apple)
        vm.setNotes("lunch out")
        val externalId = runBlocking { env.ingredients.addCustomIngredient("Homemade jam", "condiment", "LOW") }

        vm.addByExternalId(externalId)
        waitFor {
            vm.state.first { (it.form as? UiState.Content)?.value?.selectedIngredients?.size == 2 }
        }

        assertEquals("lunch out", vm.form().notes)
        assertEquals(listOf("apple", externalId), vm.form().selectedIngredients.map { it.externalId })
    }

    @Test
    fun outcomeSave_calledTwice_logsOneOutcome() {
        val vm = LogOutcomeViewModel(SavedStateHandle(), env.diary)
        vm.setGas(2)

        vm.save()
        vm.save()
        waitFor { vm.state.first { it.saved } }

        val outcomes = runBlocking { env.db.outcomeDao().getInRange(0, Long.MAX_VALUE) }
        assertEquals(1, outcomes.size)
    }

    @Test
    fun customIngredient_draftSurvivesAndSaveRunsOnce() {
        val handle = SavedStateHandle()
        val first = AddCustomIngredientViewModel(handle, env.ingredients)
        first.setName("Homemade jam")
        first.setCategory("condiment")
        first.setFodmapLevel("LOW")

        val second = AddCustomIngredientViewModel(handle, env.ingredients)
        assertEquals("Homemade jam", second.state.value.name)
        assertTrue(second.state.value.canSave)
        val before = runBlocking { env.db.ingredientDao().count() }

        second.save()
        second.save()
        waitFor { second.state.first { it.saved } }

        assertEquals(before + 1, runBlocking { env.db.ingredientDao().count() })
    }

    @Test
    fun customIngredient_editPrefillsTheFormAndUpdatesTheSameRow() {
        val externalId = runBlocking { env.ingredients.addCustomIngredient("Homemade jam", "condiment", "LOW") }
        val before = runBlocking { env.db.ingredientDao().count() }
        val vm = AddCustomIngredientViewModel(SavedStateHandle(mapOf("externalId" to externalId)), env.ingredients)
        waitFor { vm.state.first { it.isLoaded } }
        assertEquals("Homemade jam", vm.state.value.name)

        vm.setName("Fig jam")
        vm.setFodmapLevel("UNKNOWN")
        vm.save()
        waitFor { vm.state.first { it.saved } }

        val edited = runBlocking { env.ingredients.getByExternalId(externalId) }!!
        assertEquals("Fig jam", edited.name)
        assertEquals("UNKNOWN", edited.fodmapLevel)
        assertEquals(before, runBlocking { env.db.ingredientDao().count() })
    }
}
