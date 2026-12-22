package pl.st1rex.blackbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import zed.rainxch.rikkaui.foundation.RikkaPalettes
import zed.rainxch.rikkaui.foundation.RikkaTheme

class MainActivity : ComponentActivity() {
    /** Displays the app name using the dark RikkaUI palette. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RikkaTheme(colors = RikkaPalettes.ZincDark) {
                Box(
                    modifier = Modifier.fillMaxSize().background(RikkaTheme.colors.background),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = stringResource(R.string.app_name),
                        style = TextStyle(
                            color = RikkaTheme.colors.onBackground,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp,
                        ),
                    )
                }
            }
        }
    }
}
