package com.example.kurs_t2.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.DeviceThermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kurs_t2.R
import com.example.kurs_t2.network.CurrentWeather
import com.example.kurs_t2.network.DailyForecastItem
import com.example.kurs_t2.network.HourlyForecastItem
import com.example.kurs_t2.utils.asString
import com.example.kurs_t2.utils.formatDailyTemperatureRange
import com.example.kurs_t2.utils.formatDayLabel
import com.example.kurs_t2.utils.formatHourLabel
import com.example.kurs_t2.utils.formatPrecipitation
import com.example.kurs_t2.utils.formatTemperature
import com.example.kurs_t2.utils.formatWindSpeed
import com.example.kurs_t2.utils.weatherDescriptionRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityDetailsScreen(
    cityId: String,
    viewModel: WeatherViewModel,
    onBackClick: () -> Unit,
) {
    val uiState by viewModel.detailsUiState.collectAsStateWithLifecycle()

    LaunchedEffect(cityId) {
        viewModel.loadDetails(cityId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(uiState.city?.name ?: stringResource(R.string.screen_title_details_fallback))
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                LoadingState(modifier = Modifier.padding(innerPadding))
            }

            uiState.errorMessage != null -> {
                ErrorState(
                    message = uiState.errorMessage!!.asString(),
                    onRetry = { viewModel.loadDetails(cityId, forceRefresh = true) },
                    modifier = Modifier.padding(innerPadding),
                )
            }

            uiState.city != null && uiState.currentWeather != null -> {
                DetailsContent(
                    uiState = uiState,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        item {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(R.dimen.spacing_3xl)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xl), Alignment.CenterVertically),
    ) {
        item {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        item {
            Button(onClick = onRetry) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
private fun DetailsContent(
    uiState: DetailsUiState,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(R.dimen.spacing_xl)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xxl)),
    ) {
        item {
            Text(
                text = uiState.city?.country ?: stringResource(R.string.screen_subtitle_details_fallback),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            CurrentWeatherSummary(currentWeather = uiState.currentWeather!!)
        }
        item {
            HourlyForecastSection(hourlyForecast = uiState.hourlyForecast)
        }
        item {
            DailyForecastSection(dailyForecast = uiState.dailyForecast)
        }
    }
}

@Composable
private fun CurrentWeatherSummary(currentWeather: CurrentWeather) {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.spacing_xxl)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xxl)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_md))) {
                    Text(
                        text = stringResource(weatherDescriptionRes(currentWeather.weatherCode)),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.label_now),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = formatTemperature(resources, currentWeather.temperature),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            WeatherMetricRow(
                label = stringResource(R.string.label_feels_like),
                value = formatTemperature(resources, currentWeather.feelsLike),
                icon = { Icon(Icons.Outlined.DeviceThermostat, contentDescription = null) },
            )
            WeatherMetricRow(
                label = stringResource(R.string.label_wind),
                value = formatWindSpeed(resources, currentWeather.windSpeed),
                icon = { Icon(Icons.Outlined.Air, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun HourlyForecastSection(hourlyForecast: List<HourlyForecastItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg)),
    ) {
        Text(
            text = stringResource(R.string.title_hourly_forecast),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg))) {
            items(hourlyForecast, key = { it.time }) { item ->
                HourlyForecastCard(item = item)
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(item: HourlyForecastItem) {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.padding(dimensionResource(R.dimen.spacing_xl)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_md)),
        ) {
            Text(
                text = formatHourLabel(resources, item.time),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(weatherDescriptionRes(item.weatherCode)),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = formatTemperature(resources, item.temperature),
                style = MaterialTheme.typography.headlineSmall,
            )
            WeatherMetricRow(
                label = stringResource(R.string.label_precipitation),
                value = formatPrecipitation(resources, item.precipitationProbability),
                icon = { Icon(Icons.Outlined.WaterDrop, contentDescription = null) },
            )
            WeatherMetricRow(
                label = stringResource(R.string.label_wind),
                value = formatWindSpeed(resources, item.windSpeed),
                icon = { Icon(Icons.Outlined.Air, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun DailyForecastSection(dailyForecast: List<DailyForecastItem>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg)),
    ) {
        Text(
            text = stringResource(R.string.title_daily_forecast),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.metric_chip_vertical))) {
            dailyForecast.forEach { item ->
                DailyForecastCard(item)
            }
        }
    }
}

@Composable
private fun DailyForecastCard(item: DailyForecastItem) {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimensionResource(R.dimen.spacing_xl),
                    vertical = dimensionResource(R.dimen.card_list_spacing),
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm)),
            ) {
                Text(
                    text = formatDayLabel(resources, item.date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(weatherDescriptionRes(item.weatherCode)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm)),
            ) {
                Text(
                    text = formatDailyTemperatureRange(resources, item.tempMax, item.tempMin),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm)),
                ) {
                    Icon(Icons.Outlined.WaterDrop, contentDescription = null)
                    Text(
                        text = formatPrecipitation(resources, item.precipitationProbabilityMax),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherMetricRow(
    label: String,
    value: String,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
            )
            .padding(
                horizontal = dimensionResource(R.dimen.metric_chip_horizontal),
                vertical = dimensionResource(R.dimen.metric_chip_vertical),
            ),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_md)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(
            text = stringResource(R.string.metric_value, label, value),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
