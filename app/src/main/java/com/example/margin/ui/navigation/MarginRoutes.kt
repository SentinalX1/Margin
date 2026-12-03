package com.example.margin.ui.navigation

import kotlinx.serialization.Serializable

sealed interface MarginRoute {
    @Serializable data object Home : MarginRoute
    @Serializable data object Activity : MarginRoute
    @Serializable data object Calendar : MarginRoute
    @Serializable data object Budgets : MarginRoute
    @Serializable data object Wallets : MarginRoute

    @Serializable data class WalletDetail(val walletId: Long) : MarginRoute
    @Serializable data object Reports : MarginRoute
    @Serializable data object Reminders : MarginRoute
    @Serializable data object Categories : MarginRoute
    @Serializable data object Settings : MarginRoute
    @Serializable data class MarginRecap(val year: Int, val month: Int) : MarginRoute
}
