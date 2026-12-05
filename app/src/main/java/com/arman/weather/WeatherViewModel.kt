package com.arman.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class WeatherUiState(
    val city: City = DEFAULT_CITY,
    val weather: WeatherData? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val query: String = "",
    val searching: Boolean = false,
    val results: List<City> = emptyList()
)

class WeatherViewModel : ViewModel() {

    private val _state = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var loadJob: Job? = null

    init {
        load(DEFAULT_CITY)
    }

    fun load(city: City) {
        loadJob?.cancel()
        val previous = _state.value
        val keepOldData = previous.weather != null && previous.city == city
        _state.value = previous.copy(
            city = city,
            loading = !keepOldData,
            refreshing = keepOldData,
            error = null
        )
        loadJob = viewModelScope.launch {
            try {
                val data = WeatherApi.forecast(city)
                _state.value = _state.value.copy(
                    city = city,
                    weather = data,
                    loading = false,
                    refreshing = false,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    weather = if (keepOldData) _state.value.weather else null,
                    error = friendlyMessage(e)
                )
            }
        }
    }

    fun refresh() {
        load(_state.value.city)
    }

    fun retry() {
        load(_state.value.city)
    }

    fun onQueryChange(text: String) {
        _state.value = _state.value.copy(query = text)
        searchJob?.cancel()
        val trimmed = text.trim()
        if (trimmed.length < 2) {
            _state.value = _state.value.copy(results = emptyList(), searching = false)
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            _state.value = _state.value.copy(searching = true)
            try {
                val cities = WeatherApi.searchCities(trimmed)
                _state.value = _state.value.copy(results = cities, searching = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(results = emptyList(), searching = false)
            }
        }
    }

    fun pickCity(city: City) {
        searchJob?.cancel()
        _state.value = _state.value.copy(query = "", results = emptyList(), searching = false)
        load(city)
    }

    fun clearSearch() {
        searchJob?.cancel()
        _state.value = _state.value.copy(query = "", results = emptyList(), searching = false)
    }

    private fun friendlyMessage(e: Exception): String = when (e) {
        is UnknownHostException -> "اتصال به اینترنت برقرار نیست. اتصال گوشی را بررسی کنید."
        is SocketTimeoutException -> "سرور هوا پاسخ نداد. کمی بعد دوباره تلاش کنید."
        is java.io.IOException -> "ارتباط با سرور هوا برقرار نشد. اتصال اینترنت را بررسی کنید."
        else -> "دریافت اطلاعات هوا ممکن نشد. دوباره تلاش کنید."
    }
}
