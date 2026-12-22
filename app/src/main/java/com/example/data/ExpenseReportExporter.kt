package com.example.data

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.CardWiseEngine
import com.example.domain.ExpenseIntelligenceEngine
import com.example.model.CardCategories
import com.example.model.CardTransaction
import com.example.model.CardTransactionTypes
import com.example.model.CreditCard
import com.example.model.ExpenseBudget
import com.example.model.ExpenseExportFormat
import com.example.model.ExpenseReportType
import com.example.model.MerchantRule
import com.example.model.SubscriptionItem
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExpenseReportExporter {

    private data class TabularReport(
        val title: String,
        val subtitle: String,
        val displayCurrency: String,
        val summaryPairs: List<Pair<String, String>>,
        val headers: List<String>,
        val rows: List<List<String>>,
        val chartBars: List<Pair<String, Double>>
    )

    fun exportToStream(
        reportType: ExpenseReportType,
        format: ExpenseExportFormat,
        outputStream: OutputStream,
        cards: List<CreditCard>,
        transactions: List<CardTransaction>,
        budgets: List<ExpenseBudget>,
        subscriptions: List<SubscriptionItem>,
        merchantRules: List<MerchantRule>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ) {
        val report = buildTabularReport(
            reportType = reportType,
            cards = cards,
            transactions = transactions,
            budgets = budgets,
            subscriptions = subscriptions,
            merchantRules = merchantRules,
            displayCurrency = displayCurrency,
            fxRatesFromUsd = fxRatesFromUsd,
            usdToInrRate = usdToInrRate
        )

        when (format) {
            ExpenseExportFormat.CSV -> {
                outputStream.write(renderCsv(report).toByteArray(Charsets.UTF_8))
            }
            ExpenseExportFormat.EXCEL -> {
                outputStream.write(renderXlsxBytes(report))
            }
            ExpenseExportFormat.PDF -> {
                renderPdf(report, outputStream)
            }
        }
        outputStream.flush()
    }

    private fun buildTabularReport(
        reportType: ExpenseReportType,
        cards: List<CreditCard>,
        transactions: List<CardTransaction>,
        budgets: List<ExpenseBudget>,
        subscriptions: List<SubscriptionItem>,
        merchantRules: List<MerchantRule>,
        displayCurrency: String = "USD",
        fxRatesFromUsd: Map<String, Double> = emptyMap(),
        usdToInrRate: Double = 84.50
    ): TabularReport {
        val kpi = ExpenseIntelligenceEngine.computeKpiSummary(transactions, merchantRules, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val categories = ExpenseIntelligenceEngine.computeCategoryBreakdown(transactions, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val cardSpend = ExpenseIntelligenceEngine.buildCardComparison(transactions, cards, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val merchants = ExpenseIntelligenceEngine.buildMerchantIntelligence(transactions, merchantRules, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val refundFee = ExpenseIntelligenceEngine.buildRefundFeeSummary(transactions, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val (budgetItems, _) = ExpenseIntelligenceEngine.evaluateBudgets(budgets, transactions, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val monthly = ExpenseIntelligenceEngine.buildMonthlySpendingTrend(transactions, 12, displayCurrency, fxRatesFromUsd, usdToInrRate)
        val today = CardWiseEngine.todayIso()

        val commonSummary = listOf(
            "Generated" to today,
            "Display Currency" to displayCurrency,
            "Net Purchase Spend" to CardWiseEngine.formatMoney(kpi.netPurchaseSpend, displayCurrency),
            "Gross Purchases" to CardWiseEngine.formatMoney(kpi.grossPurchaseSpend, displayCurrency),
            "Refunds & Reversals" to CardWiseEngine.formatMoney(kpi.refundsAndReversals, displayCurrency),
            "Fees & Interest" to CardWiseEngine.formatMoney(kpi.totalFeesAndInterest, displayCurrency),
            "Payments (Excluded)" to CardWiseEngine.formatMoney(kpi.totalPaymentsMade, displayCurrency)
        )

        return when (reportType) {
            ExpenseReportType.MONTHLY_EXPENSE -> {
                val headers = listOf("Date", "Card", "Merchant", "Category", "Type", "Billed", "Currency", "Original")
                val rows = transactions.filter { !it.deletedAudit }.sortedByDescending { it.transactionDate }.map { t ->
                    val orig = if (t.originalCurrency.isNotBlank() && t.originalAmount > 0.0) {
                        "${"%.2f".format(t.originalAmount)} ${t.originalCurrency}"
                    } else ""
                    listOf(
                        t.transactionDate,
                        t.cardName,
                        t.merchant,
                        CardCategories.displayLabel(t.category),
                        CardTransactionTypes.displayLabel(t.transactionType),
                        "%.2f".format(t.amount),
                        t.currency.ifBlank { displayCurrency },
                        orig
                    )
                }
                TabularReport(
                    title = "CardWise Monthly Expense Report",
                    subtitle = "Generated $today • ${transactions.size} entries ($displayCurrency)",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary,
                    headers = headers,
                    rows = rows,
                    chartBars = categories.take(6).map { CardCategories.displayLabel(it.category) to it.amount }
                )
            }

            ExpenseReportType.YEARLY_EXPENSE -> {
                val headers = listOf("Month", "Net ($displayCurrency)", "Prior ($displayCurrency)", "YoY Delta")
                val rows = monthly.map { m ->
                    listOf(m.label, "%.2f".format(m.currentAmount), "%.2f".format(m.priorYearAmount), "%.2f".format(m.currentAmount - m.priorYearAmount))
                }
                TabularReport(
                    title = "CardWise Yearly Expense Report",
                    subtitle = "12-Month Trajectory ($displayCurrency) • Generated $today",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary + ("This Year Net Spend" to CardWiseEngine.formatMoney(kpi.thisYearNetSpend, displayCurrency)),
                    headers = headers,
                    rows = rows,
                    chartBars = monthly.takeLast(6).map { it.label to it.currentAmount }
                )
            }

            ExpenseReportType.CARD_WISE -> {
                val headers = listOf("Bank", "Card", "Last 4", "Net ($displayCurrency)", "Tx Count", "Refunds", "Fees & Int")
                val rows = cardSpend.map { c ->
                    listOf(c.bankName, c.cardName, c.lastFour, "%.2f".format(c.netSpend), "${c.transactionCount}", "%.2f".format(c.refunds), "%.2f".format(c.feesAndInterest))
                }
                TabularReport(
                    title = "CardWise Card-Wise Spending Report",
                    subtitle = "Consolidated across ${cardSpend.size} card(s) in $displayCurrency",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary,
                    headers = headers,
                    rows = rows,
                    chartBars = cardSpend.take(6).map { it.cardName to it.netSpend }
                )
            }

            ExpenseReportType.CATEGORY_WISE -> {
                val headers = listOf("Category", "Net Spend ($displayCurrency)", "% Share", "Transactions")
                val rows = categories.map { c ->
                    listOf(CardCategories.displayLabel(c.category), "%.2f".format(c.amount), "%.1f%%".format(c.percent), "${c.transactionCount}")
                }
                TabularReport(
                    title = "CardWise Category-Wise Expense Report",
                    subtitle = "${categories.size} active categories ($displayCurrency)",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary,
                    headers = headers,
                    rows = rows,
                    chartBars = categories.take(6).map { CardCategories.displayLabel(it.category) to it.amount }
                )
            }

            ExpenseReportType.MERCHANT_WISE -> {
                val headers = listOf("Merchant", "Category", "Total ($displayCurrency)", "Tx Count", "Average", "Cards")
                val rows = merchants.map { m ->
                    listOf(m.normalizedMerchant, CardCategories.displayLabel(m.primaryCategory), "%.2f".format(m.totalSpend), "${m.transactionCount}", "%.2f".format(m.averageAmount), m.cardNames.joinToString("; "))
                }
                TabularReport(
                    title = "CardWise Merchant Intelligence Report",
                    subtitle = "${merchants.size} consolidated merchants ($displayCurrency)",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary,
                    headers = headers,
                    rows = rows,
                    chartBars = merchants.take(6).map { it.normalizedMerchant to it.totalSpend }
                )
            }

            ExpenseReportType.SUBSCRIPTION_RECURRING -> {
                val headers = listOf("Merchant", "Card", "Frequency", "Amount", "Curr", "Next Billing", "Status")
                val rows = subscriptions.map { s ->
                    listOf(s.merchant, s.cardName, s.frequency, "%.2f".format(s.amount), s.currency, s.nextBillingDate, if (s.active) "Active" else "Paused")
                }
                val monthlyTotal = subscriptions.filter { it.active }.sumOf {
                    com.example.domain.GlobalCurrencyFormatter.convert(it.monthlyEquivalent, it.currency, displayCurrency, fxRatesFromUsd, usdToInrRate)
                }
                TabularReport(
                    title = "CardWise Subscription & Recurring Report",
                    subtitle = "Est. Monthly ${CardWiseEngine.formatMoney(monthlyTotal, displayCurrency)} • Est. Yearly ${CardWiseEngine.formatMoney(monthlyTotal * 12.0, displayCurrency)}",
                    displayCurrency = displayCurrency,
                    summaryPairs = listOf(
                        "Monthly Total" to CardWiseEngine.formatMoney(monthlyTotal, displayCurrency),
                        "Yearly Total" to CardWiseEngine.formatMoney(monthlyTotal * 12.0, displayCurrency),
                        "Active Subscriptions" to "${subscriptions.count { it.active }}"
                    ),
                    headers = headers,
                    rows = rows,
                    chartBars = subscriptions.filter { it.active }.take(6).map {
                        it.merchant to com.example.domain.GlobalCurrencyFormatter.convert(it.monthlyEquivalent, it.currency, displayCurrency, fxRatesFromUsd, usdToInrRate)
                    }
                )
            }

            ExpenseReportType.BUDGET_PERFORMANCE -> {
                val headers = listOf("Category", "Period", "Limit", "Spent", "Remaining", "% Used", "Curr")
                val rows = budgetItems.map { b ->
                    listOf(
                        if (b.budget.category == "ALL") "All Spending" else CardCategories.displayLabel(b.budget.category),
                        b.budget.period,
                        "%.2f".format(b.effectiveLimit),
                        "%.2f".format(b.spent),
                        "%.2f".format(b.remaining),
                        "%.1f%%".format(b.percentUsed),
                        b.budget.currency.ifBlank { displayCurrency }
                    )
                }
                TabularReport(
                    title = "CardWise Budget Performance Report",
                    subtitle = "${budgetItems.size} active budgets",
                    displayCurrency = displayCurrency,
                    summaryPairs = commonSummary,
                    headers = headers,
                    rows = rows,
                    chartBars = budgetItems.take(6).map {
                        (if (it.budget.category == "ALL") "Overall" else CardCategories.displayLabel(it.budget.category)) to it.spent
                    }
                )
            }

            ExpenseReportType.REFUND_FEE_INTEREST -> {
                val relevant = transactions.filter {
                    !it.deletedAudit && (
                        CardTransactionTypes.isSpendReduction(it.transactionType) ||
                            CardTransactionTypes.isFeeOrInterest(it.transactionType) ||
                            CardTransactionTypes.normalize(it.transactionType) == "CASHBACK_REWARD_CREDIT"
                        )
                }
                val headers = listOf("Date", "Card", "Description", "Type", "Amount", "Curr")
                val rows = relevant.map { t ->
                    listOf(t.transactionDate, t.cardName, t.merchant, CardTransactionTypes.displayLabel(t.transactionType), "%.2f".format(t.amount), t.currency.ifBlank { displayCurrency })
                }
                TabularReport(
                    title = "CardWise Refund, Fee & Interest Report",
                    subtitle = "Generated $today ($displayCurrency)",
                    displayCurrency = displayCurrency,
                    summaryPairs = listOf(
                        "Gross Purchases" to CardWiseEngine.formatMoney(refundFee.grossPurchases, displayCurrency),
                        "Refunds & Reversals" to CardWiseEngine.formatMoney(refundFee.refundsAndReversals, displayCurrency),
                        "Net Purchases" to CardWiseEngine.formatMoney(refundFee.netPurchases, displayCurrency),
                        "Fees Paid" to CardWiseEngine.formatMoney(refundFee.feesPaid, displayCurrency),
                        "Interest Paid" to CardWiseEngine.formatMoney(refundFee.interestPaid, displayCurrency),
                        "Reward Credits" to CardWiseEngine.formatMoney(refundFee.rewardCredits, displayCurrency)
                    ),
                    headers = headers,
                    rows = rows,
                    chartBars = listOf(
                        "Purchases" to refundFee.grossPurchases,
                        "Refunds" to refundFee.refundsAndReversals,
                        "Fees" to refundFee.feesPaid,
                        "Interest" to refundFee.interestPaid,
                        "Rewards" to refundFee.rewardCredits
                    )
                )
            }
        }
    }

    private fun renderCsv(report: TabularReport): String {
        val sb = StringBuilder()
        sb.appendLine("# ${report.title}")
        sb.appendLine("# ${report.subtitle}")
        report.summaryPairs.forEach { (k, v) -> sb.appendLine("# $k: $v") }
        sb.appendLine()
        sb.appendLine(report.headers.joinToString(",") { csvCell(it) })
        report.rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { csvCell(it) })
        }
        return sb.toString()
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    /**
     * Generates a valid OpenXML .xlsx workbook using Android's built-in ZipOutputStream.
     */
    private fun renderXlsxBytes(report: TabularReport): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            fun putEntry(path: String, xml: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(xml.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            putEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>""".trimIndent()
            )
            putEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>""".trimIndent()
            )
            putEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>""".trimIndent()
            )
            putEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets>
                    <sheet name="CardWise Report" sheetId="1" r:id="rId1"/>
                  </sheets>
                </workbook>""".trimIndent()
            )

            val allRows = mutableListOf<List<String>>()
            allRows.add(listOf(report.title))
            allRows.add(listOf(report.subtitle))
            report.summaryPairs.forEach { (k, v) -> allRows.add(listOf(k, v)) }
            allRows.add(emptyList())
            allRows.add(report.headers)
            allRows.addAll(report.rows)

            val sheetSb = StringBuilder()
            sheetSb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sheetSb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            allRows.forEachIndexed { rIdx, row ->
                val rNum = rIdx + 1
                sheetSb.append("""<row r="$rNum">""")
                row.forEachIndexed { cIdx, cellVal ->
                    val colRef = colName(cIdx) + rNum
                    val asNumber = cellVal.toDoubleOrNull()
                    if (asNumber != null && !cellVal.startsWith("0") && !cellVal.contains("-")) {
                        sheetSb.append("""<c r="$colRef"><v>$asNumber</v></c>""")
                    } else {
                        sheetSb.append("""<c r="$colRef" t="inlineStr"><is><t>${escapeXml(cellVal)}</t></is></c>""")
                    }
                }
                sheetSb.append("</row>")
            }
            sheetSb.append("</sheetData></worksheet>")
            putEntry("xl/worksheets/sheet1.xml", sheetSb.toString())
        }
        return out.toByteArray()
    }

    private fun colName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /**
     * Generates a polished multi-page PDF with KPI cards, Canvas bar chart, and paginated rows.
     */
    private fun renderPdf(report: TabularReport, outputStream: OutputStream) {
        val doc = PdfDocument()
        val pageWidth = 612
        val pageHeight = 792
        val margin = 32f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0D2818")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            isAntiAlias = true
        }
        val kpiBgPaint = Paint().apply { color = Color.parseColor("#ECFDF5") }
        val kpiValPaint = Paint().apply {
            color = Color.parseColor("#065F46")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#0E281B") }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowTextPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.5f
            isAntiAlias = true
        }
        val stripePaint = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val barPaint = Paint().apply { color = Color.parseColor("#10B981") }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas
        var y = 44f

        canvas.drawText(report.title, margin, y, titlePaint)
        y += 16f
        canvas.drawText(report.subtitle, margin, y, subPaint)
        y += 16f

        // KPI Summary Grid (2 columns)
        val boxW = (pageWidth - margin * 2 - 12f) / 2f
        report.summaryPairs.chunked(2).forEach { pair ->
            pair.forEachIndexed { idx, (k, v) ->
                val x = margin + idx * (boxW + 12f)
                canvas.drawRoundRect(x, y, x + boxW, y + 32f, 8f, 8f, kpiBgPaint)
                canvas.drawText(k, x + 10f, y + 12f, subPaint)
                canvas.drawText(v, x + 10f, y + 25f, kpiValPaint)
            }
            y += 38f
        }

        // Bar Chart section
        if (report.chartBars.isNotEmpty()) {
            y += 6f
            canvas.drawText("Key Breakdown Chart", margin, y, kpiValPaint)
            y += 10f
            val maxBar = report.chartBars.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
            val barMaxW = pageWidth - margin * 2 - 180f
            report.chartBars.forEach { (label, value) ->
                canvas.drawText(label.take(22), margin, y + 10f, rowTextPaint)
                val w = ((value / maxBar) * barMaxW).toFloat().coerceAtLeast(4f)
                canvas.drawRoundRect(margin + 120f, y + 2f, margin + 120f + w, y + 12f, 4f, 4f, barPaint)
                canvas.drawText(CardWiseEngine.formatMoney(value, report.displayCurrency), margin + 126f + w, y + 10f, rowTextPaint)
                y += 16f
            }
            y += 8f
        }

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(margin, topY, pageWidth - margin, topY + 20f, headerBgPaint)
            val colW = (pageWidth - margin * 2) / report.headers.size.coerceAtLeast(1)
            report.headers.forEachIndexed { idx, h ->
                c.drawText(h.take(15), margin + idx * colW + 4f, topY + 13f, headerTextPaint)
            }
            return topY + 22f
        }

        y = drawTableHeader(canvas, y)
        val colW = (pageWidth - margin * 2) / report.headers.size.coerceAtLeast(1)

        report.rows.forEachIndexed { idx, row ->
            if (y > pageHeight - 40f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 36f
                y = drawTableHeader(canvas, y)
            }
            if (idx % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + 16f, stripePaint)
            }
            row.forEachIndexed { cIdx, cell ->
                canvas.drawText(cell.take(18), margin + cIdx * colW + 4f, y + 11f, rowTextPaint)
            }
            y += 16f
        }

        doc.finishPage(page)
        doc.writeTo(outputStream)
        doc.close()
    }
}
