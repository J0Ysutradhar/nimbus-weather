package com.joy.nimbus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.joy.nimbus.data.Place
import com.joy.nimbus.data.Prefs
import com.joy.nimbus.data.WeatherApi
import com.joy.nimbus.data.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UiState(
    val place: Place,
    val data: WeatherData? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val searchResults: List<Place> = emptyList(),
    val searching: Boolean = false,
)

class WeatherViewModel(app: Application) : AndroidViewModel(app) {

    private val context get() = getApplication<Application>()

    private val _state = MutableStateFlow(
        UiState(
            place = Prefs.place(context),
            data = Prefs.cachedWeather(context),
            loading = Prefs.cachedWeather(context) == null,
        )
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        load(_state.value.place, isRefresh = _state.value.data != null)
    }

    fun load(place: Place, isRefresh: Boolean = false) {
        loadJob?.cancel()
        Prefs.setPlace(context, place)
        _state.update {
            it.copy(
                place = place,
                loading = it.data == null || it.data.place != place,
                refreshing = isRefresh,
                error = null,
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { WeatherApi.fetch(place) }
                Prefs.saveCache(context, result.forecastJson, result.airJson)
                com.joy.nimbus.widget.NimbusWidget.renderAll(context)
                _state.update {
                    it.copy(data = result.data, loading = false, refreshing = false, error = null)
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = if (it.data == null) {
                            "Couldn't load weather. Check your connection and try again."
                        } else {
                            "Couldn't refresh — showing the last update."
                        },
                    )
                }
            }
        }
    }

    fun refresh() = load(_state.value.place, isRefresh = true)

    fun search(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(searchResults = emptyList(), searching = false) }
            return
        }
        _state.update { it.copy(searching = true) }
        searchJob = viewModelScope.launch {
            delay(350) // debounce typing
            try {
                val results = withContext(Dispatchers.IO) { WeatherApi.searchCities(query) }
                _state.update { it.copy(searchResults = results, searching = false) }
            } catch (e: Exception) {
                _state.update { it.copy(searchResults = emptyList(), searching = false) }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _state.update { it.copy(searchResults = emptyList(), searching = false) }
    }
}
