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
"""Everything stays on this phone. BirrFlow has no account and sends nothing to a server.""",
"""Your account and financial records stay on this phone. Nothing is synced to a cloud account.""")

# Branding and profile presentation are applied after the account integration patch.
manifest = ROOT / "app/src/main/AndroidManifest.xml"
xml = manifest.read_text()
start = xml.find("<application")
end = xml.find(">", start)
if start < 0 or end < 0:
    raise SystemExit("Could not locate the Android application manifest tag")
tag = xml[start:end + 1]
import re
for attr, value in (("label", "NEGUS • BirrFlow"), ("icon", "@drawable/negus_launcher"), ("roundIcon", "@drawable/negus_launcher")):
    pattern = rf'android:{attr}="[^"]*"'
    replacement = f'android:{attr}="{value}"'
    if re.search(pattern, tag):
        tag = re.sub(pattern, replacement, tag, count=1)
    else:
        tag = tag[:-1] + f' android:{attr}="{value}">'
xml = xml[:start] + tag + xml[end + 1:]
manifest.write_text(xml)

settings = ROOT / "app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt"
settings_text = settings.read_text()
if "import androidx.lifecycle.compose.collectAsStateWithLifecycle" not in settings_text:
    settings_text = settings_text.replace("package com.birrflow.app.ui.screens\n", "package com.birrflow.app.ui.screens\n\nimport androidx.lifecycle.compose.collectAsStateWithLifecycle\n", 1)
required_settings_imports = [
    "androidx.compose.foundation.background",
    "androidx.compose.foundation.layout.Box",
    "androidx.compose.foundation.layout.size",
    "androidx.compose.foundation.shape.CircleShape",
    "androidx.compose.ui.Alignment",
    "androidx.compose.ui.draw.clip",
]
for import_name in required_settings_imports:
    import_line = f"import {import_name}"
    if import_line not in settings_text:
        settings_text = settings_text.replace(
            "package com.birrflow.app.ui.screens\n",
            "package com.birrflow.app.ui.screens\n\n" + import_line + "\n",
            1
        )
settings_text = re.sub(r'(fun SettingsScreen\([^\n]*onLogout: \(\) -> Unit\) \{\n)', r'\1    val account by vm.account.collectAsStateWithLifecycle()\n', settings_text, count=1)
settings_text = settings_text.replace('SectionHeader(tr("Local account", "የግል አካውንት"))', 'SectionHeader(tr("My NEGUS profile", "የኔ NEGUS ፕሮፋይል"))')
settings_text = settings_text.replace('Text(tr("Your account and financial records stay on this phone. Switch accounts or log out below.", "አካውንትዎ እና የገንዘብ መዝገቦችዎ በዚህ ስልክ ላይ ብቻ ይቀመጣሉ።"), style = Tx.small, color = c.textDim)', '''Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(58.dp).clip(CircleShape).background(c.income.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Text(account?.name?.trim()?.take(1)?.uppercase() ?: "N", style = Tx.h1, color = c.income)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(account?.name ?: "No active profile", style = Tx.h2, color = c.text)
                        Text(account?.role ?: "Local account", style = Tx.small, color = c.income)
                        Text(account?.contact.orEmpty(), style = Tx.small, color = c.textDim)
                    }
                }
                Text(tr("Your profile and financial records stay on this phone.", "ፕሮፋይልዎ እና የገንዘብ መዝገቦችዎ በዚህ ስልክ ላይ ብቻ ይቀመጣሉ።"), style = Tx.small, color = c.textDim)''')
settings.write_text(settings_text)

icon = ROOT / "app/src/main/res/drawable/negus_launcher.xml"
icon.parent.mkdir(parents=True, exist_ok=True)
icon.write_text('''<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#07382F" android:pathData="M0,0h108v108h-108z"/>
    <path android:fillColor="#D9B66F" android:pathData="M54,10a44,44 0,1 0,0.1 0z"/>
    <path android:fillColor="#07382F" android:pathData="M54,18a36,36 0,1 0,0.1 0z"/>
    <path android:fillColor="#D9B66F" android:pathData="M24,43 L16,29 L34,35 L43,21 L54,33 L65,21 L74,35 L92,29 L84,47 L86,64 L76,83 L54,94 L32,83 L22,64 Z"/>
    <path android:fillColor="#07382F" android:pathData="M34,48 Q54,34 74,48 L70,73 Q54,88 38,73 Z"/>
    <path android:fillColor="#D9B66F" android:pathData="M40,54 Q46,49 51,54 L49,58 Q45,56 41,59 Z M57,54 Q63,49 68,54 L67,59 Q62,56 59,58 Z M48,66 Q54,61 60,66 Q58,73 54,73 Q50,73 48,66 Z"/>
    <path android:fillColor="#D9B66F" android:pathData="M48,79 Q54,83 60,79 L58,85 Q54,88 50,85 Z"/>
</vector>''')


