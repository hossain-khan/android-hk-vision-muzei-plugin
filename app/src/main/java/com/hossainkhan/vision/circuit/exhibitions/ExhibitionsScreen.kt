package com.hossainkhan.vision.circuit.exhibitions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.Screen
import com.slack.circuit.serialization.CircuitSerializable
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.serialization.Serializable

@Serializable
@CircuitSerializable(AppScope::class)
data object ExhibitionsScreen : Screen {
    data object State : CircuitUiState
}

@CircuitInject(ExhibitionsScreen::class, AppScope::class)
@Inject
class ExhibitionsPresenter : Presenter<ExhibitionsScreen.State> {
    @Composable
    override fun present(): ExhibitionsScreen.State = ExhibitionsScreen.State
}

@CircuitInject(ExhibitionsScreen::class, AppScope::class)
@Composable
fun ExhibitionsContent(
    state: ExhibitionsScreen.State,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "H.K. Vision",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Phase 1 baseline — ready for exhibition UI.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
