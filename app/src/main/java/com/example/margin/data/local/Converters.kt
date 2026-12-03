package com.example.margin.data.local

import androidx.room.TypeConverter
import com.example.margin.domain.model.CategoryType
import com.example.margin.domain.model.RecurrenceType
import com.example.margin.domain.model.ReminderStatus
import com.example.margin.domain.model.ReminderType
import com.example.margin.domain.model.RepaymentDirection
import com.example.margin.domain.model.TransactionType
import com.example.margin.domain.model.WalletCardStyle
import com.example.margin.domain.model.WalletType
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class Converters {
    @TypeConverter
    fun localDateToEpochDay(value: LocalDate?): Long? = value?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun localTimeToSeconds(value: LocalTime?): Int? = value?.toSecondOfDay()

    @TypeConverter
    fun secondsToLocalTime(value: Int?): LocalTime? = value?.let { LocalTime.ofSecondOfDay(it.toLong()) }

    @TypeConverter
    fun yearMonthToString(value: YearMonth?): String? = value?.toString()

    @TypeConverter
    fun stringToYearMonth(value: String?): YearMonth? = value?.let { YearMonth.parse(it) }

    @TypeConverter
    fun walletTypeToString(value: WalletType): String = value.name

    @TypeConverter
    fun stringToWalletType(value: String): WalletType = WalletType.valueOf(value)

    @TypeConverter
    fun walletStyleToString(value: WalletCardStyle): String = value.key

    @TypeConverter
    fun stringToWalletStyle(value: String): WalletCardStyle = WalletCardStyle.fromKey(value)

    @TypeConverter
    fun categoryTypeToString(value: CategoryType): String = value.name

    @TypeConverter
    fun stringToCategoryType(value: String): CategoryType = CategoryType.valueOf(value)

    @TypeConverter
    fun transactionTypeToString(value: TransactionType): String = value.name

    @TypeConverter
    fun stringToTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter
    fun reminderTypeToString(value: ReminderType): String = value.name

    @TypeConverter
    fun stringToReminderType(value: String): ReminderType = ReminderType.valueOf(value)

    @TypeConverter
    fun repaymentDirectionToString(value: RepaymentDirection?): String? = value?.name

    @TypeConverter
    fun stringToRepaymentDirection(value: String?): RepaymentDirection? =
        value?.let { RepaymentDirection.valueOf(it) }

    @TypeConverter
    fun recurrenceTypeToString(value: RecurrenceType): String = value.name

    @TypeConverter
    fun stringToRecurrenceType(value: String): RecurrenceType = RecurrenceType.valueOf(value)

    @TypeConverter
    fun reminderStatusToString(value: ReminderStatus): String = value.name

    @TypeConverter
    fun stringToReminderStatus(value: String): ReminderStatus = ReminderStatus.valueOf(value)
}
