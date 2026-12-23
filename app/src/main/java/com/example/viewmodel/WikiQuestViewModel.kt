package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CuratedBlendScope
import com.example.data.CuratedQuestionBlender
import com.example.data.CustomQuestionJsonParser
import com.example.data.GeographyRepository
import com.example.data.TriviaAiEngine
import com.example.data.TriviaProgressRepository
import com.example.data.WikipediaRepository
import com.example.model.AnswerInputMode
import com.example.model.AnsweredQuestion
import com.example.model.ArticlePopularity
import com.example.model.BookmarkedFact
import com.example.model.CustomQuestion
import com.example.model.DEFAULT_QUESTION_COUNT
import com.example.model.GeographyQuizType
import com.example.model.GeographyRegionSelection
import com.example.model.QUESTION_COUNT_OPTIONS
import com.example.model.QuizMode
import com.example.model.QuizSession
import com.example.model.TriviaDifficulty
import com.example.model.TriviaQuestion
import com.example.model.UserStats
import com.example.model.WIKI_CATEGORIES
import com.example.model.WikiCategory
import com.example.model.WikiSubTheme
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "WikiQuestViewModel"
private const val MAX_SPEED_BONUS = 50
private const val SPEED_TICK_INTERVAL_MS = 400L

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

enum class SaveStatus {
    SAVING,
    SAVED,
    FAILED
}

sealed interface RetryRequest {
    data object Daily : RetryRequest
    data object Random : RetryRequest
    data class Category(val category: WikiCategory, val subTheme: WikiSubTheme? = null) : RetryRequest
    data class Topic(val query: String) : RetryRequest
    data class Geography(val quizType: GeographyQuizType) : RetryRequest
    data class Database(
        val themeFilter: String? = null,
        val subThemeFilter: String? = null,
        val curatedOnly: Boolean = false
    ) : RetryRequest
}

sealed interface GameUiState {
    data object Lobby : GameUiState

    data class Loading(
        val topicLabel: String,
        val stageMessage: String,
        val articlesFound: Int = 0
    ) : GameUiState

    data class ActiveQuestion(
        val topicTitle: String,
        val mode: QuizMode,
        val difficulty: TriviaDifficulty,
        val popularity: ArticlePopularity,
        val answerMode: AnswerInputMode = AnswerInputMode.MULTIPLE_CHOICE,
        val questions: List<TriviaQuestion>,
        val currentIndex: Int,
        val score: Int,
        val streak: Int,
        val maxStreak: Int,
        val answeredHistory: List<AnsweredQuestion>,
        val selectedOptionIndex: Int?,
        val answerRevealed: Boolean = false,
        val selfCheckCorrect: Boolean? = null,
        val eliminatedIndices: Set<Int>,
        val fiftyFiftyUsed: Boolean,
        val speedBonusRemaining: Int,
        val bookmarkedQuestionIds: Set<String>,
        val lastPointsEarned: Int,
        val lastRetryRequest: RetryRequest
    ) : GameUiState {
        val currentQuestion: TriviaQuestion
            get() = questions[currentIndex]

        val hasAnsweredCurrent: Boolean
            get() = selectedOptionIndex != null || selfCheckCorrect != null

        val isLastQuestion: Boolean
            get() = currentIndex >= questions.lastIndex

        val answeredCurrentCorrectly: Boolean
            get() = when {
                selfCheckCorrect != null -> selfCheckCorrect
                selectedOptionIndex != null -> selectedOptionIndex == currentQuestion.correctIndex
                else -> false
            }
    }

    data class RoundSummary(
        val topicTitle: String,
        val mode: QuizMode,
        val difficulty: TriviaDifficulty,
        val score: Int,
        val maxStreak: Int,
        val answeredHistory: List<AnsweredQuestion>,
        val bookmarkedQuestionIds: Set<String>,
        val saveStatus: SaveStatus,
        val lastRetryRequest: RetryRequest
    ) : GameUiState {
        val correctCount: Int
            get() = answeredHistory.count { it.answeredCorrectly }

        val totalQuestions: Int
            get() = answeredHistory.size
    }

    data class Error(
        val topicLabel: String,
        val message: String,
        val retryRequest: RetryRequest
    ) : GameUiState
}