# Cinematic navigation and branded entry reveal. Keep the existing navigation state
# machine and all feature destinations intact; only enrich their transitions.
main_activity = ROOT / "app/src/main/java/com/birrflow/app/MainActivity.kt"
main_text = main_activity.read_text()
main_imports = [
    "androidx.compose.animation.scaleIn",
    "androidx.compose.animation.scaleOut",
    "androidx.compose.animation.slideInHorizontally",
    "androidx.compose.animation.slideOutHorizontally",
    "androidx.compose.animation.core.tween",
    "com.birrflow.app.ui.theme.LocalCinematic",
]
for import_name in main_imports:
    line = f"import {import_name}"
    if line not in main_text:
        main_text = main_text.replace(
            "package com.birrflow.app\n",
            "package com.birrflow.app\n\n" + line + "\n",
            1
        )
old_transition = """                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "screens"
            ) { target ->
                CinematicPage(dir = if (target.isTab) -1 else 1) {
"""
new_transition = """                transitionSpec = {
                    if (cinematic) {
                        val movingForward = targetState.screen.ordinal >= initialState.screen.ordinal
                        val enterOffset: (Int) -> Int = { width -> if (movingForward) width / 8 else -width / 8 }
                        val exitOffset: (Int) -> Int = { width -> if (movingForward) -width / 8 else width / 8 }
                        (
                            fadeIn(tween(420)) +
                                slideInHorizontally(animationSpec = tween(520), initialOffsetX = enterOffset) +
                                scaleIn(initialScale = 0.965f, animationSpec = tween(520))
                        ) togetherWith (
                            fadeOut(tween(260)) +
                                slideOutHorizontally(animationSpec = tween(420), targetOffsetX = exitOffset) +
                                scaleOut(targetScale = 0.985f, animationSpec = tween(420))
                        )
                    } else {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                    }
                },
                label = "screens"
            ) { target ->
                CinematicPage(dir = if (target.screen == Screen.HOME) -1 else 1) {
"""
if old_transition not in main_text:
    raise SystemExit("Cinematic navigation transition anchor not found; refusing partial edit")
main_text = main_text.replace(old_transition, new_transition, 1)
shell_anchor = """        val s by vm.settings.collectAsState()
        val scope = rememberCoroutineScope()
"""
shell_replacement = """        val s by vm.settings.collectAsState()
        val cinematic = LocalCinematic.current
        val scope = rememberCoroutineScope()
"""
if shell_anchor not in main_text:
    raise SystemExit("Shell motion preference anchor not found")
main_text = main_text.replace(shell_anchor, shell_replacement, 1)
# Repair the AnimatedContent call shape after the cinematic transition replacement.
broken_transition = '''                label = "screens"
                    when (target.screen) {'''
fixed_transition = '''                label = "screens"
            ) { target ->
                CinematicPage(dir = if (target.screen == Screen.HOME) -1 else 1) {
                    when (target.screen) {'''
if broken_transition in main_text:
    main_text = main_text.replace(broken_transition, fixed_transition, 1)
main_activity.write_text(main_text)

# A compact, animated creator badge on Home. The profile opens only when tapped.
home = ROOT / "app/src/main/java/com/birrflow/app/ui/screens/HomeScreen.kt"
home_text = home.read_text()
home_imports = [
    "androidx.compose.animation.core.animateFloat",
    "androidx.compose.animation.core.infiniteRepeatable",
    "androidx.compose.animation.core.rememberInfiniteTransition",
    "androidx.compose.animation.core.RepeatMode",
    "androidx.compose.animation.core.tween",
    "androidx.compose.ui.graphics.graphicsLayer",
    "androidx.compose.ui.platform.LocalUriHandler",
    "androidx.compose.material3.AlertDialog",
    "androidx.compose.material3.TextButton",
]
for import_name in home_imports:
    line = f"import {import_name}"
    if line not in home_text:
        home_text = home_text.replace(
            "package com.birrflow.app.ui.screens\n",
            "package com.birrflow.app.ui.screens\n\n" + line + "\n",
            1
        )
