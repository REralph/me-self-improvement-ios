"""Copies the rules and screens this app shares with ME for Android into app/src/shared/kotlin.
Usage: python tools/sync_from_android.py <checkout of me-self-improvement-android>
The files stay as they are apart from the few edits in PATCHES (each must match, or the script stops)."""
import re
import shutil
import sys
from pathlib import Path

ANDROID = Path(sys.argv[1]) / "app/src/main/java/com/example/a2"
APP = Path(__file__).resolve().parents[1] / "app/src"
OUT = APP / "shared/kotlin/com/example/a2"
TESTS = Path(sys.argv[1]) / "app/src/test/java/com/example/a2"
TESTS_OUT = APP / "sharedTest/kotlin/com/example/a2"
# Tests of what this app does not have: the link to the PC, the voice assistant, the live UV forecast, the notification settings.
NO_TESTS = {"AddedSupplementsPhoneTest", "CareRepositoryTest", "DesktopLinkTest", "DreamEditTest", "HabitParityGoldenTest", "LinkEditRulesTest", "LinkHelloTest",
            "ExampleUnitTest", "LinkPusherTest", "LinkStatusTest", "NotificationSettingsTest", "PairingAndChangesTest", "ScoringRulesPhoneTest", "UvForecastTest", "VoiceAssistantTest", "VoiceCommandTest"}
# Tests that only check how the Android project's own source files are written.
NO_TESTS |= {"CalendarPointsWiringTest", "CalendarScrollWiringTest", "DayLightTest"}

FOLDERS = ["care", "vitality", "ui/vitality", "ui/calendar", "ui/theme", "ui/dreams", "ui/habits"]
DATA = """CalendarEmojis CalendarEvent CalendarEventCompletion CalendarExtrasRepository CalendarInformationSettings
CalendarInformationSettingsRepository CustomHabit CustomHabitCheckIn CustomHabitDao CustomHabitLastLogged CustomHabitLog
CustomHabitRepository CustomHabitTotalCount DailyRoutine DayOffCountdown Dream DreamDao DreamRepository EventDao EventRepository HabitNote
HabitNoteDao HabitNoteRepository HabitSeeds LastNight RecurringTask RecurringTaskCompletion RecurringTaskDao RecurringTaskRepository
RecurringTaskScheduling SmartDays StreakDesignation TimeLeft WorkShifts DeveloperSettingsRepository
DayOffCountdownRepository LifeSettingsRepository""".split()
OTHER = ["link/LinkProtocol.kt", "link/LinkChangeLog.kt", "ui/menu/SidePanel.kt"]
# Written again for the iPhone in app/src/platform (the UV forecast needs the PC, the clipboard and the blur are Android's own), or not needed.
SKIP = {"care/UvForecast.kt", "ui/dreams/DreamClipboardAccess.kt", "ui/theme/NeonFrame.kt", "ui/calendar/PhoneLinkButton.kt", "ui/theme/RetroPhone.kt"}


def sub(old, new, count=1):
    def edit(text, name):
        if text.count(old) != count:
            raise SystemExit(f"{name}: expected {count} x {old[:70]!r}, found {text.count(old)}")
        return text.replace(old, new)
    return edit


def rx(pattern, new, flags=0):
    def edit(text, name):
        text, n = re.subn(pattern, new, text, flags=flags)
        if not n:
            raise SystemExit(f"{name}: nothing matches {pattern[:70]!r}")
        return text
    return edit


def no_import(*names):
    def edit(text, name):
        for n in names:
            line = f"import {n}\n"
            if text.count(line) != 1:
                raise SystemExit(f"{name}: no single import of {n}")
            text = text.replace(line, "")
        return text
    return edit


D = re.S
OBSERVER = ("android.database.ContentObserver", "android.os.Handler", "android.os.Looper")

# The records are saved as JSON here, so the tables' classes are marked serializable.
SAVED = {f"data/{n}.kt": [rx(r"@Entity\(", "@kotlinx.serialization.Serializable\n@Entity(")] for n in
         ("CalendarEvent", "CalendarEventCompletion", "CustomHabit", "CustomHabitCheckIn", "CustomHabitLog", "Dream", "HabitNote",
          "RecurringTask", "RecurringTaskCompletion")}

