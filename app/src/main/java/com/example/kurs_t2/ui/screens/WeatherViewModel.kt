package com.example.kurs_t2.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.kurs_t2.R
import com.example.kurs_t2.WeatherApplication
import com.example.kurs_t2.data.CitiesRepository
import com.example.kurs_t2.network.City
import com.example.kurs_t2.network.CurrentWeather
import com.example.kurs_t2.network.DailyForecastItem
import com.example.kurs_t2.network.HourlyForecastItem
import com.example.kurs_t2.utils.UiMessage
import com.example.kurs_t2.utils.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class CityCardUiState(
    val city: City,
    val currentWeather: CurrentWeather? = null,
    val isLoading: Boolean = false,
    val errorMessage: UiMessage? = null,
)

data class HomeUiState(
    val cityCards: List<CityCardUiState> = emptyList(),
)

data class SearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val searchResults: List<City> = emptyList(),
    val selectedCityId: String? = null,
    val errorMessage: UiMessage? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)

data class DetailsUiState(
    val city: City? = null,
    val currentWeather: CurrentWeather? = null,
    val hourlyForecast: List<HourlyForecastItem> = emptyList(),
    val dailyForecast: List<DailyForecastItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: UiMessage? = null,
)

class WeatherViewModel(
    private val repository: CitiesRepository,
) : ViewModel() {
    private val _homeUiState = MutableStateFlow(HomeUiState())
    val homeUiState: StateFlow<HomeUiState> = _homeUiState.asStateFlow()

    private val _searchUiState = MutableStateFlow(SearchUiState())
    val searchUiState: StateFlow<SearchUiState> = _searchUiState.asStateFlow()

    private val _detailsUiState = MutableStateFlow(DetailsUiState())
    val detailsUiState: StateFlow<DetailsUiState> = _detailsUiState.asStateFlow()

    private var homeObservationJob: Job? = null
    private var currentDetailsCityId: String? = null

    fun startHomeUpdates() {
        if (homeObservationJob != null) {
            return
        }

        homeObservationJob = viewModelScope.launch {
            repository.observeSavedCities().collectLatest { cities ->
                if (cities.isEmpty()) {
                    _homeUiState.value = HomeUiState()
                    return@collectLatest
                }

                _homeUiState.value = HomeUiState(
                    cityCards = cities.map { city ->
                        CityCardUiState(city = city, isLoading = true)
                    }
                )

                val cards = coroutineScope {
                    cities.map { city ->
                        async { loadCityCard(city) }
                    }.awaitAll()
                }

                _homeUiState.value = HomeUiState(cards)
            }
        }
    }

    fun deleteCity(cityId: String) {
        viewModelScope.launch {
            repository.deleteCity(cityId)
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchUiState.value = _searchUiState.value.copy(
            query = query,
            errorMessage = null,
            isSaved = false,
        )
    }

    fun onSearchCitySelected(cityId: String) {
        _searchUiState.value = _searchUiState.value.copy(
            selectedCityId = cityId,
            errorMessage = null,
        )
    }

    fun searchCities() {
        val query = _searchUiState.value.query.trim()
        if (query.isBlank()) {
            _searchUiState.value = _searchUiState.value.copy(
                errorMessage = UiMessage(R.string.validation_enter_city_name),
                searchResults = emptyList(),
                selectedCityId = null,
            )
            return
        }

        viewModelScope.launch {
            _searchUiState.value = _searchUiState.value.copy(
                isSearching = true,
                errorMessage = null,
                searchResults = emptyList(),
                selectedCityId = null,
                isSaved = false,
            )

            val result = runCatching { repository.searchCities(query) }
            _searchUiState.value = result.fold(
                onSuccess = { cities ->
                    _searchUiState.value.copy(
                        isSearching = false,
                        searchResults = cities,
                        selectedCityId = cities.firstOrNull()?.id,
                    )
                },
                onFailure = { throwable ->
                    _searchUiState.value.copy(
                        isSearching = false,
                        errorMessage = throwable.toUiMessage(R.string.error_search),
                    )
                }
            )
        }
    }

    fun saveSelectedCity() {
        val selectedCity = _searchUiState.value.searchResults.firstOrNull {
            it.id == _searchUiState.value.selectedCityId
        }

        if (selectedCity == null) {
            _searchUiState.value = _searchUiState.value.copy(
                errorMessage = UiMessage(R.string.validation_select_city),
            )
            return
        }

        viewModelScope.launch {
            _searchUiState.value = _searchUiState.value.copy(
                isSaving = true,
                errorMessage = null,
            )

            val result = runCatching { repository.saveCity(selectedCity) }
            _searchUiState.value = result.fold(
                onSuccess = {
                    _searchUiState.value.copy(
                        isSaving = false,
                        isSaved = true,
                    )
                },
                onFailure = { throwable ->
                    _searchUiState.value.copy(
                        isSaving = false,
                        errorMessage = throwable.toUiMessage(R.string.error_save_city),
                    )
                }
            )
        }
    }

    fun loadDetails(cityId: String, forceRefresh: Boolean = false) {
        if (!forceRefresh && currentDetailsCityId == cityId && _detailsUiState.value.currentWeather != null) {
            return
        }

        currentDetailsCityId = cityId
        viewModelScope.launch {
            _detailsUiState.value = _detailsUiState.value.copy(
                isLoading = true,
                errorMessage = null,
            )

            val result = runCatching {
                val city = repository.getSavedCity(cityId)
                repository.getWeatherDetails(city)
            }

            _detailsUiState.value = result.fold(
                onSuccess = { details ->
                    DetailsUiState(
                        city = details.city,
                        currentWeather = details.currentWeather,
                        hourlyForecast = details.hourlyForecast,
                        dailyForecast = details.dailyForecast,
                        isLoading = false,
                    )
                },
                onFailure = { throwable ->
                    DetailsUiState(
                        city = _detailsUiState.value.city,
                        isLoading = false,
                        errorMessage = throwable.toUiMessage(R.string.error_forecast_load),
                    )
                }
            )
        }
    }

    private suspend fun loadCityCard(city: City): CityCardUiState {
        return runCatching {
            CityCardUiState(
                city = city,
                currentWeather = repository.getCurrentWeather(city),
            )
        }.getOrElse { throwable ->
            CityCardUiState(
                city = city,
                errorMessage = throwable.toUiMessage(R.string.error_forecast_load),
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WeatherApplication
                WeatherViewModel(application.citiesRepository)
            }
        }
    }
}
