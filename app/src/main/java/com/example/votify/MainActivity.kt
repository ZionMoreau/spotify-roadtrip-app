package com.example.votify

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.example.votify.ui.theme.MainViewModel
import com.example.votify.ui.theme.VotifyTheme
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse
import androidx.compose.foundation.layout.offset


sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Home : Screen("home")
    object Roadtrip: Screen("roadtrip")
    object Settings : Screen("settings")
    object HostScreen : Screen("host")
}

class MainActivity : ComponentActivity() {
    private lateinit var mainViewModel: MainViewModel
    private val clientId = "e5b22fa20862410c8fc200da29271807"
    private val redirectUrl = "votify://callback"

    companion object {
        private const val AUTH_TOKEN_REQUEST_CODE = 1337
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory)
            mainViewModel = vm
            val navController = rememberNavController()
            val isLoggedIn by vm.isLoggedIn

            val isDarkMode by vm.isDarkMode

            LaunchedEffect(isLoggedIn) {
                if (isLoggedIn) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            }

            VotifyTheme(darkTheme = isDarkMode) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    VotifyNavHost(
                        navController = navController,
                        viewModel = vm,
                        onLoginClick = { requestLogin() },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    @Deprecated("This method has been deprecated in favor of using the Activity Result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == AUTH_TOKEN_REQUEST_CODE) {
            val response = AuthorizationClient.getResponse(resultCode, data)
            if (response.type == AuthorizationResponse.Type.TOKEN) {
                mainViewModel.onLoggedIn(response.accessToken)
            }
        }
    }

    private fun requestLogin() {
        val builder = AuthorizationRequest.Builder(
            clientId,
            AuthorizationResponse.Type.TOKEN,
            redirectUrl
        )
        builder.setScopes(arrayOf(
            "streaming", 
            "user-read-playback-state", 
            "user-modify-playback-state", 
            "playlist-modify-public"
        ))
        val request = builder.build()
        AuthorizationClient.openLoginActivity(this, AUTH_TOKEN_REQUEST_CODE, request)
    }
}

