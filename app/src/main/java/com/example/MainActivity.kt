package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.TriviaProgressRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DatabaseCurationScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.QuizErrorScreen
import com.example.ui.screens.QuizLoadingScreen
import com.example.ui.screens.QuizPlayScreen
import com.example.ui.screens.RoundSummaryScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.WikiQuestTheme
import com.example.viewmodel.GameUiState
import com.example.viewmodel.WikiQuestViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    PLAY(R.string.nav_play, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_tab_play"),
    BANK(R.string.nav_bank, Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks, "nav_tab_bank"),
    MANAGE(R.string.nav_manage, Icons.Filled.FactCheck, Icons.Outlined.FactCheck, "nav_tab_manage"),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_tab_history"),
    VAULT(R.string.nav_vault, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_tab_vault")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            WikiQuestTheme {
                WikiQuestAppContent()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
    }
}

@Composable
private fun WikiQuestAppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = signedInUser.uid
        key(uid) {
            AuthenticatedWikiQuestHost(
                currentUserId = uid,
                userDisplayName = signedInUser.displayName.orEmpty(),
                userEmail = signedInUser.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedWikiQuestHost(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: WikiQuestViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                WikiQuestViewModel(
                    progressRepository = TriviaProgressRepository(context.applicationContext),
                    geographyRepository = com.example.data.GeographyRepository(context.applicationContext)
                )
            }
        }
    )

    val statsState by viewModel.userStatsState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val customQuestionsState by viewModel.customQuestionsState.collectAsStateWithLifecycle()
    val isImportingQuestions by viewModel.isImportingQuestions.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val selectedPopularity by viewModel.selectedPopularity.collectAsStateWithLifecycle()
    val selectedAnswerMode by viewModel.selectedAnswerMode.collectAsStateWithLifecycle()
    val selectedQuestionCount by viewModel.selectedQuestionCount.collectAsStateWithLifecycle()
    val selectedGeoRegions by viewModel.selectedGeoRegions.collectAsStateWithLifecycle()
    val topicInput by viewModel.topicInput.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf(MainTab.PLAY) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    when (val currentGame = gameState) {
        is GameUiState.Loading -> {
            QuizLoadingScreen(
                state = currentGame,
                onCancel = viewModel::returnToLobby
            )
        }

        is GameUiState.Error -> {
            QuizErrorScreen(
                state = currentGame,
                onRetry = { viewModel.retryLastQuest(currentGame.retryRequest) },
                onBackToLobby = viewModel::returnToLobby
            )
        }

        is GameUiState.ActiveQuestion -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { _ ->
                QuizPlayScreen(
                    state = currentGame,
                    onSelectOption = viewModel::selectAnswer,
                    onRevealAnswer = viewModel::revealSelfCheckAnswer,
                    onSelfGrade = viewModel::gradeSelfCheckAnswer,
                    onToggleCurated = viewModel::toggleCustomQuestionCurated,
                    onToggleVerified = viewModel::toggleCustomQuestionVerified,
                    onUseFiftyFifty = viewModel::useFiftyFifty,
                    onNextQuestion = viewModel::nextQuestionOrFinish,
                    onBookmarkQuestion = viewModel::bookmarkQuestion,
                    onExitConfirmed = viewModel::returnToLobby
                )
            }
        }

        is GameUiState.RoundSummary -> {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { _ ->
                RoundSummaryScreen(
                    state = currentGame,
                    onPlayAgain = { viewModel.retryLastQuest(currentGame.lastRetryRequest) },
                    onBackToLobby = viewModel::returnToLobby,
                    onBookmarkQuestion = viewModel::bookmarkQuestion
                )
            }
        }

        GameUiState.Lobby -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 840.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == activeTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == activeTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        modifier = Modifier.testTag(tab.tag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (activeTab) {
                                MainTab.PLAY -> LobbyScreen(
                                    statsState = statsState,
                                    selectedDifficulty = selectedDifficulty,
                                    selectedPopularity = selectedPopularity,
                                    selectedAnswerMode = selectedAnswerMode,
                                    selectedQuestionCount = selectedQuestionCount,
                                    selectedGeoRegions = selectedGeoRegions,
                                    topicInput = topicInput,
                                    onSelectDifficulty = viewModel::setDifficulty,
                                    onSelectPopularity = viewModel::setPopularity,
                                    onSelectAnswerMode = viewModel::setAnswerMode,
                                    onSelectQuestionCount = viewModel::setQuestionCount,
                                    onUpdateGeoRegions = viewModel::updateGeoRegionSelection,
                                    onTopicInputChange = viewModel::updateTopicInput,
                                    onStartDaily = viewModel::startDailyQuest,
                                    onStartRandom = viewModel::startRandomExpedition,
                                    onStartGeography = viewModel::startGeographyQuest,
                                    onStartCategory = viewModel::startCategoryQuest,
                                    onStartTopic = viewModel::startCustomTopicQuest
                                )

                                MainTab.BANK -> QuestionBankScreen(
                                    questionsState = customQuestionsState,
                                    selectedAnswerMode = selectedAnswerMode,
                                    isImporting = isImportingQuestions,
                                    onSelectAnswerMode = viewModel::setAnswerMode,
                                    onImportJson = viewModel::importQuestionsFromJson,
                                    onToggleCurated = viewModel::toggleCustomQuestionCurated,
                                    onToggleVerified = viewModel::toggleCustomQuestionVerified,
                                    onDeleteQuestion = viewModel::deleteCustomQuestion,
                                    onPlayDatabaseQuiz = viewModel::startDatabaseQuest
                                )

                                MainTab.MANAGE -> DatabaseCurationScreen(
                                    questionsState = customQuestionsState,
                                    onToggleCurated = viewModel::toggleCustomQuestionCurated,
                                    onToggleVerified = viewModel::toggleCustomQuestionVerified,
                                    onDeleteQuestion = viewModel::deleteCustomQuestion
                                )

                                MainTab.HISTORY -> HistoryScreen(
                                    statsState = statsState,
                                    sessionsState = sessionsState,
                                    onReplaySession = viewModel::replaySession,
                                    onDeleteSession = viewModel::deleteSession
                                )

                                MainTab.VAULT -> VaultScreen(
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    statsState = statsState,
                                    bookmarksState = bookmarksState,
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onSignOut = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
