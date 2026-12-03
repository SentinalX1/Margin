package com.example.margin

import android.app.Application
import android.content.Context
import com.example.margin.data.local.MarginDatabase
import com.example.margin.data.preferences.UserPreferencesRepository
import com.example.margin.data.repository.AppUpdateRepository
import com.example.margin.data.repository.BudgetRepository
import com.example.margin.data.repository.CategoryRepository
import com.example.margin.data.repository.CsvExportRepository
import com.example.margin.data.repository.ReminderRepository
import com.example.margin.data.repository.ReportRepository
import com.example.margin.data.repository.TransactionRepository
import com.example.margin.data.repository.WalletRepository
import com.example.margin.worker.NotificationHelper
import com.example.margin.worker.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val database: MarginDatabase = MarginDatabase.build(context)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(context)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(context)

    val walletRepository: WalletRepository = WalletRepository(database)
    val categoryRepository: CategoryRepository = CategoryRepository(database)
    val transactionRepository: TransactionRepository = TransactionRepository(database)
    val budgetRepository: BudgetRepository = BudgetRepository(database)
    val reminderRepository: ReminderRepository = ReminderRepository(database, reminderScheduler)
    val reportRepository: ReportRepository = ReportRepository(database)
    val csvExportRepository: CsvExportRepository = CsvExportRepository(context, transactionRepository)
    val appUpdateRepository: AppUpdateRepository = AppUpdateRepository(context)
}

class MarginApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        applicationScope.launch {
            container.categoryRepository.ensureDefaultsSeeded()
            container.reminderRepository.rescheduleAllActive()
        }
    }
}