state_anchor = """    val c = Bf.c
    val hide = LocalHide.current
"""
state_replacement = """    val c = Bf.c
    val hide = LocalHide.current
    var showCreator by remember { mutableStateOf(false) }
    val creatorMotion = rememberInfiniteTransition(label = "creator-badge")
    val creatorFloat by creatorMotion.animateFloat(
        initialValue = -2.5f, targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(1150), repeatMode = RepeatMode.Reverse),
        label = "creator-float"
    )
    val uriHandler = LocalUriHandler.current
"""
if state_anchor not in home_text:
    raise SystemExit("Home creator state anchor not found")
home_text = home_text.replace(state_anchor, state_replacement, 1)
ui_anchor = """        item { LedgerSwitch(ledger, { vm.ledger = it }) }
"""
creator_ui = """        item {
            GlassCard(
                Modifier.fillMaxWidth().graphicsLayer { translationY = creatorFloat },
                tilt = false, padding = 11.dp, onClick = { showCreator = true }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(c.income.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) { Text("✦", color = c.gold, fontSize = 19.sp) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("A little about the creator", "ስለ ፈጣሪው ትንሽ"), style = Tx.bodyBold, color = c.text)
                        Text("Natnael · Full-stack web developer", style = Tx.small, color = c.textDim)
                    }
                    Text("↗", style = Tx.h2, color = c.income)
                }
            }
        }
        if (showCreator) {
            item {
                AlertDialog(
                    onDismissRequest = { showCreator = false },
                    title = { Text("Built by Natnael", color = c.text) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Full-stack web developer", style = Tx.bodyBold, color = c.income)
                            Text(
                                "I build thoughtful digital experiences that turn useful ideas into simple, polished products. BirrFlow is one of those projects.",
                                style = Tx.body, color = c.textDim
                            )
                            Text("Portfolio: Natnael-personal-portfolioo.vercel.app", style = Tx.small, color = c.cyan)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            uriHandler.openUri("https://Natnael-personal-portfolioo.vercel.app")
                            showCreator = false
                        }) { Text("Visit portfolio") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showCreator = false }) { Text("Close") }
                    }
                )
            }
        }
        item { LedgerSwitch(ledger, { vm.ledger = it }) }
"""
if ui_anchor not in home_text:
    raise SystemExit("Home creator UI anchor not found")
home_text = home_text.replace(ui_anchor, creator_ui, 1)
home.write_text(home_text)

access = ROOT / "app/src/main/java/com/birrflow/app/ui/screens/AccountAccessScreen.kt"
access_text = access.read_text()
access_imports = [
    "androidx.compose.animation.core.animateFloatAsState",
    "androidx.compose.animation.core.spring",
    "androidx.compose.animation.core.tween",
    "androidx.compose.foundation.background",
    "androidx.compose.foundation.border",
    "androidx.compose.foundation.shape.CircleShape",
    "androidx.compose.ui.graphics.Brush",
    "androidx.compose.ui.graphics.graphicsLayer",
    "androidx.compose.ui.res.painterResource",
    "com.birrflow.app.R",
    "com.birrflow.app.ui.theme.LocalCinematic",
]
for import_name in access_imports:
    line = f"import {import_name}"
    if line not in access_text:
        access_text = access_text.replace(
            "package com.birrflow.app.ui.screens\n",
            "package com.birrflow.app.ui.screens\n\n" + line + "\n",
            1
        )
access_state_anchor = """    val c = Bf.c
    val last = store.lastAccount
"""
access_state_replacement = """    val c = Bf.c
    val cinematic = LocalCinematic.current
    val last = store.lastAccount
"""
if access_state_anchor not in access_text:
    raise SystemExit("Account access motion state anchor not found")