PATCHES = {
    **SAVED,
    # Android asks another app for the work times; on the iPhone they are handed over (platform/.../data/FourthBetterShifts.kt).
    "data/WorkShifts.kt": [no_import("android.content.Context", "android.net.Uri"), rx(r"\n/\*\*(?:(?!\*/).)*\*/\nobject FourthBetterShifts \{.*\Z", "", D)],
    "ui/calendar/CalendarViewModel.kt": [
        no_import(*OBSERVER),
        rx(r"    private val workScheduleObserver = .*?\n    \}\n\n", "", D),
        rx(r"        runCatching \{\n +getApplication<Application>\(\)\.contentResolver\.register.*?\n        \}\n", "", D),
        rx(r"    override fun onCleared\(\) \{.*?\n    \}\n\n", "", D),
        rx(r" +viewModelScope\.launch \{ repository\.seedIfEmpty\(\) \}\n", ""),
    ],
    "ui/calendar/DayOffCountdownScreen.kt": [
        no_import(*OBSERVER),
        rx(r"    private val observer = .*?\n    \}\n\n", "", D),
        rx(r"        runCatching \{ application\.contentResolver\.register[^\n]*\n", ""),
        rx(r"\n    override fun onCleared\(\) \{.*?\n    \}\n", "", D),
    ],
    # No link to the PC yet, so nothing to tell it and no phone button on the top row.
    "care/CareRepository.kt": [no_import("com.example.a2.link.DesktopLinkHost"), sub(", onOwnChange = { DesktopLinkHost.careChanged(app) }", "")],
    "ui/calendar/JournalHost.kt": [no_import("com.example.a2.link.DesktopLinkHost"), rx(r" +DesktopLinkHost\.careChanged\(context\)[^\n]*\n", "")],
    "ui/calendar/CalendarTopBar.kt": [
        rx(r"    phoneConnected: Boolean,\n    onPhoneLink: \(\) -> Unit,\n", ""),
        rx(r" +PhoneLinkButton\([^\n]*\n", ""),
    ],
    # The first events come from a file inside the Android app; this one starts empty.
    "data/EventRepository.kt": [rx(r"\n    suspend fun seedIfEmpty\(\) \{.*?\n    \}\n", "", D)],
    # The companion's drawn poses are not part of the public app: its face is an emoji.
    "ui/calendar/VitalityCard.kt": [
        no_import("android.content.res.AssetManager", "android.graphics.BitmapFactory", "androidx.compose.ui.graphics.asImageBitmap"),
        sub("AssetPoseSource(context.assets)", "NoPoses"),
        rx(r"/\*\* The saved poses in the app's assets [^\n]*\nprivate class AssetPoseSource.*?\n\}\n",
           "private object NoPoses : PoseSource {\n    override fun manifest(): String? = null\n    override fun sheet(name: String): ImageBitmap? = null\n}\n", D),
    ],
    # Java's self-emptying map, written out.
    "ui/vitality/PoseAvatar.kt": [
        rx(r"object : LinkedHashMap<String, ImageBitmap>\(16, 0\.75f, true\) \{\n.*?\n    \}\n", "LinkedHashMap<String, ImageBitmap>()\n", D),
        sub("{ sheets[clip.sheet] }?.let { return it }", "{ sheets.remove(clip.sheet)?.also { sheets[clip.sheet] = it } }?.let { return it }"),
        sub("{ sheets[clip.sheet] = loaded }", """{
            sheets[clip.sheet] = loaded
            while (sheets.size > MAX_SHEETS) sheets.remove(sheets.keys.first()) // the one unused for longest
        }"""),
    ],
    # These two pages are taller than an iPhone, and their Cancel and Save were left without any room: now the middle gives way instead.
    **{f"ui/calendar/{n}.kt": [sub("(modifier = Modifier.verticalScroll(rememberScrollState())", "(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())")]
       for n in ("EventDialog", "TaskDialog")},
    # The iPhone's letters are wider: on most models today's number and its points only fit side by side without the small "pts".
    "ui/calendar/DayCellBody.kt": [sub("internal val DAY_CELL_NARROW_WIDTH: Dp = 42.dp", "internal val DAY_CELL_NARROW_WIDTH: Dp = 58.dp")],
    # The training days come from the workout habit: this app has no gym page yet.
    "ui/calendar/CareCards.kt": [
        rx(r"AppDatabase\.getInstance\(context\)\.gymDao\(\)\.sessionsFull\(\)\n[^\n]*\n", "AppDatabase.getInstance(context).trainedDays()\n"),
    ],
    "ui/calendar/CalendarScreen.kt": [
        no_import("android.widget.Toast", "com.example.a2.link.DesktopLinkHost", "com.example.a2.link.linkConnected", "com.example.a2.ui.insights.AiInsightsViewModel",
                  "com.example.a2.ui.insights.EditPromptDialog", "androidx.compose.ui.platform.LocalClipboardManager", "androidx.compose.ui.platform.LocalContext",
                  "androidx.compose.ui.text.AnnotatedString"),
        rx(r"    onNavigateToSettings: \(\) -> Unit = \{\},\n    onNavigateToGym: \(\) -> Unit = \{\},\n", ""),
        sub("    onNavigateToDesktopLink: () -> Unit = {},\n", "    onNavigateToTasks: () -> Unit = {},\n    onNavigateToHistory: () -> Unit = {},\n    startPage: Int = 0,\n"),
        sub("rememberPagerState(pageCount = { 2 })", "rememberPagerState(initialPage = startPage, pageCount = { 2 })"),
        rx(r"    // Whether the phone is connected to the PC [^\n]*\n    val linkState by [^\n]*\n", ""),
        rx(r"    val phoneConnected = [^\n]*\n", ""),
        rx(r" +phoneConnected = phoneConnected,\n +onPhoneLink = onNavigateToDesktopLink,\n", ""),
        rx(r"    var showEditPromptDialog by [^\n]*\n", ""),
        rx(r"    val aiInsightsViewModel: .*?    val context = LocalContext\.current\n", "", D),
        rx(r"    if \(showEditPromptDialog\) \{.*?\n    \}\n\n", "", D),
        rx(r"AppMenuDrawerContent\(\n.*?\n {20}\)\n", """AppMenuDrawerContent(
                        drawerState = drawerState,
                        width = width,
                        onOpen = { open ->
                            coroutineScope.launch { drawerState.close() }
                            open()
                        },
                        onManageHabits = onNavigateToManageHabits,
                        onTasks = onNavigateToTasks,
                        onHistory = onNavigateToHistory,
                    )
""", D),
    ],
}


