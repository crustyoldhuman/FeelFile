package com.example.feelfile.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feelfile.R
import com.example.feelfile.ui.theme.FeelFileTheme

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onFileFeelsClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onSetRemindersClick: () -> Unit,
    fileFeelsContent: @Composable (Modifier) -> Unit,
    historyContent: @Composable (Modifier) -> Unit,
    remindersContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val swirlPauseController = remember { SwirlPauseController() }

    CompositionLocalProvider(LocalSwirlPauseController provides swirlPauseController) {
        Box(modifier = modifier.fillMaxSize()) {
            SwirlBackground(modifier = Modifier.fillMaxSize())

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) { innerPadding ->
            AnimatedContent(
                targetState = uiState.activeDestination,
                transitionSpec = {
                    val transition = when {
                        initialState == HomeDestination.HOME && targetState != HomeDestination.HOME -> {
                            (slideInHorizontally(
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                initialOffsetX = { (it * 0.16f).toInt() }
                            ) + fadeIn(tween(260, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                        targetOffsetX = { -(it * 0.08f).toInt() }
                                    ) + fadeOut(tween(180)))
                        }
                        targetState == HomeDestination.HOME && initialState != HomeDestination.HOME -> {
                            (slideInHorizontally(
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                initialOffsetX = { -(it * 0.10f).toInt() }
                            ) + fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                                        targetOffsetX = { (it * 0.16f).toInt() }
                                    ) + fadeOut(tween(180)))
                        }
                        else -> {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        }
                    }
                    transition.using(SizeTransform(clip = false))
                },
                label = "HomeDestinationTransition"
            ) { destination ->
                when (destination) {
                    HomeDestination.HOME -> {
                        HomeContent(
                            title = uiState.title,
                            onFileFeelsClick = onFileFeelsClick,
                            onViewHistoryClick = onViewHistoryClick,
                            onSetRemindersClick = onSetRemindersClick,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                    HomeDestination.FILE_FEELS -> {
                        fileFeelsContent(Modifier.padding(innerPadding))
                    }
                    HomeDestination.HISTORY -> {
                        historyContent(Modifier.padding(innerPadding))
                    }
                    HomeDestination.REMINDERS -> {
                        remindersContent(Modifier.padding(innerPadding))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HomeContent(
    title: String,
    onFileFeelsClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onSetRemindersClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = if (isSystemInDarkTheme()) Color.White else Color.Black
        )

        val buttonShape = RoundedCornerShape(12.dp)
        val buttonTextStyle = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onFileFeelsClick,
            shape = buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_file_cabinet),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "File your Feels",
                style = buttonTextStyle
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onViewHistoryClick,
            shape = buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_folder_search),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "View History",
                style = buttonTextStyle
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onSetRemindersClick,
            shape = buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_alarm_clock),
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Set Reminders",
                style = buttonTextStyle
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    FeelFileTheme {
        HomeScreen(
            uiState = HomeUiState(),
            onFileFeelsClick = {},
            onViewHistoryClick = {},
            onSetRemindersClick = {},
            fileFeelsContent = {},
            historyContent = {},
            remindersContent = {}
        )
    }
}