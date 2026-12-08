package com.example.budgetapp.ui

import com.example.budgetapp.data.AppCurrency
import com.example.budgetapp.data.TransactionEntity
import com.example.budgetapp.data.TransactionType
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun csvQuote(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""

internal fun parseBudgetCsv(input: String): List<TransactionEntity> {
    require(input.length <= 2_000_000) { "CSV is too large" }
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var i = 0
    val text = input.removePrefix("\uFEFF")
    fun endField() { row.add(field.toString()); field.clear() }
    fun endRow() { endField(); if (row.any { it.isNotBlank() }) rows.add(row.toList()); row.clear() }
    while (i < text.length) {
        val c = text[i]
        when {
            c == '"' && quoted && i + 1 < text.length && text[i+1] == '"' -> { field.append('"'); i++ }
            c == '"' -> quoted = !quoted
            !quoted && c == ',' -> endField()
            !quoted && (c == '\n' || c == '\r') -> {
                endRow()
                if (c == '\r' && i + 1 < text.length && text[i+1] == '\n') i++
            }
            else -> field.append(c)
        }
        i++
    }
    require(!quoted) { "Unclosed CSV quote" }
    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
    require(rows.isNotEmpty()) { "Empty CSV" }
    val header = rows.first().map { it.trim().lowercase() }
    val required = listOf("date", "type", "category", "title", "amount", "currency", "account")
    require(header == required) { "Expected Date,Type,Category,Title,Amount,Currency,Account" }
    require(rows.size in 2..10001) { "CSV must contain 1 to 10,000 entries" }
    return rows.drop(1).mapIndexed { index, r ->
        try {
            require(r.size == 7)
            val date = r[0].trim()
            val local = if (date.length == 10) LocalDate.parse(date).atTime(12, 0)
                else LocalDateTime.parse(date, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
            val currency = AppCurrency.entries.first { it.code == r[5].trim().uppercase() }
            val amount = r[4].trim().toBigDecimal()
            require(amount.signum() > 0 && amount.stripTrailingZeros().scale() <= currency.decimals)
            require(r[2].isNotBlank() && r[3].isNotBlank())
            TransactionEntity(title = r[3].trim(), amountCents = amount.movePointRight(2).longValueExact(),
                category = r[2].trim(), type = TransactionType.valueOf(r[1].trim().uppercase()),
                timestamp = local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                currency = currency.code, account = r[6].trim())
        } catch (e: Exception) { throw IllegalArgumentException("Invalid CSV row " + (index + 2), e) }
    }
}
