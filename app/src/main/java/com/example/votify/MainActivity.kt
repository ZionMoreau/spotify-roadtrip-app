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
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextAlign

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
    val context = LocalContext.current
    val toastMessage by viewModel.toastMessage

    LaunchedEffect(toastMessage){
        toastMessage?.let{
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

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
                    viewModel.hostRoadtrip(context,viewModel.userName.value)
                    navController.navigate(Screen.HostScreen.route)
                },
                onJoinSuccess = {
                    navController.navigate(Screen.Roadtrip.route)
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
            RoadtripScreen(viewModel = viewModel, onBack = { navController.popBackStack()})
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadtripScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val track by viewModel.currentTrack
    val session by viewModel.currentSession
    val roomId = viewModel.activeRoomId ?: ""
    val context = LocalContext.current

    val sheetState = rememberModalBottomSheetState()
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchResults by viewModel.searchResults

    var isLiked by remember { mutableStateOf(false) }
    var isDisliked by remember { mutableStateOf(false) }
    var showRoomId by remember { mutableStateOf(false) }

    LaunchedEffect(track?.uri) {
        isLiked = false
        isDisliked = false
    }

    if (showSearch) {
        ModalBottomSheet(onDismissRequest = { showSearch = false }, sheetState = sheetState) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it; viewModel.searchTracks(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search Spotify...") },
                    singleLine = true
                )
                LazyColumn {
                    items(searchResults) { result ->
                        SongQueueCard(track = result, onClick = {
                            viewModel.addToQueue(result)
                            showSearch = false
                            searchQuery = ""
                        })
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(64.dp))
                    VoteBar(likes = session?.likes ?: 0, dislikes = session?.dislikes ?: 0)
                    Text(
                        text = if (showRoomId) roomId else "Votify",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { showRoomId = !showRoomId }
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
                                    imageVector = if (isDisliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                                    contentDescription = "Dislike",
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
                                    contentDescription = "Like",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                    } else {
                        Text(text = "Waiting for music", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Up Next",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showSearch = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Song",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            items(session?.queue ?: emptyList()) { queuedTrack ->
                SongQueueCard(track = queuedTrack)
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }

    }
}

@Composable
fun HomeScreen(viewModel: MainViewModel, onSettingsClick: () -> Unit, onHostClick: () -> Unit, onJoinSuccess: () -> Unit) {
    var showJoinDialog by remember {mutableStateOf(false)}
    var joinCode by remember {mutableStateOf("") }
    val context = LocalContext.current

    if(showJoinDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            title = { Text(text = "Join Roadtrip") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = joinCode,
                    onValueChange = { newCode ->
                        if(newCode.length <= 5) joinCode = newCode.uppercase()
                    },
                    label = { Text(text = "Enter 5-Letter Code") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.joinRoadTrip(context, joinCode) { success ->
                        if(success) {
                            showJoinDialog = false
                            onJoinSuccess()
                        } else {
                            android.widget.Toast.makeText(context, "Room Not Found!", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }) {Text("Join")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {showJoinDialog = false}) {Text("Cancel")}
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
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
                icon = Icons.Default.Search,
                onClick = { showJoinDialog = true }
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
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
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
            icon = if (viewModel.isDarkMode.value) Icons.Outlined.Lightbulb else Icons.Filled.Lightbulb,
            onClick = { viewModel.toggleTheme() }
        )

        Spacer(modifier = Modifier.height(24.dp))

        LargeActionButton(
            title = "Default Roadtrip Playlist",
            subtitle = selectedPlaylist?.name ?: "Select a playlist",
            imageUrl = selectedPlaylist?.images?.firstOrNull()?.url,
            icon = if(selectedPlaylist == null) Icons.Default.Add else null,
            onClick = { showSheet = true }
        )

        if (showSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSheet = false },
                sheetState = sheetState
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 32.dp)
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
        Spacer(modifier = Modifier.height(24.dp))
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Add Song Threshold", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${viewModel.addSongThreshold.value}%",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = viewModel.addSongThreshold.value.toFloat(),
                onValueChange = { newValue ->
                    viewModel.updateAddSongThreshold(newValue.toInt())
                },
                valueRange = 0f..100f
            )

            Text(
                text = "Percentage of 'Yes' votes needed to add a song to the playlist.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }

    }
}

@OptIn(ExperimentalMaterial3Api::class)@Composable
fun HostScreen(viewModel: MainViewModel, onSettingsClick: () -> Unit, onBack: () -> Unit) {
    val track by viewModel.currentTrack
    val session by viewModel.currentSession
    val roomId = viewModel.activeRoomId ?: ""
    val context = LocalContext.current

    // Search and BottomSheet states
    val sheetState = rememberModalBottomSheetState()
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchResults by viewModel.searchResults

    var isLiked by remember { mutableStateOf(false) }
    var isDisliked by remember { mutableStateOf(false) }
    var showRoomId by remember { mutableStateOf(false) }

    LaunchedEffect(track?.uri) {
        isLiked = false
        isDisliked = false
    }

    // Search UI
    if (showSearch) {
        ModalBottomSheet(onDismissRequest = { showSearch = false }, sheetState = sheetState) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it; viewModel.searchTracks(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search Spotify...") },
                    singleLine = true
                )
                LazyColumn {
                    items(searchResults) { result ->
                        SongQueueCard(track = result, onClick = {
                            viewModel.addToQueue(result)
                            showSearch = false
                            searchQuery = ""
                        })
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(64.dp))
                    VoteBar(likes = session?.likes ?: 0, dislikes = session?.dislikes ?: 0)
                    Text(
                        text = if (showRoomId) roomId else "Votify",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { showRoomId = !showRoomId }
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    if (track != null) {
                        AsyncImage(
                            model = track!!.album.images.firstOrNull()?.url,
                            contentDescription = "Album Cover",
                            modifier = Modifier.size(300.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = track!!.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,)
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
                                    imageVector = if (isDisliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                                    contentDescription = "Dislike",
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
                                    contentDescription = "Like",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                    } else {
                        Text(text = "Waiting for music", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Up Next",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showSearch = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Add Song",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            items(session?.queue ?: emptyList()) { queuedTrack ->
                SongQueueCard(track = queuedTrack)
            }
        }

        // Top Navigation Icons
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
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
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
    icon: ImageVector? = null,
    imageUrl: String? = null,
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
            if(imageUrl != null){
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(MaterialTheme.shapes.small)
                )
            } else if (icon != null){
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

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
fun SongQueueCard(track: TrackItem, onClick: () -> Unit = {}) {
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Row(modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.album.images.firstOrNull()?.url,
                contentDescription = null,
                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = track.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(text = track.artists.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }


    }
    }
}

@Composable
fun VoteBar(likes: Int, dislikes: Int) {
    val total = likes + dislikes
    val percentage = if (total > 0) likes.toFloat() / total else 0.5f

    Column(modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)) {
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
                        .weight(percentage.coerceAtLeast(0.0001f))
                        .fillMaxHeight()
                        .background(Color.Blue)
                )
                Box(
                    Modifier
                        .weight((1f - percentage).coerceAtLeast(0.0001f))
                        .fillMaxHeight()
                        .background(Color.Red)
                )
            }

            Box(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .align(Alignment.CenterStart)
                    .offset(x = (this.maxWidth * percentage) - (6.dp))
                    .background(Color.White, CircleShape)
            )
        }
    }
}

fun generateRoomId() : String {
    val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ123456790"
    return (1..5).map {chars.random()}.joinToString("")
}
