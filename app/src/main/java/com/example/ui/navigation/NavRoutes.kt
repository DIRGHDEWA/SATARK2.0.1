package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Dashboard : Screen("dashboard", "Safety Hub")
    object Map : Screen("map", "Safety Map")
    object Community : Screen("community", "Reports")
    object Assistant : Screen("assistant", "AI Assistant")
    object Profile : Screen("profile", "Settings & Protocols")
    object Alerts : Screen("alerts", "Live Alerts")
    object FakeCall : Screen("fake_call", "Escape Call")
}
