package com.example.kurs_t2.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import com.example.kurs_t2.network.City
import com.example.kurs_t2.utils.asString
import com.example.kurs_t2.utils.formatCoordinates

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchCitiesScreen(
    viewModel: WeatherViewModel,
    onBackClick: () -> Unit,
    onCitySaved: () -> Unit,
) {
    val uiState by viewModel.searchUiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onCitySaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title_search)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(dimensionResource(R.dimen.spacing_xl)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_xl)),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg))) {
                    Text(
                        text = stringResource(R.string.search_intro),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = viewModel::onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.label_city_name)) },
                        singleLine = true,
                    )
                    Button(
                        onClick = viewModel::searchCities,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isSearching,
                    ) {
                        if (uiState.isSearching) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(vertical = dimensionResource(R.dimen.spacing_xs)),
                                strokeWidth = dimensionResource(R.dimen.progress_stroke_width),
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_md)),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                )
                                Text(stringResource(R.string.action_search))
                            }
                        }
                    }
                }
            }

            uiState.errorMessage?.let { message ->
                item {
                    Text(
                        text = message.asString(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            if (uiState.searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.title_found_cities),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                items(uiState.searchResults, key = { it.id }) { city ->
                    SearchResultCard(
                        city = city,
                        isSelected = city.id == uiState.selectedCityId,
                        onSelect = { viewModel.onSearchCitySelected(city.id) },
                    )
                }

                item {
                    OutlinedButton(
                        onClick = viewModel::saveSelectedCity,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isSaving,
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.isSaving) R.string.action_saving else R.string.action_save_city
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    city: City,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val resources = androidx.compose.ui.platform.LocalContext.current.resources

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        onClick = onSelect,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimensionResource(R.dimen.spacing_xl)),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_lg)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onSelect,
            )
            Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_sm))) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = city.country ?: stringResource(R.string.country_not_specified),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatCoordinates(resources, city.latitude, city.longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
