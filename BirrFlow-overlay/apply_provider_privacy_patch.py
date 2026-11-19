from pathlib import Path
p = Path("app/src/main/java/com/birrflow/app/ui/screens/InsightsScreen.kt")
s = p.read_text()
if "import com.birrflow.app.ui.theme.LocalHide" not in s:
    s = s.replace("package com.birrflow.app.ui.screens\n", "package com.birrflow.app.ui.screens\n\nimport com.birrflow.app.ui.theme.LocalHide\n", 1)
s = s.replace("    val am = LocalAmharic.current\n", "    val am = LocalAmharic.current\n    val hideAmounts = LocalHide.current\n", 1)
s = s.replace("Fmt.compact(stat.incomeMinor)", "Fmt.compact(stat.incomeMinor, hideAmounts)")
s = s.replace("Fmt.compact(stat.expenseMinor)", "Fmt.compact(stat.expenseMinor, hideAmounts)")
s = s.replace("Fmt.compact(stat.netMinor)", "Fmt.compact(stat.netMinor, hideAmounts)")
p.write_text(s)
