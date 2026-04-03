package com.example.kurs_t2.ui.screens

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

object WeatherDestinations {
    const val CitiesRoute = "cities"
    const val SearchCitiesRoute = "search-cities"
    const val CityDetailsRoute = "city-details"
    const val CityIdArgument = "cityId"

    fun cityDetailsRoute(cityId: String): String = "$CityDetailsRoute/$cityId"
}

@Composable
fun WeatherNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = WeatherDestinations.CitiesRoute,
    ) {
        composable(WeatherDestinations.CitiesRoute) {
            val viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
            CitiesScreen(
                viewModel = viewModel,
                onAddCityClick = { navController.navigate(WeatherDestinations.SearchCitiesRoute) },
                onCityClick = { cityId ->
                    navController.navigate(WeatherDestinations.cityDetailsRoute(cityId))
                },
            )
        }

        composable(WeatherDestinations.SearchCitiesRoute) {
            val viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
            SearchCitiesScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onCitySaved = { navController.popBackStack() },
            )
        }

        composable("${WeatherDestinations.CityDetailsRoute}/{${WeatherDestinations.CityIdArgument}}") { entry ->
            val viewModel: WeatherViewModel = viewModel(factory = WeatherViewModel.Factory)
            val cityId = entry.arguments?.getString(WeatherDestinations.CityIdArgument).orEmpty()
            CityDetailsScreen(
                cityId = cityId,
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
            )
        }
    }
}
