package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.model.ArcadeGameType
import com.example.model.ArcadeHighScores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ArcadeGamesViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("krushna_arcade_scores", Context.MODE_PRIVATE)

    private val _highScores = MutableStateFlow(loadScores())
    val highScores: StateFlow<ArcadeHighScores> = _highScores.asStateFlow()

    private fun loadScores(): ArcadeHighScores = ArcadeHighScores(
        carBest = prefs.getInt("best_car", 0),
        busBest = prefs.getInt("best_bus", 0),
        bikeBest = prefs.getInt("best_bike", 0),
        totalPassengersPicked = prefs.getInt("total_bus_passengers", 0)
    )

    fun recordScore(game: ArcadeGameType, score: Int, passengersPicked: Int = 0): Boolean {
        val current = _highScores.value
        val previousBest = current.bestFor(game)
        val isNewBest = score > previousBest

        val updated = when (game) {
            ArcadeGameType.CAR_RACE -> current.copy(carBest = maxOf(current.carBest, score))
            ArcadeGameType.BUS_SIM -> current.copy(
                busBest = maxOf(current.busBest, score),
                totalPassengersPicked = current.totalPassengersPicked + passengersPicked
            )
            ArcadeGameType.BIKE_STUNT -> current.copy(bikeBest = maxOf(current.bikeBest, score))
        }

        prefs.edit()
            .putInt("best_car", updated.carBest)
            .putInt("best_bus", updated.busBest)
            .putInt("best_bike", updated.bikeBest)
            .putInt("total_bus_passengers", updated.totalPassengersPicked)
            .apply()

        _highScores.value = updated
        return isNewBest
    }

    fun resetHighScores() {
        prefs.edit().clear().apply()
        _highScores.update { ArcadeHighScores() }
    }
}
