package dev.tiffin.app

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tiffin.app.data.*
import dev.tiffin.app.domain.*
import dev.tiffin.app.ui.*
import java.io.File
import kotlinx.coroutines.Dispatchers

class KitchenViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    val presenter = Presenter(
        viewModelScope,
        JsonCatalogue { app.assets.open("kitchens.json").bufferedReader() },
        Membership(FileAccountStore(File(app.filesDir, "membership"))),
        LogcatAnalytics, Dispatchers.IO,
        saved["started"] ?: false, saved["kitchen"],
        saved.get<String>("offer")?.let { Trigger.valueOf(it) },
        checkpoint = {
            saved["started"] = true
            saved["kitchen"] = it.selected
            saved["offer"] = it.offer?.name
        }
    )
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<KitchenViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val actions = model.presenter
            val screen = actions.screens.collectAsStateWithLifecycle().value
            BackHandler(screen.offer != null || screen.selected != null) { actions.back() }
            Box(Modifier.safeDrawingPadding()) { Tiffin(screen, actions) }
        }
    }
}
