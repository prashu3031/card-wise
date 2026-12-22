package com.example.data

import android.content.Context

enum class HomeWidgetId(
    val title: String,
    val subtitle: String,
    val defaultEnabled: Boolean = true,
    val isSmartOptional: Boolean = false
) {
    FINANCIAL_OVERVIEW(
        title = "Credit Summary",
        subtitle = "Outstanding balance & credit utilization"
    ),
    CARD_WALLET(
        title = "My Credit Card Wallet",
        subtitle = "Interactive 3D credit card carousel"
    ),
    UPCOMING_PAYMENTS(
        title = "Upcoming Payments",
        subtitle = "Next 2 due statements with expand option"
    ),
    SPENDING_SNAPSHOT(
        title = "Spending Snapshot",
        subtitle = "Interactive trend chart & period delta"
    ),
    BEST_CARD(
        title = "Best Card to Use",
        subtitle = "Verified category earn picks & caps"
    ),
    REWARDS_SNAPSHOT(
        title = "Rewards Snapshot",
        subtitle = "Total value, points, miles & cashback"
    ),
    AI_INSIGHTS(
        title = "AI Financial Insights",
        subtitle = "Top 2 prioritized spending alerts"
    ),
    RECENT_ACTIVITY(
        title = "Recent Activity",
        subtitle = "Latest 3 transactions in original currency"
    ),
    EXPIRING_REWARDS(
        title = "Rewards Expiration Watch",
        subtitle = "Auto-shown only when rewards expire soon",
        defaultEnabled = true,
        isSmartOptional = true
    ),
    MONTHLY_BUDGET(
        title = "Monthly Budget",
        subtitle = "Auto-shown when budgets are configured",
        defaultEnabled = true,
        isSmartOptional = true
    );

    companion object {
        val DEFAULT_ORDER: List<HomeWidgetId> = listOf(
            FINANCIAL_OVERVIEW,
            CARD_WALLET,
            UPCOMING_PAYMENTS,
            SPENDING_SNAPSHOT,
            BEST_CARD,
            REWARDS_SNAPSHOT,
            EXPIRING_REWARDS,
            MONTHLY_BUDGET,
            AI_INSIGHTS,
            RECENT_ACTIVITY
        )

        fun fromNameOrNull(name: String): HomeWidgetId? =
            entries.firstOrNull { it.name == name }
    }
}

enum class HomeWidgetStyle(val label: String) {
    COMPACT("Compact"),
    EXPANDED("Expanded")
}

data class HomeWidgetConfig(
    val id: HomeWidgetId,
    val enabled: Boolean = id.defaultEnabled,
    val style: HomeWidgetStyle = HomeWidgetStyle.COMPACT
)

data class HomeLayoutState(
    val widgets: List<HomeWidgetConfig> = HomeLayoutPreferencesStore.defaultWidgets(),
    val dismissedInsightIds: Set<String> = emptySet(),
    val forceShowEmptyBudget: Boolean = false
) {
    fun isEnabled(id: HomeWidgetId): Boolean =
        widgets.firstOrNull { it.id == id }?.enabled ?: id.defaultEnabled

    fun styleFor(id: HomeWidgetId): HomeWidgetStyle =
        widgets.firstOrNull { it.id == id }?.style ?: HomeWidgetStyle.COMPACT
}

object HomeLayoutPreferencesStore {
    private const val PREFS_NAME = "cardwise_home_layout_prefs"
    private const val KEY_ORDER_CSV = "widget_order_csv"
    private const val KEY_DISABLED_SET = "widget_disabled_set"
    private const val KEY_EXPANDED_SET = "widget_expanded_set"
    private const val KEY_DISMISSED_INSIGHTS = "dismissed_insight_ids"
    private const val KEY_FORCE_BUDGET = "force_show_empty_budget"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun defaultWidgets(): List<HomeWidgetConfig> =
        HomeWidgetId.DEFAULT_ORDER.map { id ->
            HomeWidgetConfig(
                id = id,
                enabled = id.defaultEnabled,
                style = HomeWidgetStyle.COMPACT
            )
        }

    fun load(context: Context): HomeLayoutState {
        val p = prefs(context)
        val rawOrder = p.getString(KEY_ORDER_CSV, "").orEmpty()
        val parsedOrder = rawOrder.split(",")
            .mapNotNull { HomeWidgetId.fromNameOrNull(it.trim()) }
            .distinct()
        val completeOrder = parsedOrder + HomeWidgetId.DEFAULT_ORDER.filterNot { it in parsedOrder }

        val disabledNames = p.getStringSet(KEY_DISABLED_SET, emptySet())?.toSet() ?: emptySet()
        val expandedNames = p.getStringSet(KEY_EXPANDED_SET, emptySet())?.toSet() ?: emptySet()
        val dismissed = p.getStringSet(KEY_DISMISSED_INSIGHTS, emptySet())?.toSet() ?: emptySet()
        val forceBudget = p.getBoolean(KEY_FORCE_BUDGET, false)

        return HomeLayoutState(
            widgets = completeOrder.map { id ->
                HomeWidgetConfig(
                    id = id,
                    enabled = id.name !in disabledNames,
                    style = if (id.name in expandedNames) HomeWidgetStyle.EXPANDED else HomeWidgetStyle.COMPACT
                )
            },
            dismissedInsightIds = dismissed,
            forceShowEmptyBudget = forceBudget
        )
    }

    fun save(context: Context, state: HomeLayoutState) {
        val orderCsv = state.widgets.joinToString(",") { it.id.name }
        val disabled = state.widgets.filterNot { it.enabled }.map { it.id.name }.toSet()
        val expanded = state.widgets.filter { it.style == HomeWidgetStyle.EXPANDED }.map { it.id.name }.toSet()
        prefs(context).edit()
            .putString(KEY_ORDER_CSV, orderCsv)
            .putStringSet(KEY_DISABLED_SET, disabled)
            .putStringSet(KEY_EXPANDED_SET, expanded)
            .putStringSet(KEY_DISMISSED_INSIGHTS, state.dismissedInsightIds)
            .putBoolean(KEY_FORCE_BUDGET, state.forceShowEmptyBudget)
            .apply()
    }

    fun dismissInsight(context: Context, insightId: String): HomeLayoutState {
        val current = load(context)
        val next = current.copy(dismissedInsightIds = current.dismissedInsightIds + insightId)
        save(context, next)
        return next
    }

    fun restoreDismissedInsights(context: Context): HomeLayoutState {
        val current = load(context)
        val next = current.copy(dismissedInsightIds = emptySet())
        save(context, next)
        return next
    }

    fun resetToDefault(context: Context): HomeLayoutState {
        val defaults = HomeLayoutState(
            widgets = defaultWidgets(),
            dismissedInsightIds = emptySet(),
            forceShowEmptyBudget = false
        )
        save(context, defaults)
        return defaults
    }
}
