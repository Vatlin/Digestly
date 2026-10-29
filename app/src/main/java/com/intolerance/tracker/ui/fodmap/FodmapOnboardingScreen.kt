package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.DisclaimerBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapOnboardingScreen(
    onComplete: () -> Unit,
    viewModel: FodmapViewModel = hiltViewModel()
) {
    Scaffold(topBar = { AppTopBar(title = stringResource(R.string.eligibility_title)) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.onboarding_intro))
            Text(stringResource(R.string.onboarding_q1))
            Text(stringResource(R.string.onboarding_q2))
            Text(stringResource(R.string.onboarding_q3))
            Text(stringResource(R.string.onboarding_q4))
            DisclaimerBanner(stringResource(R.string.onboarding_disclaimer))
            AppButton(
                onClick = {
                    viewModel.completeOnboarding(true)
                    onComplete()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.onboarding_continue))
            }
            AppButton(
                onClick = {
                    viewModel.completeOnboarding(false)
                    onComplete()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.onboarding_exit))
            }
        }
    }
}

