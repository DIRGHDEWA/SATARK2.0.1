package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Dashboard : Screen("dashboard", "Safety Hub")
    object Map : Screen("map", "Safety Map")
    object Routes : Screen("routes", "Safe Routes")
    object Community : Screen("community", "Reports")
    object Assistant : Screen("assistant", "AI Assistant")
    object Profile : Screen("profile", "Guardians")
    object FakeCall : Screen("fake_call", "Escape Call")
}
