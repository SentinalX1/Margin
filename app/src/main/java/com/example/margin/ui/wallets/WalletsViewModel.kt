package com.example.margin.ui.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.margin.AppContainer
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.UserPreferences
import com.example.margin.domain.model.Wallet
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WalletsUiState(
    val activeWallets: List<Wallet> = emptyList(),
    val archivedWallets: List<Wallet> = emptyList(),
    val totalActiveBalanceMinor: Long = 0L,
    val preferences: UserPreferences = UserPreferences(),
)

class WalletsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val uiState: StateFlow<WalletsUiState> = combine(
        container.walletRepository.observeAll(),
        container.preferencesRepository.preferencesFlow,
    ) { wallets, prefs ->
        val active = wallets.filter { !it.isArchived }
        val archived = wallets.filter { it.isArchived }
        WalletsUiState(
            activeWallets = active,
            archivedWallets = archived,
            totalActiveBalanceMinor = active.sumOf { it.currentBalanceMinor },
            preferences = prefs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletsUiState())

    fun saveWallet(
        id: Long?,
        name: String,
        type: WalletType,
        providerCode: String?,
        customProviderName: String?,
        openingBalanceMinor: Long,
        style: WalletCardStyle,
    ) {
        viewModelScope.launch {
            container.walletRepository.saveWallet(
                id = id,
                name = name,
                type = type,
                providerCode = providerCode,
                customProviderName = customProviderName,
                openingBalanceMinor = openingBalanceMinor,
                style = style,
            )
        }
    }

    fun setArchived(walletId: Long, archived: Boolean) {
        viewModelScope.launch {
            container.walletRepository.setArchived(walletId, archived)
        }
    }

    suspend fun countTransactions(walletId: Long): Int =
        container.walletRepository.countTransactions(walletId)

    fun deleteWallet(walletId: Long) {
        viewModelScope.launch {
            container.walletRepository.deleteWallet(walletId)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = WalletsViewModel(container) as T
    }
}

data class WalletDetailUiState(
    val wallet: Wallet? = null,
    val transactions: List<TransactionItem> = emptyList(),
    val transactionCount: Int = 0,
    val preferences: UserPreferences = UserPreferences(),
    val isLoading: Boolean = true,
)

class WalletDetailViewModel(
    private val walletId: Long,
    private val container: AppContainer,
) : ViewModel() {

    private val deletedSignal = MutableStateFlow(false)

    val uiState: StateFlow<WalletDetailUiState> = combine(
        container.walletRepository.observeById(walletId),
        container.transactionRepository.observeForWallet(walletId),
        container.preferencesRepository.preferencesFlow,
        deletedSignal,
    ) { wallet, txs, prefs, _ ->
        WalletDetailUiState(
            wallet = wallet,
            transactions = txs,
            transactionCount = txs.size,
            preferences = prefs,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WalletDetailUiState())

    fun setArchived(archived: Boolean) {
        viewModelScope.launch {
            container.walletRepository.setArchived(walletId, archived)
        }
    }

    fun deleteWallet(onDeleted: () -> Unit) {
        viewModelScope.launch {
            container.walletRepository.deleteWallet(walletId)
            deletedSignal.value = true
            onDeleted()
        }
    }

    fun saveWalletEdits(
        name: String,
        type: WalletType,
        providerCode: String?,
        customProviderName: String?,
        openingBalanceMinor: Long,
        style: WalletCardStyle,
    ) {
        viewModelScope.launch {
            container.walletRepository.saveWallet(
                id = walletId,
                name = name,
                type = type,
                providerCode = providerCode,
                customProviderName = customProviderName,
                openingBalanceMinor = openingBalanceMinor,
                style = style,
            )
        }
    }

    class Factory(
        private val walletId: Long,
        private val container: AppContainer,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WalletDetailViewModel(walletId, container) as T
    }
}