access_text = access_text.replace(access_state_anchor, access_state_replacement, 1)
old_logo = """    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🦁", modifier = Modifier.padding(top = 18.dp, bottom = 18.dp), style = Tx.display, color = c.income)
"""
new_logo = """    var error by remember { mutableStateOf<String?>(null) }
    var introReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { introReady = true }
    val logoRotation by animateFloatAsState(
        targetValue = if (introReady && cinematic) 0f else if (cinematic) -72f else 0f,
        animationSpec = tween(900),
        label = "negus-logo-rotation"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (introReady || !cinematic) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 180f),
        label = "negus-logo-scale"
    )

    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .padding(top = 18.dp, bottom = 18.dp)
                .size(112.dp)
                .graphicsLayer {
                    rotationY = logoRotation
                    scaleX = logoScale
                    scaleY = logoScale
                    cameraDistance = 14f * density
                }
                .background(
                    Brush.radialGradient(listOf(c.gold.copy(alpha = 0.28f), c.income.copy(alpha = 0.10f), androidx.compose.ui.graphics.Color.Transparent)),
                    CircleShape
                )
                .border(1.dp, Brush.sweepGradient(listOf(c.gold, c.income, c.cyan, c.gold)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.negus_launcher),
                contentDescription = "NEGUS lion emblem",
                modifier = Modifier.size(92.dp)
            )
        }
"""
if old_logo in access_text:
    access_text = access_text.replace(old_logo, new_logo, 1)
elif "Compact NEGUS / BirrFlow brand lockup" in access_text:
    # The custom NEGUS login/sign-up screen is already branded; preserve it.
    pass
else:
    raise SystemExit("Account access logo anchor not found; refusing partial edit")
access.write_text(access_text)


# Afaan Oromoo (standard Latin Qubee) language support.
settings_file = ROOT / "app/src/main/java/com/birrflow/app/data/SettingsStore.kt"
settings_text = settings_file.read_text()
settings_text = settings_text.replace("enum class AppLang { EN, AM }", "enum class AppLang { EN, AM, OM }")
settings_text = settings_text.replace("val amharic: Boolean get() = lang == AppLang.AM", "val amharic: Boolean get() = lang == AppLang.AM\n    val oromo: Boolean get() = lang == AppLang.OM")
settings_file.write_text(settings_text)

theme_file = ROOT / "app/src/main/java/com/birrflow/app/ui/theme/Theme.kt"
theme_text = theme_file.read_text()
theme_text = theme_text.replace(
    "val LocalAmharic = staticCompositionLocalOf { false }",
    "val LocalAmharic = staticCompositionLocalOf { false }\nval LocalOromo = staticCompositionLocalOf { false }"
)
old_tr = '''fun tr(en: String, am: String): String = if (LocalAmharic.current) am else en'''
new_tr = '''private val oromoUi = mapOf(
    "Home" to "Mana", "Activity" to "Sochii", "Insights" to "Xiinxala", "Plan" to "Karoora",
    "Settings" to "Qindaa'ina", "English" to "Ingiliffa", "አማርኛ" to "Afaan Oromoo",
    "Afaan Oromoo" to "Afaan Oromoo", "Choose your language" to "Afaan kee filadhu",
    "Language & look" to "Afaanii fi bifa", "My NEGUS profile" to "Piroofaayila NEGUS koo",
    "Switch account / Log out" to "Akkaawuntii jijjiiri / Ba'i",
    "Your profile and financial records stay on this phone." to "Piroofaayilli fi galmeen maallaqaa kee bilbila kana irratti qofa kuufama.",
    "Income" to "Galii", "Expense" to "Baasi", "Expenses" to "Baasiwwan",
    "Profit" to "Bu'aa", "Amount" to "Hanga", "Save" to "Olkaa'i", "Cancel" to "Dhiisi",
    "Back" to "Duubatti", "Search" to "Barbaadi", "All" to "Hunda", "Personal" to "Dhuunfaa",
    "Business" to "Daldala", "Student" to "Barataa", "Employee" to "Hojjetaa",
    "Today" to "Har'a", "Week" to "Torban", "Month" to "Ji'a", "Year" to "Waggaa",
    "All time" to "Yeroo hunda", "Add transaction" to "Daldala dabali",
    "Transaction" to "Daldala", "What was this for?" to "Kun maalif ture?",
    "Where did it come from?" to "Eessaa dhufe?", "Category name" to "Maqaa ramaddii",
    "No data to analyse yet" to "Ammaaf xiinxaluuf odeeffannoon hin jiru",
    "Nothing here yet" to "Ammaaf homtuu as hin jiru", "No matches" to "Walsimsiisaan hin jiru",
    "Monthly budget" to "Baajata ji'aa", "Category budgets" to "Baajata ramaddii",
    "Set" to "Qindeessi", "Edit" to "Gulaali", "Theme" to "Bifa",
    "System" to "Sirna", "Dark" to "Dukkana", "Light" to "Ifa",
    "Ethiopian calendar" to "Lakkoofsa Itoophiyaa", "Cinematic 3D effects" to "Miira sinimaa 3D",
    "Hide amounts" to "Hanga dhoksi", "Unlock" to "Bani", "Close" to "Cufi",
    "Visit portfolio" to "Poortifooliyoo daawwadhu", "Built by Natnael" to "Natnael kan ijaare",
    "Good morning" to "Akkam bulte", "Good afternoon" to "Akkam oolte", "Good evening" to "Akkam galgala",
    "Know where every birr goes." to "Birriin hundi eessa akka deemu beeki.",
    "Where your money goes" to "Maallaqni kee eessa akka deemu",
    "Savings rate" to "Sadarkaa qusannaa", "Spending" to "Baasi",
    "No income in this period" to "Yeroo kana galiin hin jiru",
    "Set a monthly limit" to "Daangaa ji'aa qindeessi",
    "Tap to choose how much you want to spend each month." to "Ji'atti hammam baasuu akka barbaaddu filachuuf tuqi."
)
@Composable
@ReadOnlyComposable
fun tr(en: String, am: String): String = when {
    LocalOromo.current -> oromoUi[en] ?: en
    LocalAmharic.current -> am
    else -> en
}'''
if old_tr not in theme_text:
    raise SystemExit("Translation function anchor not found")
