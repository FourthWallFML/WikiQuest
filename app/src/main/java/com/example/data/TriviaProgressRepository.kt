package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BookmarkedFact
import com.example.model.QuizMode
import com.example.model.QuizSession
import com.example.model.TriviaDifficulty
import com.example.model.TriviaQuestion
import com.example.model.UserStats
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TriviaProgressRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun observeUserStats(): Flow<UserStats> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserStats::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserStats(
                        userId = uid,
                        displayName = auth.currentUser?.displayName?.take(80)?.ifBlank { "Wiki-ontdekker" } ?: "Wiki-ontdekker"
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeSessions(): Flow<List<QuizSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid)
                .collection("sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QuizSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(): Flow<List<BookmarkedFact>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid)
                .collection("bookmarks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookmarkedFact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordCompletedRound(
        topicTitle: String,
        mode: QuizMode,
        difficulty: TriviaDifficulty,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        maxStreak: Int,
        articleTitles: List<String>
    ): Result<Unit> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            val safeTopic = topicTitle.trim().take(120).ifBlank { "Wikipedia-quiz" }
            val safeTotal = totalQuestions.coerceIn(1, 60)
            val safeCorrect = correctCount.coerceIn(0, safeTotal)
            val safeScore = score.coerceIn(0, 100000)
            val safeStreak = maxStreak.coerceIn(0, 60)
            val safeArticles = articleTitles.map { it.trim().take(100) }.filter { it.isNotBlank() }.take(10)

            val sessionRef = db.collection("users").document(uid)
                .collection("sessions").document()
            currentPath = sessionRef.path

            val sessionPayload = mapOf(
                "userId" to uid,
                "topicTitle" to safeTopic,
                "mode" to mode.name,
                "difficulty" to difficulty.name,
                "score" to safeScore,
                "correctCount" to safeCorrect,
                "totalQuestions" to safeTotal,
                "maxStreak" to safeStreak,
                "articleTitles" to safeArticles,
                "createdAt" to FieldValue.serverTimestamp()
            )
            sessionRef.set(sessionPayload).await()

            val userRef = db.collection("users").document(uid)
            currentPath = userRef.path
            val displayName = auth.currentUser?.displayName?.trim()?.take(80)?.ifBlank { "Wiki-ontdekker" }
                ?: "Wiki-ontdekker"

            val existingSnap = userRef.get().await()
            if (!existingSnap.exists()) {
                val statsPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "totalGames" to 1L,
                    "totalCorrect" to safeCorrect.toLong(),
                    "totalQuestions" to safeTotal.toLong(),
                    "highScore" to safeScore.toLong(),
                    "bestStreak" to safeStreak.toLong(),
                    "totalScore" to safeScore.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(statsPayload).await()
            } else {
                val prevGames = (existingSnap.data?.get("totalGames") as? Number)?.toLong() ?: 0L
                val prevCorrect = (existingSnap.data?.get("totalCorrect") as? Number)?.toLong() ?: 0L
                val prevQuestions = (existingSnap.data?.get("totalQuestions") as? Number)?.toLong() ?: 0L
                val prevHigh = (existingSnap.data?.get("highScore") as? Number)?.toLong() ?: 0L
                val prevStreak = (existingSnap.data?.get("bestStreak") as? Number)?.toLong() ?: 0L
                val prevTotalScore = (existingSnap.data?.get("totalScore") as? Number)?.toLong() ?: 0L

                val updatePayload = mapOf(
                    "displayName" to displayName,
                    "totalGames" to (prevGames + 1L).coerceAtMost(100000L),
                    "totalCorrect" to (prevCorrect + safeCorrect).coerceAtMost(1000000L),
                    "totalQuestions" to (prevQuestions + safeTotal).coerceAtMost(1000000L),
                    "highScore" to maxOf(prevHigh, safeScore.toLong()).coerceAtMost(1000000L),
                    "bestStreak" to maxOf(prevStreak, safeStreak.toLong()).coerceAtMost(1000L),
                    "totalScore" to (prevTotalScore + safeScore).coerceAtMost(100000000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.update(updatePayload).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(question: TriviaQuestion): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document()
            docPath = ref.path

            val safeAnswer = question.options.getOrElse(question.correctIndex) { "" }
                .trim().take(200).ifBlank { "Geverifieerd feit" }
            val safeUrl = question.article.wikiUrl.trim().take(600)
                .ifBlank { "https://nl.wikipedia.org" }
            val safeThumb = question.article.thumbnailUrl?.trim()?.take(600)?.takeIf { it.isNotBlank() }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "articleTitle" to question.article.title.trim().take(160).ifBlank { "Wikipedia" },
                "question" to question.question.trim().take(500).ifBlank { "Wikipedia-quiz" },
                "answer" to safeAnswer,
                "explanation" to question.funFact.trim().take(1000).ifBlank { question.explanation.trim().take(1000) },
                "wikiUrl" to safeUrl,
                "thumbnailUrl" to safeThumb,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(bookmarkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            require(bookmarkId.isNotBlank()) { "Bookmark ID must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document(bookmarkId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeCustomQuestions(): Flow<List<com.example.model.CustomQuestion>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/customQuestions"
        emitAll(
            db.collection("users").document(uid)
                .collection("customQuestions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        com.example.model.CustomQuestion::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun importCustomQuestions(drafts: List<CustomQuestionDraft>): Result<Int> {
        val uidOrUnauth = auth.currentUser?.uid ?: "unauthenticated"
        val collectionPath = "users/$uidOrUnauth/customQuestions"
        return try {
            val uid = requireUserId()
            require(drafts.isNotEmpty()) { "Geen vragen om te importeren." }
            val collection = db.collection("users").document(uid).collection("customQuestions")
            var importedCount = 0

            // Commit in safe batches of 400 (Firestore hard limit is 500 writes/batch)
            for (chunk in drafts.chunked(400)) {
                val batch = db.batch()
                for (draft in chunk) {
                    val safeQuestion = draft.question.trim().take(500)
                    val safeAnswer = draft.correctAnswer.trim().take(200)
                    if (safeQuestion.isBlank() || safeAnswer.isBlank()) continue
                    val safeAlts = draft.alternativeAnswers
                        .map { it.trim().take(200) }
                        .filter { it.isNotBlank() && !it.equals(safeAnswer, ignoreCase = true) }
                        .distinct()
                        .take(8)
                    val safeTheme = draft.theme.trim().take(80).ifBlank { "Algemeen" }
                    val safeSubTheme = draft.subTheme.trim().take(80)
                    val safeDifficulty = draft.difficulty.trim().take(40)
                    val safeImageUrl = draft.imageUrl.trim().take(1000)

                    val ref = collection.document()
                    val payload = mapOf(
                        "userId" to uid,
                        "question" to safeQuestion,
                        "correctAnswer" to safeAnswer,
                        "alternativeAnswers" to safeAlts,
                        "theme" to safeTheme,
                        "subTheme" to safeSubTheme,
                        "curated" to draft.curated,
                        "verified" to draft.verified,
                        "difficulty" to safeDifficulty,
                        "imageUrl" to safeImageUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(ref, payload)
                    importedCount++
                }
                batch.commit().await()
            }

            Result.success(importedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, collectionPath)
            Result.failure(e)
        }
    }

    suspend fun upsertBookmarkedAsCuratedQuestion(
        question: TriviaQuestion,
        theme: String,
        subTheme: String,
        difficulty: TriviaDifficulty,
        existingBank: List<com.example.model.CustomQuestion>
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customQuestions"
        return try {
            val uid = requireUserId()
            val collection = db.collection("users").document(uid).collection("customQuestions")

            // 1. If already linked to a database question, simply mark curated = true
            val linkedId = question.customQuestionId?.takeIf { it.isNotBlank() }
            if (linkedId != null) {
                val ref = collection.document(linkedId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "curated" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(linkedId)
            }

            val safeQuestion = question.question.trim().take(500).ifBlank { "Wikipedia-quiz" }
            val safeAnswer = question.primaryAnswer.trim().take(200).ifBlank { "Onbekend" }

            // 2. Avoid duplicates if an identical question already exists in the bank; promote it to curated = true
            val existingMatch = existingBank.firstOrNull {
                it.id.isNotBlank() && it.question.trim().equals(safeQuestion, ignoreCase = true)
            }
            if (existingMatch != null) {
                val ref = collection.document(existingMatch.id)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "curated" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(existingMatch.id)
            }

            // 3. Create new curated question entry with wrong options, difficulty, and image preserved
            val safeAlts = question.options
                .map { it.trim().take(200) }
                .filter { it.isNotBlank() && !it.equals(safeAnswer, ignoreCase = true) }
                .distinctBy { it.lowercase() }
                .take(8)
            val safeTheme = theme.trim().take(80).ifBlank { "Algemeen" }
            val safeSubTheme = subTheme.trim().take(80)
            val resolvedImageUrl = when (val media = question.media) {
                is com.example.model.QuestionMedia.Photo -> media.imageUrl
                is com.example.model.QuestionMedia.Flag -> media.flagImageUrl
                is com.example.model.QuestionMedia.CountryBadge -> media.flagImageUrl
                else -> question.article.thumbnailUrl.orEmpty()
            }.trim().take(1000)

            val ref = collection.document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "question" to safeQuestion,
                "correctAnswer" to safeAnswer,
                "alternativeAnswers" to safeAlts,
                "theme" to safeTheme,
                "subTheme" to safeSubTheme,
                "curated" to true,
                "verified" to (question.verified ?: false),
                "difficulty" to difficulty.name,
                "imageUrl" to resolvedImageUrl,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCustomQuestionCurated(questionId: String, curated: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customQuestions/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank()) { "Question ID must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("customQuestions").document(questionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "curated" to curated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleCustomQuestionVerified(questionId: String, verified: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customQuestions/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank()) { "Question ID must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("customQuestions").document(questionId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomQuestion(questionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/customQuestions/$questionId"
        return try {
            val uid = requireUserId()
            require(questionId.isNotBlank()) { "Question ID must not be blank" }
            val ref = db.collection("users").document(uid)
                .collection("customQuestions").document(questionId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
