package com.hossainkhan.vision.di

import com.slack.circuit.foundation.Circuit
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.ui.Ui
import com.slack.circuit.serialization.CircuitSerializerRegistration
import com.slack.circuit.serialization.SerializableCircuitSaver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class)
@BindingContainer
interface CircuitProviders {
    @Multibinds fun presenterFactories(): Set<Presenter.Factory>

    @Multibinds fun uiFactories(): Set<Ui.Factory>

    @Multibinds(allowEmpty = true)
    fun serializerRegistrations(): Set<CircuitSerializerRegistration>

    companion object {
        @Provides
        @SingleIn(AppScope::class)
        fun provideCircuit(
            presenterFactories: Set<Presenter.Factory>,
            uiFactories: Set<Ui.Factory>,
            serializerRegistrations: Set<CircuitSerializerRegistration>,
        ): Circuit =
            Circuit
                .Builder()
                .addPresenterFactories(presenterFactories)
                .addUiFactories(uiFactories)
                .setCircuitSaver(SerializableCircuitSaver(serializerRegistrations))
                .build()
    }
}