theme_text = theme_text.replace(old_tr, new_tr, 1)
theme_text = theme_text.replace("@Composable\\n@ReadOnlyComposable\\nprivate val oromoUi = mapOf(", "private val oromoUi = mapOf(", 1)
theme_text = theme_text.replace("""@Composable
@ReadOnlyComposable
private val oromoUi""", "private val oromoUi")
theme_text = theme_text.replace(
    "    amharic: Boolean,\n    cinematic: Boolean,",
    "    amharic: Boolean,\n    oromo: Boolean,\n    cinematic: Boolean,"
)
theme_text = theme_text.replace(
    "        LocalAmharic provides amharic,",
    "        LocalAmharic provides amharic,\n        LocalOromo provides oromo,"
)
theme_file.write_text(theme_text)

main_file = ROOT / "app/src/main/java/com/birrflow/app/MainActivity.kt"
main_text = main_file.read_text()
main_text = main_text.replace(
    "BirrFlowTheme(s.theme, s.amharic, s.cinematic, s.hideAmounts, s.ethiopianCalendar)",
    "BirrFlowTheme(s.theme, s.amharic, s.oromo, s.cinematic, s.hideAmounts, s.ethiopianCalendar)"
)
main_file.write_text(main_text)

for relative in [
    "app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt",
    "app/src/main/java/com/birrflow/app/ui/screens/OnboardingScreen.kt",
]:
    f = ROOT / relative
    t = f.read_text()
    t = t.replace(
        'listOf("English", "አማርኛ"), if (s.lang == AppLang.AM) 1 else 0,\n                    { i -> vm.updateSettings { it.copy(lang = if (i == 1) AppLang.AM else AppLang.EN) } },',
        'listOf("English", "አማርኛ", "Afaan Oromoo"), when (s.lang) { AppLang.AM -> 1; AppLang.OM -> 2; else -> 0 },\n                    { i -> vm.updateSettings { it.copy(lang = when (i) { 1 -> AppLang.AM; 2 -> AppLang.OM; else -> AppLang.EN }) } },'
    )
    f.write_text(t)


# Ensure both language pickers expose all three options regardless of source indentation.
import re as _re
for relative in [
    "app/src/main/java/com/birrflow/app/ui/screens/SettingsScreen.kt",
    "app/src/main/java/com/birrflow/app/ui/screens/OnboardingScreen.kt",
]:
    f = ROOT / relative
    t = f.read_text()
    t = _re.sub(
        r'listOf\("English", "አማርኛ"\),\s*if \(s\.lang == AppLang\.AM\) 1 else 0,\s*\{ i -> vm\.updateSettings \{ it\.copy\(lang = if \(i == 1\) AppLang\.AM else AppLang\.EN\) \} \},',
        'listOf("English", "አማርኛ", "Afaan Oromoo"), when (s.lang) { AppLang.AM -> 1; AppLang.OM -> 2; else -> 0 },\n                            { i -> vm.updateSettings { it.copy(lang = when (i) { 1 -> AppLang.AM; 2 -> AppLang.OM; else -> AppLang.EN }) } },',
        t
    )
    f.write_text(t)
