package com.example.margin.domain.model

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class DateFormatOption(val label: String, val pattern: String) {
    DMY_SHORT("1 Dec 2026", "d MMM yyyy"),
    DMY_SLASH("01/12/2026", "dd/MM/yyyy"),
    MDY_SLASH("12/01/2026", "MM/dd/yyyy"),
    ISO("2026-12-01", "yyyy-MM-dd"),
}

enum class CurrencyOption(
    val code: String,
    val displayName: String,
    val symbol: String,
) {
    MWK("MWK", "Malawian Kwacha", "MWK"),
    USD("USD", "US Dollar", "$"),
    ZAR("ZAR", "South African Rand", "R"),
    GBP("GBP", "British Pound", "£"),
    EUR("EUR", "Euro", "€"),
    KES("KES", "Kenyan Shilling", "KES"),
    ZMW("ZMW", "Zambian Kwacha", "ZMW"),
    TZS("TZS", "Tanzanian Shilling", "TZS");

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MWK
    }
}

enum class WalletType(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    MOBILE_MONEY("Mobile money"),
    SAVINGS("Savings"),
    CUSTOM("Custom"),
}

enum class BankProvider(val code: String, val displayName: String) {
    NBM("NBM", "National Bank of Malawi"),
    FDH("FDH", "FDH Bank"),
    NBS("NBS", "NBS Bank"),
    FCB("FCB", "First Capital Bank"),
    SB("SB", "Standard Bank"),
    ECO("ECO", "Ecobank"),
    CDH("CDH", "CDH Investment Bank"),
    CUSTOM("BANK", "Custom bank");

    companion object {
        fun fromCode(code: String?): BankProvider? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class MobileMoneyProvider(val code: String, val displayName: String, val shortBadge: String) {
    AIRTEL_MONEY("AIRTEL_MONEY", "Airtel Money", "AM"),
    TNM_MPAMBA("TNM_MPAMBA", "TNM Mpamba", "MP"),
    CUSTOM("MOBILE_CUSTOM", "Custom provider", "MM");

    companion object {
        fun fromCode(code: String?): MobileMoneyProvider? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class WalletCardStyle(val key: String, val label: String) {
    DEEP_PINE("deep_pine", "Deep Pine"),
    SAGE_SLATE("sage_slate", "Sage Slate"),
    WARM_GOLD("warm_gold", "Warm Gold"),
    CHARCOAL_MINT("charcoal_mint", "Charcoal Mint"),
    FOREST_BRONZE("forest_bronze", "Forest Bronze");

    companion object {
        fun fromKey(key: String?): WalletCardStyle =
            entries.firstOrNull { it.key == key } ?: DEEP_PINE
    }
}

enum class CategoryType {
    EXPENSE,
    INCOME,
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
}

enum class ReminderType(val label: String) {
    PAYMENT("Payment"),
    REPAYMENT("Repayment"),
}

enum class RepaymentDirection(val label: String) {
    OWED_TO_ME("Money owed to me"),
    I_OWE("Money I owe"),
}

enum class RecurrenceType(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom"),
}

enum class ReminderStatus {
    ACTIVE,
    COMPLETED,
}
