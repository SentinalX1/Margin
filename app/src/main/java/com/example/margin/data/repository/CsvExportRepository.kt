package com.example.margin.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.margin.domain.format.MoneyFormatter
import com.example.margin.domain.model.TransactionItem
import com.example.margin.domain.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class CsvExportRepository(
    private val context: Context,
    private val transactionRepository: TransactionRepository,
) {
    suspend fun buildCsvContent(currencyCode: String): String {
        val transactions = transactionRepository.observeAll().first()
        return formatTransactionsAsCsv(transactions, currencyCode)
    }

    suspend fun writeCsvToUri(uri: Uri, currencyCode: String) = withContext(Dispatchers.IO) {
        val content = buildCsvContent(currencyCode)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file")
    }

    suspend fun createShareableCsvUri(currencyCode: String): Uri = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "margin-transactions-${LocalDate.now()}.csv")
        file.writeText(buildCsvContent(currencyCode), Charsets.UTF_8)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    companion object {
        fun formatTransactionsAsCsv(
            transactions: List<TransactionItem>,
            currencyCode: String,
        ): String {
            val sb = StringBuilder()
            sb.appendLine("Date,Type,Amount,Currency,Category,Wallet,To Wallet,Description")
            transactions.forEach { tx ->
                val amountStr = MoneyFormatter.minorToEditableString(tx.amountMinor)
                val category = if (tx.type == TransactionType.TRANSFER) "Transfer" else (tx.categoryName ?: "Other")
                val row = listOf(
                    tx.date.toString(),
                    tx.type.label,
                    amountStr,
                    currencyCode,
                    category,
                    tx.walletName,
                    tx.toWalletName.orEmpty(),
                    tx.description,
                ).joinToString(",") { escapeCsv(it) }
                sb.appendLine(row)
            }
            return sb.toString()
        }

        private fun escapeCsv(value: String): String {
            val needsQuoting = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
            return if (needsQuoting) {
                "\"${value.replace("\"", "\"\"")}\""
            } else {
                value
            }
        }
    }
}
