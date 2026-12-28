package me

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a2.ui.calendar.CalendarHistoryScreen
import com.example.a2.ui.calendar.CalendarScreen
import com.example.a2.ui.calendar.CalendarViewModel
import com.example.a2.ui.calendar.DayOffCountdownViewModel
import com.example.a2.ui.calendar.LifeScreen
import com.example.a2.ui.calendar.ManageTasksScreen
import com.example.a2.ui.calendar.ManageTasksViewModel
import com.example.a2.ui.dreams.DreamViewModel
import com.example.a2.ui.dreams.DreamsHomeScreen
import com.example.a2.ui.dreams.RecordDreamScreen
import com.example.a2.ui.habits.HabitNotesScreen
import com.example.a2.ui.habits.HabitNotesViewModel
import com.example.a2.ui.habits.ManageHabitsScreen
import com.example.a2.ui.habits.ManageHabitsViewModel
import com.example.a2.ui.theme.A2Theme
import com.example.a2.ui.theme.GlassPageHeader
import com.example.a2.ui.theme.StarfieldBackground
import kotlin.reflect.KClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** What the shared files are handed where Android hands them its application. */
object MeApplication : Application()

/** Short messages ("Dream copied"), shown at the bottom for a moment. */
object Messages {
    class Message(val text: String)
    private val _latest = MutableStateFlow<Message?>(null)
    val latest: StateFlow<Message?> = _latest
    fun show(text: String) { _latest.value = Message(text) }
}

enum class Tab(val emoji: String, val label: String) { CALENDAR("📅", "Calendar"), DREAMS("🌙", "Dreams"), LIFE("⏳", "Life") }

private sealed interface Page {
    data object Habits : Page
    data object Notes : Page
    data object Tasks : Page
    data object History : Page
    data class RecordDream(val dreamId: Long, val day: Long) : Page
}

/** [start]: the tab it opens on; with [vitality] the calendar's lower part opens on the score instead of the day. */
@Composable
fun MeApp(start: Tab = Tab.CALENDAR, vitality: Boolean = false, animate: Boolean = true) {
    LaunchedEffect(Unit) { StarterHabits.addOnce() }
    A2Theme {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            StarfieldBackground(animate = animate)
            Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                Models { Pages(start, if (vitality) 1 else 0) }
            }
            MessageBar()
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Pages(start: Tab, startPage: Int) {
    var tab by remember { mutableStateOf(start) }
    val opened = remember { mutableStateListOf<Page>() }
    val kept = rememberSaveableStateHolder()
    fun back() { opened.removeLastOrNull() }
    // On the iPhone this is the swipe from the left edge.
    BackHandler(enabled = opened.isNotEmpty()) { back() }

    AnimatedContent(
        targetState = opened.lastOrNull(),
        transitionSpec = {
            if (targetState != null) (slideInHorizontally { it } + fadeIn()) togetherWith fadeOut() else fadeIn() togetherWith (slideOutHorizontally { it } + fadeOut())
        },
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
    ) { page ->
        when (page) {
            null -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    kept.SaveableStateProvider(tab.name) {
                        when (tab) {
                            Tab.CALENDAR -> CalendarScreen(
                                onNavigateToManageHabits = { opened += Page.Habits },
                                onNavigateToHabitNotes = { opened += Page.Notes },
                                onNavigateToTasks = { opened += Page.Tasks },
                                onNavigateToHistory = { opened += Page.History },
                                startPage = startPage,
                            )
                            Tab.DREAMS -> DreamsHomeScreen(onRecordDream = { dreamId, day -> opened += Page.RecordDream(dreamId, day) })
                            Tab.LIFE -> LifeScreen(viewModel = viewModel<CalendarViewModel>())
                        }
                    }
                }
                TabBar(tab) { tab = it }
            }
            Page.Habits -> Models { ManageHabitsScreen(onBack = ::back) }
            Page.Notes -> Column(Modifier.fillMaxSize()) {
                GlassPageHeader(title = "Habit notes", onBack = ::back)
                Models { HabitNotesScreen() }
            }
            Page.Tasks -> Models { ManageTasksScreen(onBack = ::back) }
            Page.History -> CalendarHistoryScreen(onBack = ::back)
            is Page.RecordDream -> Models { RecordDreamScreen(dreamId = page.dreamId, defaultDateEpochDay = page.day, onBack = ::back) }
        }
    }
}

@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tab.entries.forEach { tab ->
                val on = tab == selected
                Surface(
                    onClick = { onSelect(tab) },
                    shape = CircleShape,
                    color = if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else Color.Transparent,
                    modifier = Modifier.size(44.dp).semantics { contentDescription = tab.label },
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(tab.emoji, fontSize = 20.sp, modifier = Modifier.alpha(if (on) 1f else 0.6f)) }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.MessageBar() {
    val message by Messages.latest.collectAsState()
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        shown = true
        delay(2_200)
        shown = false
    }
    AnimatedVisibility(shown, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = 72.dp)) {
        Surface(shape = RoundedCornerShape(50), color = Color(0xF0303036), contentColor = Color.White) {
            Text(message?.text.orEmpty(), modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
        }
    }
}

/** Gives [content] view models of its own, which end when it leaves the screen. */
@Composable
private fun Models(content: @Composable () -> Unit) {
    val owner = remember { ModelOwner() }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}

private class ModelOwner : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
    override val viewModelStore = ViewModelStore()
    override val defaultViewModelProviderFactory: ViewModelProvider.Factory = ModelFactory
}

/** Android can make a view model from its class alone; here each has to be named. */
private object ModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: KClass<T>, extras: CreationExtras): T = when (modelClass) {
        CalendarViewModel::class -> CalendarViewModel(MeApplication)
        DayOffCountdownViewModel::class -> DayOffCountdownViewModel(MeApplication)
        ManageTasksViewModel::class -> ManageTasksViewModel(MeApplication)
        DreamViewModel::class -> DreamViewModel(MeApplication)
        HabitNotesViewModel::class -> HabitNotesViewModel(MeApplication)
        ManageHabitsViewModel::class -> ManageHabitsViewModel(MeApplication)
        else -> error("No view model for $modelClass")
    } as T
}
