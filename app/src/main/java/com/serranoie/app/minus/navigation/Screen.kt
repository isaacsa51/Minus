package com.serranoie.app.minus.navigation

sealed class Screen(val route: String) {

    data object Onboarding : Screen("onboarding")

    data object Main : Screen("main?openWallet={openWallet}&forceWalletSetup={forceWalletSetup}") {
        fun createRoute(openWallet: Boolean = false, forceWalletSetup: Boolean = false) =
            "main?openWallet=$openWallet&forceWalletSetup=$forceWalletSetup"

        const val ARG_OPEN_WALLET = "openWallet"
        const val ARG_FORCE_WALLET_SETUP = "forceWalletSetup"
    }

    data object Analytics : Screen("analytics")

    /** Analytics opened and scrolled to the Savings pockets card. */
    data object AnalyticsPockets : Screen("analytics/pockets")

    data object Subscriptions : Screen("subscriptions")

    data object Settings : Screen("settings")

    data object BugReport : Screen("bug_report")

    data object Changelog : Screen("changelog")

    data object Appearance : Screen("appearance")

    data object FeatureLab : Screen("feature_lab")

    data object CsvSyncGuide : Screen("csv_sync_guide")

    data object NotificationScan : Screen("notification_scan")

    data object NotificationAppRules : Screen("notification_scan/app/{package}") {
        fun createRoute(sourcePackage: String?) = "notification_scan/app/${sourcePackage ?: ANY_APP}"

        const val ARG_PACKAGE = "package"
        const val ANY_APP = "any"
    }
}
