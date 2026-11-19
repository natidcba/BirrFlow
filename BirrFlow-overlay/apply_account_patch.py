from pathlib import Path

ROOT = Path(__file__).resolve().parent
def edit(rel, old, new):
    p = ROOT / rel
    s = p.read_text()
    if old not in s:
        raise SystemExit(f"Patch anchor not found in {rel}: {old[:90]!r}")
    p.write_text(s.replace(old, new, 1))

edit("app/src/main/java/com/birrflow/app/BirrFlowApp.kt",
"""import com.birrflow.app.data.AppDatabase
""",
"""import com.birrflow.app.data.AccountStore
import com.birrflow.app.data.AppDatabase
""")
edit("app/src/main/java/com/birrflow/app/BirrFlowApp.kt",
"""    val settings: SettingsStore by lazy { SettingsStore.get(this) }
    val repo: Repository by lazy { Repository(AppDatabase.get(this), settings) }
""",
"""    val settings: SettingsStore by lazy { SettingsStore.get(this) }
    val accountStore: AccountStore by lazy { AccountStore.get(this) }
    // SMS received while the app is locked is still filed under the remembered last profile.
    val repo: Repository
        get() = Repository(AppDatabase.get(this, (accountStore.active.value ?: accountStore.lastAccount)?.databaseName ?: "birrflow.db"), settings)
""")
edit("app/src/main/java/com/birrflow/app/data/Db.kt",
"""import kotlinx.coroutines.flow.Flow
""",
"""import kotlinx.coroutines.flow.Flow
import java.util.concurrent.ConcurrentHashMap
""")
edit("app/src/main/java/com/birrflow/app/data/Db.kt",
"""    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** Thread-safe: receivers, workers and the UI can all ask for the database on a cold process start. */
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "birrflow.db")
                    .build()
                    .also { instance = it }
            }
    }
""",
"""    companion object {
        private val instances = ConcurrentHashMap<String, AppDatabase>()

        /** Each local account gets its own Room database. The first account retains the legacy file. */
        fun get(context: Context, databaseName: String = "birrflow.db"): AppDatabase =
            instances[databaseName] ?: synchronized(this) {
                instances[databaseName] ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, databaseName)
                    .build().also { instances[databaseName] = it }
            }
    }
""")
edit("app/src/main/java/com/birrflow/app/MainViewModel.kt",
"""import com.birrflow.app.data.AppSettings
""",
"""import com.birrflow.app.data.AppSettings
import com.birrflow.app.data.LocalAccount
""")
edit("app/src/main/java/com/birrflow/app/MainViewModel.kt",
"""    val settings: StateFlow<AppSettings> = a.settings.flow
""",
"""    val settings: StateFlow<AppSettings> = a.settings.flow
    val account: StateFlow<LocalAccount?> = a.accountStore.active
""")
edit("app/src/main/java/com/birrflow/app/MainActivity.kt",
"""import com.birrflow.app.ui.screens.ActivityScreen
""",
"""import com.birrflow.app.ui.screens.AccountAccessScreen
import com.birrflow.app.ui.screens.ActivityScreen
""")
edit("app/src/main/java/com/birrflow/app/MainActivity.kt",
"""        val s by vm.settings.collectAsState()
        BirrFlowTheme(s.theme, s.amharic, s.cinematic, s.hideAmounts, s.ethiopianCalendar) {
""",
"""        val s by vm.settings.collectAsState()
        val account by (application as BirrFlowApp).accountStore.active.collectAsState()
        BirrFlowTheme(s.theme, s.amharic, s.cinematic, s.hideAmounts, s.ethiopianCalendar) {
""")
edit("app/src/main/java/com/birrflow/app/MainActivity.kt",
"""                if (!s.onboarded) {
                    OnboardingScreen(vm, platform) { vm.updateSettings { it.copy(onboarded = true) } }
                } else {
                    Shell(platform)
                }
""",
"""                if (account == null) {
                    AccountAccessScreen((application as BirrFlowApp).accountStore) {
                        // Recreate the ViewModel so it binds to the newly selected account database.
                        finish()
                        startActivity(Intent(this@MainActivity, MainActivity::class.java))
                    }
                } else if (!s.onboarded) {
                    OnboardingScreen(vm, platform) { vm.updateSettings { it.copy(onboarded = true) } }
                } else {
                    Shell(platform)
                }
""")
edit("app/src/main/java/com/birrflow/app/MainActivity.kt",
"""                        Screen.SETTINGS -> SettingsScreen(vm, platform, onClose = { close() }, onOpenNew = { id -> vm.openRequest = id })
""",
"""                        Screen.SETTINGS -> SettingsScreen(
                            vm, platform, onClose = { close() }, onOpenNew = { id -> vm.openRequest = id },
                            onLogout = { (application as BirrFlowApp).accountStore.logout() }
                        )
""")
edit("app/src/main/java/com/birrflow/app/MainActivity.kt",
"""        if (s.biometricLock && pickAuthenticators() != null && (firstStart || away > 15_000L)) locked = true
""",
"""        if ((application as BirrFlowApp).accountStore.active.value != null && s.biometricLock && pickAuthenticators() != null && (firstStart || away > 15_000L)) locked = true
""")
edit("app/src/main/java/com/birrflow/app/ui/screens/HomeScreen.kt",
"""    val settings by vm.settings.collectAsStateWithLifecycle()
""",
"""    val settings by vm.settings.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
""")
edit("app/src/main/java/com/birrflow/app/ui/screens/HomeScreen.kt",
"""                    Text("BirrFlow", style = Tx.h1, color = c.text)
""",
"""                    Text(account?.name ?: "BirrFlow", style = Tx.h1, color = c.text)
                    Text(
                        when (account?.role) {
                            "Business Owner" -> tr("Business overview", "የንግድ አጠቃላይ እይታ")
                            "Student" -> tr("Student money overview", "የተማሪ ገንዘብ አጠቃላይ እይታ")
                            "Employee" -> tr("Income & spending overview", "የገቢ እና ወጪ አጠቃላይ እይታ")
                            "Personal User" -> tr("Personal money overview", "የግል ገንዘብ አጠቃላይ እይታ")
                            else -> tr("Your money overview", "የገንዘብ አጠቃላይ እይታ")
                        }, style = Tx.small, color = c.textDim
                    )
""")
edit("app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt",
"""fun SettingsScreen(vm: MainViewModel, platform: PlatformActions, onClose: () -> Unit, onOpenNew: (Long) -> Unit) {
""",
"""fun SettingsScreen(vm: MainViewModel, platform: PlatformActions, onClose: () -> Unit, onOpenNew: (Long) -> Unit, onLogout: () -> Unit) {
""")
edit("app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt",
"""            // ---- look & language ------------------------------------------------------------------------
""",
"""            GlassCard(Modifier.fillMaxWidth().cascadeIn(0), tilt = false) {
                SectionHeader(tr("Local account", "የግል አካውንት"))
                Text(tr("Your account and financial records stay on this phone. Switch accounts or log out below.", "አካውንትዎ እና የገንዘብ መዝገቦችዎ በዚህ ስልክ ላይ ብቻ ይቀመጣሉ።"), style = Tx.small, color = c.textDim)
                Spacer(Modifier.height(8.dp))
                GhostButton(tr("Switch account / Log out", "አካውንት ቀይር / ውጣ"), onLogout, Modifier.fillMaxWidth())
            }

            // ---- look & language ------------------------------------------------------------------------
""")
edit("app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt",
""""Everything stays on this phone. BirrFlow has no account and sends nothing to a server.",
                        "ሁሉም መረጃ በዚህ ስልክ ላይ ብቻ ይቀመጣል። BirrFlow አካውንት የለውም፣ ምንም ወደ ሰርቨር አይልክም။" """.trim(),
""""Your account and financial records stay on this phone. Nothing is synced to a cloud account.",
                        "አካውንትዎ እና የገንዘብ መዝገቦችዎ በዚህ ስልክ ላይ ብቻ ይቀመጣሉ። ወደ ክላውድ አይላኩም。" """.trim())