@Composable
fun VotifyNavHost(
    navController: NavHostController,
    viewModel: MainViewModel,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController, 
        startDestination = Screen.Login.route,
        modifier = modifier
    ) {
        composable(Screen.Login.route) {
            LoginCard(onClick = onLoginClick)
        }
        composable(Screen.Home.route) {
            HomeScreen(viewModel = viewModel,
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                onHostClick = {
                    navController.navigate(Screen.HostScreen.route)
                }
            )
        }
        composable(Screen.HostScreen.route) {
            HostScreen(viewModel = viewModel,
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.Roadtrip.route) {
            RoadtripScreen(viewModel = viewModel)
        }
        composable(Screen.Settings.route) {
            SettingsScreen(viewModel = viewModel,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
fun LoginCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Welcome to Votify!", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onClick) {
            Text(text = "Login with Spotify")
        }
    }
}

@Composable
fun RoadtripScreen(viewModel: MainViewModel){
    val track by viewModel.currentTrack

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (track != null) {
            AsyncImage(
                model = track!!.album.images.firstOrNull()?.url,
                contentDescription = "Album Cover",
                modifier = Modifier.size(300.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = track!!.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = track!!.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium
            )

        } else {
            Text(text = "Waiting for music", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun HomeScreen(viewModel: MainViewModel, onSettingsClick: () -> Unit, onHostClick: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Settings")
        }
    }

    val track by viewModel.currentTrack
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(64.dp))

        Text(
            text="Votify",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (track != null) {
            AsyncImage(
                model = track!!.album.images.firstOrNull()?.url,
                contentDescription = "Album Cover",
                modifier = Modifier.size(300.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = track!!.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = track!!.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium
            )

        } else {
            Text(text = "Waiting for music", style = MaterialTheme.typography.bodyLarge)
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            LargeActionButton(
                title = "Start Roadtrip",
                subtitle = "Host the session",
                icon = Icons.Default.Add,
                onClick = onHostClick
            )

            LargeActionButton(
                title = "Join Roadtrip",
                subtitle = "Join with a code",
                icon = Icons.Default.Search
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val playlists by viewModel.userPlaylists
    val selectedPlaylist by viewModel.defaultPlaylist
    val sheetState = rememberModalBottomSheetState()
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchUserPlaylist()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(64.dp))

        Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(24.dp))

        LargeActionButton(
            title = "Dark Mode",
            subtitle = if (viewModel.isDarkMode.value) "On" else "Off",
            icon = if (viewModel.isDarkMode.value) Icons.Default.Add else Icons.Default.Search,
            onClick = { viewModel.toggleTheme() }
        )

        Spacer(modifier = Modifier.height(24.dp))

        LargeActionButton(
            title = "Default Roadtrip Playlist",
            subtitle = selectedPlaylist?.name ?: "Select a playlist",
            icon = Icons.Default.Search, // Replace with a list icon
            onClick = { showSheet = true }
        )

        if (showSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp)
                ) {
                    item {
                        Text(
                            text = "Select a playlist",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }
                    items(playlists) { playlist ->
                        PlaylistRow(
                            playlist = playlist,
                            isSelected = playlist.id == selectedPlaylist?.id,
                            onSelect = {
                                viewModel.selectPlaylist(playlist)
                                showSheet = false
                            }
                        )
                    }
                }
            }
        }


    }
}

@Composable
fun HostScreen(viewModel: MainViewModel, onSettingsClick: () -> Unit, onBack: () -> Unit) {
    val roomId = viewModel.activeRoomId ?: remember { generateRoomId() }
    var showRoomId by remember {mutableStateOf(false)}
    val context = LocalContext.current
    var isLiked by remember {mutableStateOf(false);}
    var isDisliked by remember {mutableStateOf(false);}

    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Settings")
        }
    }


    val track by viewModel.currentTrack

    LaunchedEffect(track?.name) {
        isLiked = false
        isDisliked = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(64.dp))

        Text(
            text= if(showRoomId) roomId else "Roadtrip",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable {
                showRoomId = !showRoomId
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (track != null) {
            AsyncImage(
                model = track!!.album.images.firstOrNull()?.url,
                contentDescription = "Album Cover",
                modifier = Modifier.size(300.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = track!!.name, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = track!!.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        isDisliked = true
                        isLiked = false
                        viewModel.vote(context, roomId, false)
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if(isDisliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = "Thumbs Down",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                IconButton(
                    onClick = {
                        isDisliked = false
                        isLiked = true
                        viewModel.vote(context, roomId, true)
                    },
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Thumbs Down",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

        } else {
            Text(text = "Waiting for music", style = MaterialTheme.typography.bodyLarge)
        }

        Spacer(modifier = Modifier.height(24.dp))

    }


}

@Composable
fun PlaylistRow(
    playlist: Playlist,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable() { onSelect() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = playlist.images?.firstOrNull()?.url,
            contentDescription = "Playlist Image",
            modifier = Modifier.size(40.dp).clip(MaterialTheme.shapes.small)
        )
    Spacer(modifier = Modifier.width(16.dp))
    Text(
        text = playlist.name,
        modifier = Modifier.weight(1f),
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    )
    if (isSelected) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Selected",
            tint = MaterialTheme.colorScheme.primary
        )
    }
    }
}


@Composable
fun LargeActionButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit = {}
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun VoteBar(likes: Int, dislikes: Int) {
    val total = likes + dislikes
    val percentage = if (total > 0) likes.toFloat() / total else 0.5f

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Gray.copy(alpha = 0.2f))
        ) {
            Row(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .weight(1f - percentage)
                        .fillMaxHeight()
                        .background(Color.Red)
                )
                Box(
                    Modifier
                        .weight(percentage)
                        .fillMaxHeight()
                        .background(Color.Blue)
                )
            }

            Box(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .align(Alignment.CenterStart)
                    .offset(x = (this.maxWidth * (1f - percentage)) - (6.dp))
                    .background(Color.White, CircleShape)
            )
        }
    }
}

fun generateRoomId() : String {
    val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ123456790"
    return (1..5).map {chars.random()}.joinToString("")
}
