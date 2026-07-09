package com.intolerance.tracker.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class MoreViewModel @Inject constructor(
    private val diaryRepository: DiaryRepository
) : ViewModel() {
    fun clearAllDiary(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            diaryRepository.deleteAllMeals()
            diaryRepository.deleteAllOutcomes()
            onDone()
        }
    }
}
