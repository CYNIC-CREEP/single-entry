package icu.freefeng.singleentry.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import icu.freefeng.singleentry.data.ProjectDirectory
import icu.freefeng.singleentry.data.directoryAvailable
import icu.freefeng.singleentry.data.projectCloudClient

/** Only lives as long as the feature is open. A retry never needs an app restart. */
internal class CloudServiceCheck {
    var available by mutableStateOf<Boolean?>(null)
        private set

    fun retry() { available = null }

    suspend fun check(directory: ProjectDirectory) {
        available = projectCloudClient.directoryAvailable(directory)
    }
}

@Composable
internal fun rememberCloudCheck(directory: ProjectDirectory): CloudServiceCheck {
    val check = remember(directory) { CloudServiceCheck() }
    LaunchedEffect(check, check.available) {
        if (check.available == null) check.check(directory)
    }
    return check
}