class WikiQuestViewModel(
    private val progressRepository: TriviaProgressRepository,
    private val wikipediaRepository: WikipediaRepository = WikipediaRepository(),
    private val geographyRepository: GeographyRepository = GeographyRepository(),
    private val aiEngine: TriviaAiEngine = TriviaAiEngine()
) : ViewModel() {

    val userStatsState: StateFlow<DataState<UserStats>> = progressRepository.observeUserStats()
        .map<UserStats, DataState<UserStats>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataState.Error(rootError.message ?: "Kan profielstatistieken niet laden."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataState.Loading
        )

    val sessionsState: StateFlow<DataState<List<QuizSession>>> = progressRepository.observeSessions()
        .map<List<QuizSession>, DataState<List<QuizSession>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataState.Error(rootError.message ?: "Kan quizhistorie niet laden."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataState.Loading
        )

    val bookmarksState: StateFlow<DataState<List<BookmarkedFact>>> = progressRepository.observeBookmarks()
        .map<List<BookmarkedFact>, DataState<List<BookmarkedFact>>> { DataState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DataState.Error(rootError.message ?: "Kan opgeslagen feiten niet laden."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DataState.Loading
        )

    val customQuestionsState: StateFlow<DataState<List<CustomQuestion>>> =
        progressRepository.observeCustomQuestions()
            .map<List<CustomQuestion>, DataState<List<CustomQuestion>>> { DataState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(DataState.Error(rootError.message ?: "Kan je vragenbank niet laden."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = DataState.Loading
            )

    private val _selectedDifficulty = MutableStateFlow(TriviaDifficulty.SCHOLAR)
    val selectedDifficulty: StateFlow<TriviaDifficulty> = _selectedDifficulty.asStateFlow()

    private val _selectedPopularity = MutableStateFlow(ArticlePopularity.COMMON)
    val selectedPopularity: StateFlow<ArticlePopularity> = _selectedPopularity.asStateFlow()

    private val _selectedAnswerMode = MutableStateFlow(AnswerInputMode.MULTIPLE_CHOICE)
    val selectedAnswerMode: StateFlow<AnswerInputMode> = _selectedAnswerMode.asStateFlow()

    private val _selectedGeoRegions = MutableStateFlow(geographyRepository.loadRegionSelection())
    val selectedGeoRegions: StateFlow<GeographyRegionSelection> = _selectedGeoRegions.asStateFlow()

    private val _selectedQuestionCount = MutableStateFlow(geographyRepository.loadQuestionCount())
    val selectedQuestionCount: StateFlow<Int> = _selectedQuestionCount.asStateFlow()

    private val _topicInput = MutableStateFlow("")
    val topicInput: StateFlow<String> = _topicInput.asStateFlow()

    private val _isImportingQuestions = MutableStateFlow(false)
    val isImportingQuestions: StateFlow<Boolean> = _isImportingQuestions.asStateFlow()

    private val _gameState = MutableStateFlow<GameUiState>(GameUiState.Lobby)
    val gameState: StateFlow<GameUiState> = _gameState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var generationJob: Job? = null
    private var speedTimerJob: Job? = null
    private val seenCustomQuestionIds = linkedSetOf<String>()

    fun setDifficulty(difficulty: TriviaDifficulty) {
        _selectedDifficulty.value = difficulty
    }

    fun setPopularity(popularity: ArticlePopularity) {
        _selectedPopularity.value = popularity
    }

    fun setAnswerMode(mode: AnswerInputMode) {
        _selectedAnswerMode.value = mode
    }

    fun setQuestionCount(count: Int) {
        val safeCount = if (count in QUESTION_COUNT_OPTIONS) count else DEFAULT_QUESTION_COUNT
        _selectedQuestionCount.value = safeCount
        geographyRepository.saveQuestionCount(safeCount)
    }

    fun updateGeoRegionSelection(selection: GeographyRegionSelection) {
        if (!selection.isValid) return
        _selectedGeoRegions.value = selection
        geographyRepository.saveRegionSelection(selection)
    }

    fun updateTopicInput(value: String) {
        _topicInput.value = value.take(80)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun startDailyQuest() {
        val popularity = _selectedPopularity.value
        val count = _selectedQuestionCount.value
        launchQuizGeneration(
            initialLabel = "Dagelijkse Wikipedia-editie",
            mode = QuizMode.DAILY,
            popularity = popularity,
            targetCount = count,
            curatedScope = CuratedBlendScope.AnyTheme,
            retryRequest = RetryRequest.Daily
        ) { wikiCount ->
            wikipediaRepository.fetchDailyFeaturedArticles(popularity = popularity, count = wikiCount)
        }
    }

    fun startRandomExpedition() {
        val popularity = _selectedPopularity.value
        val count = _selectedQuestionCount.value
        val label = when (popularity) {
            ArticlePopularity.COMMON -> "Algemene Kennis-quiz"
            ArticlePopularity.WELL_KNOWN -> "Brede Kennis-quiz"
            ArticlePopularity.DEEP_DIVE -> "Willekeurige expeditie"
        }
        launchQuizGeneration(
            initialLabel = label,
            mode = QuizMode.RANDOM,
            popularity = popularity,
            targetCount = count,
            curatedScope = CuratedBlendScope.AnyTheme,
            retryRequest = RetryRequest.Random
        ) { wikiCount ->
            label to wikipediaRepository.fetchRandomArticles(popularity = popularity, count = wikiCount)
        }
    }

    fun startCategoryQuest(category: WikiCategory, subTheme: WikiSubTheme? = null) {
        val popularity = _selectedPopularity.value
        val count = _selectedQuestionCount.value
        val roundTitle = if (subTheme != null) {
            "${category.title} • ${subTheme.title}"
        } else {
            category.title
        }
        launchQuizGeneration(
            initialLabel = roundTitle,
            mode = QuizMode.CATEGORY,
            popularity = popularity,
            targetCount = count,
            curatedScope = CuratedBlendScope.Category(category, subTheme),
            retryRequest = RetryRequest.Category(category, subTheme)
        ) { wikiCount ->
            roundTitle to wikipediaRepository.fetchCategoryArticles(
                category = category,
                subTheme = subTheme,
                popularity = popularity,
                count = wikiCount
            )
        }
    }

    fun startCustomTopicQuest(rawTopic: String = _topicInput.value) {
        val trimmed = rawTopic.trim()
        if (trimmed.isEmpty()) {
            _snackbarMessage.value = "Vul een onderwerp in om op Wikipedia te zoeken."
            return
        }
        val popularity = _selectedPopularity.value
        val count = _selectedQuestionCount.value
        _topicInput.value = trimmed
        launchQuizGeneration(
            initialLabel = trimmed,
            mode = QuizMode.TOPIC,
            popularity = popularity,
            targetCount = count,
            curatedScope = CuratedBlendScope.Topic(trimmed),
            retryRequest = RetryRequest.Topic(trimmed)
        ) { wikiCount ->
            trimmed to wikipediaRepository.fetchTopicArticles(
                topicQuery = trimmed,
                popularity = popularity,
                count = wikiCount
            )
        }
    }

    fun startGeographyQuest(quizType: GeographyQuizType) {
        generationJob?.cancel()
        speedTimerJob?.cancel()
        val difficulty = _selectedDifficulty.value
        val popularity = _selectedPopularity.value
        val answerMode = _selectedAnswerMode.value
        val regionSelection = _selectedGeoRegions.value
        val questionCount = _selectedQuestionCount.value

        val resolvedSessionTitle = if (regionSelection.isDefaultWorld) {
            quizType.sessionTitle
        } else {
            "${quizType.sessionTitle} (${regionSelection.summaryLabel()})"
        }

        val stageText = when (quizType) {
            GeographyQuizType.CAPITALS -> "$questionCount hoofdsteden verzamelen voor ${regionSelection.summaryLabel()}…"
            GeographyQuizType.FLAGS -> "$questionCount vlaggen verzamelen voor ${regionSelection.summaryLabel()}…"
            GeographyQuizType.LOCATIONS -> "$questionCount kaartlocaties klaarzetten voor ${regionSelection.summaryLabel()}…"
            GeographyQuizType.COMBO -> "$questionCount combi-vragen samenstellen voor ${regionSelection.summaryLabel()}…"
        }

        generationJob = viewModelScope.launch {
            _gameState.value = GameUiState.Loading(
                topicLabel = resolvedSessionTitle,
                stageMessage = stageText
            )
            try {
                val curatedGeoQuestions = if (regionSelection.isDefaultWorld) {
                    val bankQuestions = loadAllBankQuestionsSnapshot()
                    CuratedQuestionBlender.selectCuratedPlayableQuestions(
                        allBankQuestions = bankQuestions,
                        scope = CuratedBlendScope.Geography(quizType),
                        targetRoundCount = questionCount,
                        seenIds = seenCustomQuestionIds
                    )
                } else {
                    emptyList()
                }
                val atlasCount = (questionCount - curatedGeoQuestions.size).coerceAtLeast(1)
                val atlasQuestions = geographyRepository.generateGeographyRound(
                    quizType = quizType,
                    popularity = popularity,
                    difficulty = difficulty,
                    regionSelection = regionSelection,
                    count = atlasCount
                )
                val questions = if (curatedGeoQuestions.isNotEmpty()) {
                    (curatedGeoQuestions + atlasQuestions).shuffled()
                } else {
                    atlasQuestions
                }
                _gameState.value = GameUiState.ActiveQuestion(
                    topicTitle = resolvedSessionTitle,
                    mode = QuizMode.CATEGORY,
                    difficulty = difficulty,
                    popularity = popularity,
                    answerMode = answerMode,
                    questions = questions,
                    currentIndex = 0,
                    score = 0,
                    streak = 0,
                    maxStreak = 0,
                    answeredHistory = emptyList(),
                    selectedOptionIndex = null,
                    answerRevealed = false,
                    selfCheckCorrect = null,
                    eliminatedIndices = emptySet(),
                    fiftyFiftyUsed = false,
                    speedBonusRemaining = MAX_SPEED_BONUS,
                    bookmarkedQuestionIds = emptySet(),
                    lastPointsEarned = 0,
                    lastRetryRequest = RetryRequest.Geography(quizType)
                )
                startSpeedBonusTimer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to build geography round", e)
                _gameState.value = GameUiState.Error(
                    topicLabel = resolvedSessionTitle,
                    message = e.localizedMessage ?: "Kan deze aardrijkskundequiz momenteel niet voorbereiden.",
                    retryRequest = RetryRequest.Geography(quizType)
                )
            }
        }
    }

    fun startDatabaseQuest(
        themeFilter: String? = null,
        subThemeFilter: String? = null,
        curatedOnly: Boolean = false
    ) {
        val allQuestions = (customQuestionsState.value as? DataState.Success)?.data.orEmpty()
        val filtered = allQuestions.filter { q ->
            val themeOk = themeFilter.isNullOrBlank() || q.theme.equals(themeFilter, ignoreCase = true)
            val subThemeOk = subThemeFilter.isNullOrBlank() || q.subTheme.equals(subThemeFilter, ignoreCase = true)
            val curatedOk = !curatedOnly || q.curated
            themeOk && subThemeOk && curatedOk
        }

        if (filtered.isEmpty()) {
            _snackbarMessage.value = if (curatedOnly) {
                "Geen gecontroleerde vragen gevonden voor dit filter."
            } else {
                "Importeer eerst vragen in je vragenbank om te spelen."
            }
            return
        }

        generationJob?.cancel()
        speedTimerJob?.cancel()

        val difficulty = _selectedDifficulty.value
        val popularity = _selectedPopularity.value
        val answerMode = _selectedAnswerMode.value
        val questionCount = _selectedQuestionCount.value

        // Shuffle-bag: prefer unseen questions from the filtered bank before repeating any
        val unseen = filtered.filter { it.id !in seenCustomQuestionIds }
        val roundCandidates = if (unseen.size >= questionCount || unseen.size == filtered.size) {
            unseen
        } else {
            seenCustomQuestionIds.clear()
            unseen + filtered.filter { it.id !in unseen.mapTo(hashSetOf()) { u -> u.id } }.shuffled()
        }

        val playable = CustomQuestionJsonParser.toPlayableTriviaQuestions(
            selectedQuestions = roundCandidates,
            allBankQuestions = allQuestions,
            maxCount = questionCount
        )
        playable.mapNotNull { it.customQuestionId }.forEach { seenCustomQuestionIds.add(it) }

        val roundTitle = buildString {
            append("Vragenbank")
            if (!themeFilter.isNullOrBlank()) {
                append(": ")
                append(themeFilter)
                if (!subThemeFilter.isNullOrBlank()) {
                    append(" • ")
                    append(subThemeFilter)
                }
            }
        }

        _gameState.value = GameUiState.ActiveQuestion(
            topicTitle = roundTitle,
            mode = QuizMode.DATABASE,
            difficulty = difficulty,
            popularity = popularity,
            answerMode = answerMode,
            questions = playable,
            currentIndex = 0,
            score = 0,
            streak = 0,
            maxStreak = 0,
            answeredHistory = emptyList(),
            selectedOptionIndex = null,
            answerRevealed = false,
            selfCheckCorrect = null,
            eliminatedIndices = emptySet(),
            fiftyFiftyUsed = false,
            speedBonusRemaining = MAX_SPEED_BONUS,
            bookmarkedQuestionIds = emptySet(),
            lastPointsEarned = 0,
            lastRetryRequest = RetryRequest.Database(themeFilter, subThemeFilter, curatedOnly)
        )
        startSpeedBonusTimer()
    }

    fun importQuestionsFromJson(rawJson: String, onSuccess: () -> Unit = {}) {
        if (_isImportingQuestions.value) return
        viewModelScope.launch {
            _isImportingQuestions.value = true
            try {
                val parseResult = CustomQuestionJsonParser.parseJson(rawJson)
                val saveResult = progressRepository.importCustomQuestions(parseResult.validDrafts)
                if (saveResult.isSuccess) {
                    val savedCount = saveResult.getOrDefault(0)
                    val skippedNote = if (parseResult.skippedCount > 0) {
                        " (${parseResult.skippedCount} overgeslagen)"
                    } else {
                        ""
                    }
                    _snackbarMessage.value = "$savedCount vragen toegevoegd aan je vragenbank$skippedNote."
                    onSuccess()
                } else {
                    _snackbarMessage.value = saveResult.exceptionOrNull()?.localizedMessage
                        ?: "Opslaan in de vragenbank is mislukt."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarMessage.value = e.localizedMessage ?: "Ongeldige JSON-structuur."
            } finally {
                _isImportingQuestions.value = false
            }
        }
    }

    fun toggleCustomQuestionCurated(questionId: String, curated: Boolean) {
        viewModelScope.launch {
            val result = progressRepository.toggleCustomQuestionCurated(questionId, curated)
            if (result.isSuccess) {
                // Keep active round state in sync if the user toggles curation mid-quiz
                val current = _gameState.value
                if (current is GameUiState.ActiveQuestion) {
                    val updatedQuestions = current.questions.map { q ->
                        if (q.customQuestionId == questionId) q.copy(curated = curated) else q
                    }
                    _gameState.value = current.copy(questions = updatedQuestions)
                }
            } else {
                _snackbarMessage.value = "Kon curated-status niet bijwerken."
            }
        }
    }

    fun toggleCustomQuestionVerified(questionId: String, verified: Boolean) {
        viewModelScope.launch {
            val result = progressRepository.toggleCustomQuestionVerified(questionId, verified)
            if (result.isSuccess) {
                val current = _gameState.value
                if (current is GameUiState.ActiveQuestion) {
                    val updatedQuestions = current.questions.map { q ->
                        if (q.customQuestionId == questionId) q.copy(verified = verified) else q
                    }
                    _gameState.value = current.copy(questions = updatedQuestions)
                }
            } else {
                _snackbarMessage.value = "Kon verified-status niet bijwerken."
            }
        }
    }

    fun deleteCustomQuestion(questionId: String) {
        viewModelScope.launch {
            val result = progressRepository.deleteCustomQuestion(questionId)
            if (result.isFailure) {
                _snackbarMessage.value = "Kon vraag niet verwijderen."
            }
        }
    }

    fun replaySession(session: QuizSession) {
        _selectedDifficulty.value = TriviaDifficulty.fromRaw(session.difficulty)
        val geoType = GeographyQuizType.fromSessionTitle(session.topicTitle)
        if (geoType != null) {
            startGeographyQuest(geoType)
            return
        }
        val parsedMode = QuizMode.fromRaw(session.mode)
        when (parsedMode) {
            QuizMode.DAILY -> startDailyQuest()
            QuizMode.RANDOM -> startRandomExpedition()
            QuizMode.DATABASE -> startDatabaseQuest()
            QuizMode.CATEGORY -> {
                val parts = session.topicTitle.split("•").map { it.trim() }
                val mainTitle = parts.firstOrNull().orEmpty()
                val subTitle = parts.getOrNull(1)
                val category = WIKI_CATEGORIES.firstOrNull {
                    it.title.equals(mainTitle, ignoreCase = true)
                }
                if (category != null) {
                    val subTheme = subTitle?.let { sub ->
                        category.subThemes.firstOrNull { it.title.equals(sub, ignoreCase = true) }
                    }
                    startCategoryQuest(category, subTheme)
                } else {
                    startCustomTopicQuest(session.topicTitle)
                }
            }
            QuizMode.TOPIC -> startCustomTopicQuest(session.topicTitle)
        }
    }

    fun retryLastQuest(request: RetryRequest) {
        when (request) {
            RetryRequest.Daily -> startDailyQuest()
            RetryRequest.Random -> startRandomExpedition()
            is RetryRequest.Category -> startCategoryQuest(request.category, request.subTheme)
            is RetryRequest.Topic -> startCustomTopicQuest(request.query)
            is RetryRequest.Geography -> startGeographyQuest(request.quizType)
            is RetryRequest.Database -> startDatabaseQuest(
                themeFilter = request.themeFilter,
                subThemeFilter = request.subThemeFilter,
                curatedOnly = request.curatedOnly
            )
        }
    }

    private suspend fun loadAllBankQuestionsSnapshot(): List<CustomQuestion> {
        val current = customQuestionsState.value
        if (current is DataState.Success) return current.data
        if (current is DataState.Error) return emptyList()
        val settled = withTimeoutOrNull(1200L) {
            customQuestionsState.first { it !is DataState.Loading }
        }
        return (settled as? DataState.Success)?.data.orEmpty()
    }

    private fun launchQuizGeneration(
        initialLabel: String,
        mode: QuizMode,
        popularity: ArticlePopularity,
        targetCount: Int,
        curatedScope: CuratedBlendScope,
        retryRequest: RetryRequest,
        fetchArticles: suspend (wikiTargetCount: Int) -> Pair<String, List<com.example.model.WikiArticle>>
    ) {
        generationJob?.cancel()
        speedTimerJob?.cancel()
        val difficulty = _selectedDifficulty.value
        val answerMode = _selectedAnswerMode.value

        val initialStage = when (popularity) {
            ArticlePopularity.COMMON -> "Bekende Nederlandse Wikipedia-artikelen kiezen ($targetCount vragen)…"
            ArticlePopularity.WELL_KNOWN -> "Goede algemene Wikipedia-artikelen verzamelen ($targetCount vragen)…"
            ArticlePopularity.DEEP_DIVE -> "Wikipedia-archieven doorzoeken ($targetCount vragen)…"
        }

        generationJob = viewModelScope.launch {
            _gameState.value = GameUiState.Loading(
                topicLabel = initialLabel,
                stageMessage = initialStage
            )
            try {
                // Blend matching curated questions from the user's database into the round
                val bankQuestions = loadAllBankQuestionsSnapshot()
                val curatedQuestions = CuratedQuestionBlender.selectCuratedPlayableQuestions(
                    allBankQuestions = bankQuestions,
                    scope = curatedScope,
                    targetRoundCount = targetCount,
                    seenIds = seenCustomQuestionIds
                )
                val wikiTargetCount = (targetCount - curatedQuestions.size).coerceAtLeast(0)

                val resolvedTitle: String
                val finalQuestions: List<TriviaQuestion>

                if (wikiTargetCount == 0) {
                    resolvedTitle = initialLabel
                    finalQuestions = curatedQuestions.shuffled()
                } else {
                    if (curatedQuestions.isNotEmpty()) {
                        _gameState.value = GameUiState.Loading(
                            topicLabel = initialLabel,
                            stageMessage = "${curatedQuestions.size} gecontroleerde vragen geselecteerd • $wikiTargetCount Wikipedia-artikelen ophalen…"
                        )
                    }
                    val (fetchedTitle, articles) = fetchArticles(wikiTargetCount)
                    resolvedTitle = fetchedTitle
                    val genMessage = if (curatedQuestions.isNotEmpty()) {
                        "${curatedQuestions.size} gecontroleerde + $wikiTargetCount Wikipedia-vragen voorbereiden…"
                    } else {
                        "$wikiTargetCount quizvragen maken uit ${articles.size} live artikelen…"
                    }
                    _gameState.value = GameUiState.Loading(
                        topicLabel = resolvedTitle,
                        stageMessage = genMessage,
                        articlesFound = articles.size
                    )

                    val wikiQuestions = aiEngine.generateQuestions(
                        articles = articles,
                        difficulty = difficulty,
                        topicLabel = resolvedTitle,
                        popularity = popularity,
                        targetCount = wikiTargetCount,
                        onBatchProgress = { done, total ->
                            val totalDone = curatedQuestions.size + done
                            if (targetCount > 6 && totalDone < targetCount) {
                                _gameState.value = GameUiState.Loading(
                                    topicLabel = resolvedTitle,
                                    stageMessage = "Quizvragen voorbereiden ($totalDone/$targetCount klaar)…",
                                    articlesFound = articles.size
                                )
                            }
                        }
                    )
                    finalQuestions = if (curatedQuestions.isNotEmpty()) {
                        (curatedQuestions + wikiQuestions).shuffled()
                    } else {
                        wikiQuestions
                    }
                }

                _gameState.value = GameUiState.ActiveQuestion(
                    topicTitle = resolvedTitle,
                    mode = mode,
                    difficulty = difficulty,
                    popularity = popularity,
                    answerMode = answerMode,
                    questions = finalQuestions,
                    currentIndex = 0,
                    score = 0,
                    streak = 0,
                    maxStreak = 0,
                    answeredHistory = emptyList(),
                    selectedOptionIndex = null,
                    answerRevealed = false,
                    selfCheckCorrect = null,
                    eliminatedIndices = emptySet(),
                    fiftyFiftyUsed = false,
                    speedBonusRemaining = MAX_SPEED_BONUS,
                    bookmarkedQuestionIds = emptySet(),
                    lastPointsEarned = 0,
                    lastRetryRequest = retryRequest
                )
                startSpeedBonusTimer()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Trivia generation timed out", e)
                _gameState.value = GameUiState.Error(
                    topicLabel = initialLabel,
                    message = "Het maken van de vragen duurde te lang. Probeer het opnieuw.",
                    retryRequest = retryRequest
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rootCause = generateSequence<Throwable>(e) { it.cause }.lastOrNull()
                Log.e(
                    TAG,
                    "Failed to generate Wikipedia trivia [${e.javaClass.simpleName}: ${e.message}] root=[${rootCause?.javaClass?.simpleName}: ${rootCause?.message}]",
                    e
                )
                val detail = rootCause?.localizedMessage?.takeIf { it.isNotBlank() && it != e.localizedMessage }
                val message = when {
                    detail != null -> "${e.localizedMessage ?: "Genereren mislukt."} ($detail)"
                    !e.localizedMessage.isNullOrBlank() -> e.localizedMessage!!
                    else -> "Er ging iets mis bij het maken van je Wikipedia-quiz."
                }
                _gameState.value = GameUiState.Error(
                    topicLabel = initialLabel,
                    message = message,
                    retryRequest = retryRequest
                )
            }
        }
    }

    private fun startSpeedBonusTimer() {
        speedTimerJob?.cancel()
        speedTimerJob = viewModelScope.launch {
            while (true) {
                delay(SPEED_TICK_INTERVAL_MS)
                val current = _gameState.value
                if (current !is GameUiState.ActiveQuestion || current.hasAnsweredCurrent || current.answerRevealed) break
                val nextBonus = (current.speedBonusRemaining - 1).coerceAtLeast(0)
                _gameState.value = current.copy(speedBonusRemaining = nextBonus)
                if (nextBonus == 0) break
            }
        }
    }

    fun selectAnswer(optionIndex: Int) {
        val current = _gameState.value as? GameUiState.ActiveQuestion ?: return
        if (current.hasAnsweredCurrent || optionIndex in current.eliminatedIndices) return
        if (optionIndex !in current.currentQuestion.options.indices) return

        speedTimerJob?.cancel()

        val isCorrect = optionIndex == current.currentQuestion.correctIndex
        val (newStreak, newMaxStreak, speedBonus, totalAwarded) = computeScoreDelta(current, isCorrect)

        val record = AnsweredQuestion(
            question = current.currentQuestion,
            selectedIndex = optionIndex,
            pointsAwarded = totalAwarded,
            speedBonus = speedBonus,
            streakAfter = newStreak
        )

        _gameState.value = current.copy(
            score = current.score + totalAwarded,
            streak = newStreak,
            maxStreak = newMaxStreak,
            answeredHistory = current.answeredHistory + record,
            selectedOptionIndex = optionIndex,
            lastPointsEarned = totalAwarded
        )
    }

    fun revealSelfCheckAnswer() {
        val current = _gameState.value as? GameUiState.ActiveQuestion ?: return
        if (current.hasAnsweredCurrent || current.answerRevealed) return
        speedTimerJob?.cancel()
        _gameState.value = current.copy(answerRevealed = true)
    }

    fun gradeSelfCheckAnswer(isCorrect: Boolean) {
        val current = _gameState.value as? GameUiState.ActiveQuestion ?: return
        if (current.hasAnsweredCurrent || !current.answerRevealed) return

        val (newStreak, newMaxStreak, speedBonus, totalAwarded) = computeScoreDelta(current, isCorrect)

        val record = AnsweredQuestion(
            question = current.currentQuestion,
            selectedIndex = if (isCorrect) current.currentQuestion.correctIndex else -1,
            pointsAwarded = totalAwarded,
            speedBonus = speedBonus,
            streakAfter = newStreak,
            isCorrectOverride = isCorrect
        )

        val updatedScore = current.score + totalAwarded
        val updatedHistory = current.answeredHistory + record

        // Immediately advance to the next question (or round summary on the final question)
        if (!current.isLastQuestion) {
            _gameState.value = current.copy(
                currentIndex = current.currentIndex + 1,
                score = updatedScore,
                streak = newStreak,
                maxStreak = newMaxStreak,
                answeredHistory = updatedHistory,
                selectedOptionIndex = null,
                answerRevealed = false,
                selfCheckCorrect = null,
                eliminatedIndices = emptySet(),
                speedBonusRemaining = MAX_SPEED_BONUS,
                lastPointsEarned = totalAwarded
            )
            startSpeedBonusTimer()
        } else {
            val summary = GameUiState.RoundSummary(
                topicTitle = current.topicTitle,
                mode = current.mode,
                difficulty = current.difficulty,
                score = updatedScore,
                maxStreak = newMaxStreak,
                answeredHistory = updatedHistory,
                bookmarkedQuestionIds = current.bookmarkedQuestionIds,
                saveStatus = SaveStatus.SAVING,
                lastRetryRequest = current.lastRetryRequest
            )
            _gameState.value = summary
            persistCompletedRound(summary)
        }
    }

    private data class ScoreDelta(
        val newStreak: Int,
        val newMaxStreak: Int,
        val speedBonus: Int,
        val totalAwarded: Int
    )

    private fun computeScoreDelta(
        current: GameUiState.ActiveQuestion,
        isCorrect: Boolean
    ): ScoreDelta {
        val newStreak = if (isCorrect) current.streak + 1 else 0
        val newMaxStreak = maxOf(current.maxStreak, newStreak)
        val streakMultiplier = when {
            newStreak >= 4 -> 2.0
            newStreak == 3 -> 1.5
            newStreak == 2 -> 1.25
            else -> 1.0
        }
        val basePts = if (isCorrect) (current.difficulty.basePoints * streakMultiplier).toInt() else 0
        val speedBonus = if (isCorrect) current.speedBonusRemaining else 0
        return ScoreDelta(newStreak, newMaxStreak, speedBonus, basePts + speedBonus)
    }

    fun useFiftyFifty() {
        val current = _gameState.value as? GameUiState.ActiveQuestion ?: return
        if (current.fiftyFiftyUsed || current.hasAnsweredCurrent) return

        val wrongIndices = current.currentQuestion.options.indices
            .filter { it != current.currentQuestion.correctIndex }
            .shuffled()
            .take(2)
            .toSet()

        _gameState.value = current.copy(
            eliminatedIndices = wrongIndices,
            fiftyFiftyUsed = true
        )
    }

    fun nextQuestionOrFinish() {
        val current = _gameState.value as? GameUiState.ActiveQuestion ?: return
        if (!current.hasAnsweredCurrent) return

        if (!current.isLastQuestion) {
            _gameState.value = current.copy(
                currentIndex = current.currentIndex + 1,
                selectedOptionIndex = null,
                answerRevealed = false,
                selfCheckCorrect = null,
                eliminatedIndices = emptySet(),
                speedBonusRemaining = MAX_SPEED_BONUS,
                lastPointsEarned = 0
            )
            startSpeedBonusTimer()
        } else {
            val summary = GameUiState.RoundSummary(
                topicTitle = current.topicTitle,
                mode = current.mode,
                difficulty = current.difficulty,
                score = current.score,
                maxStreak = current.maxStreak,
                answeredHistory = current.answeredHistory,
                bookmarkedQuestionIds = current.bookmarkedQuestionIds,
                saveStatus = SaveStatus.SAVING,
                lastRetryRequest = current.lastRetryRequest
            )
            _gameState.value = summary
            persistCompletedRound(summary)
        }
    }

    private fun persistCompletedRound(summary: GameUiState.RoundSummary) {
        viewModelScope.launch {
            val result = progressRepository.recordCompletedRound(
                topicTitle = summary.topicTitle,
                mode = summary.mode,
                difficulty = summary.difficulty,
                score = summary.score,
                correctCount = summary.correctCount,
                totalQuestions = summary.totalQuestions,
                maxStreak = summary.maxStreak,
                articleTitles = summary.answeredHistory.map { it.question.article.title }.distinct()
            )
            val current = _gameState.value
            if (current is GameUiState.RoundSummary) {
                _gameState.value = current.copy(
                    saveStatus = if (result.isSuccess) SaveStatus.SAVED else SaveStatus.FAILED
                )
            }
            if (result.isFailure) {
                _snackbarMessage.value = "Score kon nu niet met de cloud worden gesynchroniseerd."
            }
        }
    }

    private fun resolveThemeAndSubThemeForBookmark(question: TriviaQuestion): Pair<String, String> {
        val retryRequest = when (val state = _gameState.value) {
            is GameUiState.ActiveQuestion -> state.lastRetryRequest
            is GameUiState.RoundSummary -> state.lastRetryRequest
            else -> null
        }
        return when (retryRequest) {
            is RetryRequest.Category -> retryRequest.category.title to retryRequest.subTheme?.title.orEmpty()
            is RetryRequest.Geography -> "Aardrijkskunde" to retryRequest.quizType.shortTitle
            is RetryRequest.Topic -> retryRequest.query.trim().ifBlank { "Algemeen" } to ""
            is RetryRequest.Database -> {
                val theme = retryRequest.themeFilter?.takeIf { it.isNotBlank() }
                    ?: question.article.title.substringBefore("•").trim().ifBlank { "Algemeen" }
                val sub = retryRequest.subThemeFilter?.takeIf { it.isNotBlank() }
                    ?: question.article.title.substringAfter("•", "").trim()
                theme to sub
            }
            RetryRequest.Daily -> "Dagelijkse Wikipedia" to ""
            RetryRequest.Random, null -> "Algemene kennis" to ""
        }
    }

    fun bookmarkQuestion(question: TriviaQuestion) {
        val alreadyBookmarked = when (val state = _gameState.value) {
            is GameUiState.ActiveQuestion -> question.id in state.bookmarkedQuestionIds
            is GameUiState.RoundSummary -> question.id in state.bookmarkedQuestionIds
            else -> false
        }
        if (alreadyBookmarked) {
            _snackbarMessage.value = "Al opgeslagen in je Feitenkluis & curated database."
            return
        }

        val (resolvedTheme, resolvedSubTheme) = resolveThemeAndSubThemeForBookmark(question)
        val resolvedDifficulty = when (val state = _gameState.value) {
            is GameUiState.ActiveQuestion -> state.difficulty
            is GameUiState.RoundSummary -> state.difficulty
            else -> _selectedDifficulty.value
        }

        viewModelScope.launch {
            val existingBank = loadAllBankQuestionsSnapshot()
            val bookmarkResult = progressRepository.saveBookmark(question)
            val curatedResult = progressRepository.upsertBookmarkedAsCuratedQuestion(
                question = question,
                theme = resolvedTheme,
                subTheme = resolvedSubTheme,
                difficulty = resolvedDifficulty,
                existingBank = existingBank
            )

            if (bookmarkResult.isSuccess || curatedResult.isSuccess) {
                val linkedCustomId = curatedResult.getOrNull() ?: question.customQuestionId
                when (val state = _gameState.value) {
                    is GameUiState.ActiveQuestion -> {
                        val updatedQuestions = if (linkedCustomId != null) {
                            state.questions.map { q ->
                                if (q.id == question.id) {
                                    q.copy(
                                        customQuestionId = linkedCustomId,
                                        curated = true,
                                        verified = q.verified ?: false
                                    )
                                } else {
                                    q
                                }
                            }
                        } else {
                            state.questions
                        }
                        _gameState.value = state.copy(
                            questions = updatedQuestions,
                            bookmarkedQuestionIds = state.bookmarkedQuestionIds + question.id
                        )
                    }
                    is GameUiState.RoundSummary -> {
                        _gameState.value = state.copy(
                            bookmarkedQuestionIds = state.bookmarkedQuestionIds + question.id
                        )
                    }
                    else -> Unit
                }
                _snackbarMessage.value = if (curatedResult.isSuccess) {
                    "\"${question.article.title}\" opgeslagen in Feitenkluis & curated database."
                } else {
                    "\"${question.article.title}\" opgeslagen in je Feitenkluis."
                }
            } else {
                _snackbarMessage.value = "Kon het feit niet opslaan. Probeer het opnieuw."
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val result = progressRepository.deleteSession(sessionId)
            if (result.isFailure) {
                _snackbarMessage.value = "Kon quiz niet uit je historie verwijderen."
            }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            val result = progressRepository.deleteBookmark(bookmarkId)
            if (result.isFailure) {
                _snackbarMessage.value = "Kon opgeslagen feit niet verwijderen."
            }
        }
    }

    fun returnToLobby() {
        generationJob?.cancel()
        speedTimerJob?.cancel()
        _gameState.value = GameUiState.Lobby
    }
}
