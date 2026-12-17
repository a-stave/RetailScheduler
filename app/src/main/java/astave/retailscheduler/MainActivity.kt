package astave.retailscheduler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import astave.retailscheduler.ui.MainAppNavigation
import astave.retailscheduler.ui.theme.RetailSchedulerTheme
import astave.retailscheduler.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RetailSchedulerTheme {
                MainAppNavigation(viewModel = viewModel)
            }
        }
    }
}