def for_this_app(test):
    """A test file without the tests that read the Android project's source text, and without what an iPhone hasn't got (files on a disk) where it isn't used."""
    kept, block = [], None
    for line in test.split("\n"):
        if block is None and line.startswith("    @Test"):
            block = []
        if block is None:
            kept.append(line)
            continue
        block.append(line)
        if line == "    }" or (len(block) == 1 and line.endswith("}")):
            if "src/main/java" not in "\n".join(block):
                kept += block
            block = None
    text = "\n".join(kept + (block or []))
    text = text.replace("""    private val dir: File = Files.createTempDirectory("a2-vit").toFile()
    private val file = File(dir, "vitamins.json")

    @AfterTest fun cleanUp() {
        dir.deleteRecursively()
    }

""", "")
    for name in ("java.io.File", "java.nio.file.Files", "kotlin.test.AfterTest"):
        if not re.search(rf"\b{name.split('.')[-1]}\b", text.replace(f"import {name}\n", "")):
            text = text.replace(f"import {name}\n", "")
    return text


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    names = OTHER + [f"data/{n}.kt" for n in DATA]
    for folder in FOLDERS:
        names += [f"{folder}/{p.name}" for p in sorted((ANDROID / folder).glob("*.kt"))]
    names = [n for n in names if n not in SKIP]
    for name in names:
        text = (ANDROID / name).read_bytes().decode("utf-8").replace("\r\n", "\n")
        for edit in PATCHES.get(name, []):
            text = edit(text, name)
        out = OUT / name
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(text.encode("utf-8"))
    unused = set(PATCHES) - set(names)
    if unused:
        raise SystemExit(f"edits for files that are not copied: {sorted(unused)}")
    shutil.rmtree(TESTS_OUT, ignore_errors=True)
    tests = [p for p in sorted(TESTS.rglob("*.kt")) if p.stem not in NO_TESTS]
    for p in tests:
        out = TESTS_OUT / p.relative_to(TESTS)
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(for_this_app(p.read_bytes().decode("utf-8").replace("\r\n", "\n")).encode("utf-8"))
    print(f"copied {len(tests)} test files")
    print(f"copied {len(names)} files, edited {sum(n in PATCHES for n in names)}")


main()
