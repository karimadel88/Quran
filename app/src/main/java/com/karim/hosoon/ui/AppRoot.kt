package com.karim.hosoon.ui

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.karim.hosoon.HosoonApp
import com.karim.hosoon.ui.screens.HideTestScreen
import com.karim.hosoon.ui.screens.HomeScreen
import com.karim.hosoon.ui.screens.MemorizedScreen
import com.karim.hosoon.ui.screens.MistakesScreen
import com.karim.hosoon.ui.screens.MushafScreen
import com.karim.hosoon.ui.screens.PlayerScreen
import com.karim.hosoon.ui.screens.QuizScreen
import com.karim.hosoon.ui.screens.RecordScreen
import com.karim.hosoon.ui.screens.SessionEditScreen
import com.karim.hosoon.ui.screens.SessionsScreen
import com.karim.hosoon.ui.screens.SettingsScreen
import com.karim.hosoon.ui.screens.SetupScreen
import com.karim.hosoon.ui.screens.TestsScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "الحصون", Icons.Default.Home),
    Tab("mushaf", "المصحف", Icons.AutoMirrored.Filled.MenuBook),
    Tab("player", "التكرار", Icons.Default.Repeat),
    Tab("sessions", "الحلقات", Icons.Default.Groups),
    Tab("tests", "اختبرني", Icons.Default.Quiz),
)

object Routes {
    fun mushaf(page: Int) = "mushaf?page=$page"
    fun player(from: Int, to: Int) = "player?from=$from&to=$to"
    fun session(id: Long) = "session/$id"
    fun quiz(kind: Int, from: Int = 0, to: Int = 0) = "quiz/$kind?from=$from&to=$to"
    fun hide(page: Int) = "hide/$page"
    fun record(page: Int) = "record/$page"
}

@Composable
fun AppRoot(open: String?) {
    val nav = rememberNavController()
    val settings by HosoonApp.instance.settings.flow.collectAsState()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route?.substringBefore('?')

    val start = androidx.compose.runtime.remember { if (settings.onboarded) "home" else "setup" }

    LaunchedEffect(open) { if (open == "player") nav.navigate("player") }

    CompositionLocalProvider(LocalNav provides nav) {
        Scaffold(
            bottomBar = {
                if (route in TABS.map { it.route }) {
                    NavigationBar(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest, tonalElevation = 0.dp) {
                        TABS.forEach { t ->
                            NavigationBarItem(
                                selected = route == t.route,
                                onClick = {
                                    nav.navigate(t.route) {
                                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(t.icon, t.label) },
                                label = { Text(t.label) },
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSecondaryContainer,
                                    selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.secondary,
                                    indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            )
                        }
                    }
                }
            },
        ) { pad ->
            val bottom = androidx.compose.foundation.layout.PaddingValues(bottom = pad.calculateBottomPadding())
            NavHost(
                nav, startDestination = start,
                modifier = Modifier.padding(bottom).consumeWindowInsets(bottom).imePadding(),
            ) {
                composable("setup") { SetupScreen() }
                composable("home") { HomeScreen() }
                composable(
                    "mushaf?page={page}",
                    arguments = listOf(navArgument("page") { type = NavType.IntType; defaultValue = -1 }),
                ) { MushafScreen(it.arguments!!.getInt("page")) }
                composable(
                    "player?from={from}&to={to}&listen={listen}",
                    arguments = listOf(
                        navArgument("from") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("to") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("listen") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { PlayerScreen(it.arguments!!.getInt("from"), it.arguments!!.getInt("to"), it.arguments!!.getInt("listen") == 1) }
                composable("sessions") { SessionsScreen() }
                composable("session/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) {
                    SessionEditScreen(it.arguments!!.getLong("id"))
                }
                composable("tests") { TestsScreen() }
                composable(
                    "quiz/{kind}?from={from}&to={to}",
                    arguments = listOf(
                        navArgument("kind") { type = NavType.IntType },
                        navArgument("from") { type = NavType.IntType; defaultValue = 0 },
                        navArgument("to") { type = NavType.IntType; defaultValue = 0 },
                    ),
                ) { QuizScreen(it.arguments!!.getInt("kind"), it.arguments!!.getInt("from"), it.arguments!!.getInt("to")) }
                composable("hide/{page}", arguments = listOf(navArgument("page") { type = NavType.IntType })) {
                    HideTestScreen(it.arguments!!.getInt("page"))
                }
                composable("record/{page}", arguments = listOf(navArgument("page") { type = NavType.IntType })) {
                    RecordScreen(it.arguments!!.getInt("page"))
                }
                composable("mistakes") { MistakesScreen() }
                composable("memorized") { MemorizedScreen() }
                composable("settings") { SettingsScreen() }
                composable("hadith?pos={pos}", arguments = listOf(navArgument("pos") { type = NavType.IntType; defaultValue = -1 })) {
                    com.karim.hosoon.ui.screens.HadithScreen(it.arguments!!.getInt("pos"))
                }
                composable("hadiths") { com.karim.hosoon.ui.screens.HadithListScreen() }
                composable("achievements") { com.karim.hosoon.ui.screens.AchievementsScreen() }
            }
        }
    }
}
