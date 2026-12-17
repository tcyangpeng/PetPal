package com.tcyangpeng.petpal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tcyangpeng.petpal.ui.HomeScreen
import com.tcyangpeng.petpal.ui.OnboardingScreen
import com.tcyangpeng.petpal.ui.PetPalTheme
import com.tcyangpeng.petpal.ui.PetViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PetPalTheme {
                val vm: PetViewModel = viewModel()
                PetPalApp(vm)
            }
        }
    }
}

@Composable
fun PetPalApp(vm: PetViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // 回到前台时立即补算离线期间的变化
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.tick()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (state == null) {
        OnboardingScreen(onStart = { species, name -> vm.startGame(species, name) })
    } else {
        HomeScreen(vm)
    }
}
