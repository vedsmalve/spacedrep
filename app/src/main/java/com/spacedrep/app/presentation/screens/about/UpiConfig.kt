package com.spacedrep.app.presentation.screens.about

/**
 * Single configurable location for voluntary peer-to-peer UPI creator tips.
 *
 * Requirements & Compliance:
 * - 100% voluntary creator tip with no digital goods, unlocks, or paywalls.
 * - Single configurable location in the codebase.
 * - Preset amounts: ₹49, ₹99, ₹199, ₹499.
 * - Validated custom amount input.
 */
object UpiConfig {
    const val UPI_ID = "spacedrep@upi"
    const val PAYEE_NAME = "SpacedRep"
    val PRESET_AMOUNTS = listOf(49, 99, 199, 499)
    const val MIN_AMOUNT = 1
    const val MAX_AMOUNT = 10_000

    fun buildUpiUri(amount: Int): String {
        require(amount in MIN_AMOUNT..MAX_AMOUNT) { "Amount must be between ₹$MIN_AMOUNT and ₹$MAX_AMOUNT" }
        return "upi://pay?pa=$UPI_ID&pn=$PAYEE_NAME&am=$amount&cu=INR&tn=SpacedRep%20Support"
    }

    fun validateAmount(input: String): Pair<Boolean, String?> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false to "Enter an amount"
        val parsed = trimmed.toIntOrNull() ?: return false to "Enter a valid whole rupee amount"
        if (parsed < MIN_AMOUNT) return false to "Minimum amount is ₹$MIN_AMOUNT"
        if (parsed > MAX_AMOUNT) return false to "Maximum amount is ₹$MAX_AMOUNT"
        return true to null
    }
}
