package com.example.grandliftbarbell.ui.exercise.edit

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.example.grandliftbarbell.data.media.ExerciseVideoStore
import com.example.grandliftbarbell.data.media.SaveVideoResult
import com.example.grandliftbarbell.domain.model.Equipment
import com.example.grandliftbarbell.domain.model.Exercise
import com.example.grandliftbarbell.domain.model.ExerciseDraft
import com.example.grandliftbarbell.domain.model.Muscle
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import com.example.grandliftbarbell.domain.model.suggestExerciseNames
import com.example.grandliftbarbell.domain.repository.AddExerciseResult
import com.example.grandliftbarbell.domain.repository.ExerciseRepository
import com.example.grandliftbarbell.domain.repository.UpdateExerciseResult
import com.example.grandliftbarbell.ui.common.appContainer
import com.example.grandliftbarbell.ui.navigation.Routes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ExerciseForm(
    val name: String = "",
    val description: String = "",
    val equipment: Equipment = Equipment.NONE,
    val isBodyweight: Boolean = false,
    val primary: Set<Muscle> = emptySet(),
    val secondary: Set<Muscle> = emptySet(),
    /** Depo jetonu (`local:...`), henüz video yoksa `null`. */
    val videoUri: String? = null,
)

enum class NameError { REQUIRED, EXISTS, TAKEN_BY_DELETED }

enum class VideoError { TOO_LARGE, FAILED }

data class ExerciseEditUiState(
    val isNew: Boolean,
    val isLoading: Boolean,
    /**
     * Uygulamayla gelen hareket (karar 4). Ad alanı kilitli, silme düğmesi yok; kalan alanlar
     * normal şekilde düzenlenir. Depo da aynı kuralı uyguluyor, burası sadece arayüz tarafı.
     */
    val isBuiltIn: Boolean = false,
    val form: ExerciseForm = ExerciseForm(),
    val nameError: NameError? = null,
    val primaryMissing: Boolean = false,
    val isSaving: Boolean = false,
    /** Video kopyalanırken `true`; bu sırada yeni video seçilemez. */
    val isVideoSaving: Boolean = false,
    val videoError: VideoError? = null,
    /** Formdaki videonun oynatılabilir adresi; jeton [ExerciseForm.videoUri] alanında durur. */
    val videoPreview: Uri? = null,
    /** Ad alanının altında gösterilen standart ad önerileri; sadece yeni hareket eklerken dolu. */
    val suggestions: List<String> = emptyList(),
    /** Dolu ise "silinmiş hareket geri getirildi" diyaloğu gösterilir. */
    val restoredName: String? = null,
    /** `true` olunca ekran kapanır. */
    val isDone: Boolean = false,
    /** `true` olunca hareket silinmiştir; form ve detay ekranı birlikte kapanır. */
    val isDeleted: Boolean = false,
)

class ExerciseEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: ExerciseRepository,
    private val videoStore: ExerciseVideoStore,
) : ViewModel() {

    private val exerciseId = savedStateHandle.toRoute<Routes.ExerciseEdit>().exerciseId
    private val isNew = exerciseId == Routes.ExerciseEdit.NEW

    /** Kayıttaki video; kaydetmeden vazgeçilirse bu dosyaya dokunulmamalı. */
    private var savedVideoUri: String? = null

    /** Bu formda kopyalanan dosyalar. Kaydedilmeyenler silinir. */
    private val copiedVideos = mutableSetOf<String>()

    /** Kütüphanedeki aktif hareketlerin adları; bunlar önerilmez. */
    private var takenNameKeys: Set<String> = emptySet()

    // Compose state: TextField'lar senkron güncellensin diye StateFlow yerine bu kullanılıyor.
    var uiState by mutableStateOf(
        ExerciseEditUiState(
            isNew = isNew,
            isLoading = !isNew,
            suggestions = suggestionsFor(""),
        )
    )
        private set

    init {
        if (isNew) {
            viewModelScope.launch {
                repository.observeActiveExercises().collect { exercises ->
                    takenNameKeys = exercises.mapTo(mutableSetOf()) { exerciseNameKey(it.name) }
                    uiState = uiState.copy(suggestions = suggestionsFor(uiState.form.name))
                }
            }
        }
        if (!isNew) {
            viewModelScope.launch {
                val exercise = repository.observeExercise(exerciseId).first()
                uiState = if (exercise == null) {
                    uiState.copy(isLoading = false, isDone = true)
                } else {
                    savedVideoUri = exercise.videoUri
                    uiState.copy(
                        isLoading = false,
                        isBuiltIn = exercise.isBuiltIn,
                        form = exercise.toForm(),
                        videoPreview = videoStore.resolve(exercise.videoUri),
                    )
                }
            }
        }
    }

    /** Yerleşik hareketin adı değişmez (karar 43); alan zaten salt okunur, bu ikinci kapı. */
    fun onNameChange(value: String) {
        if (uiState.isBuiltIn) return
        updateForm(clearNameError = true) { copy(name = value) }
        uiState = uiState.copy(suggestions = suggestionsFor(value))
    }

    /** Öneriler sadece yeni hareket eklerken var; düzenlemede ad zaten girilmiş durumda. */
    private fun suggestionsFor(name: String) =
        if (isNew) suggestExerciseNames(name, taken = takenNameKeys) else emptyList()

    fun onDescriptionChange(value: String) = updateForm { copy(description = value) }

    fun onEquipmentChange(value: Equipment) = updateForm { copy(equipment = value) }

    fun onBodyweightChange(value: Boolean) = updateForm { copy(isBodyweight = value) }

    /** seçilmemiş → birincil → ikincil → seçilmemiş */
    fun onMuscleClick(muscle: Muscle) = updateForm {
        when (muscle) {
            in primary -> copy(primary = primary - muscle, secondary = secondary + muscle)
            in secondary -> copy(secondary = secondary - muscle)
            else -> copy(primary = primary + muscle)
        }
    }

    /**
     * Seçilen ya da çekilen videoyu depoya kopyalar. Kopya bitene kadar form videosu değişmez;
     * kaydetmeden çıkılırsa [onCancel] dosyayı siler.
     */
    fun onVideoPicked(source: Uri) {
        if (uiState.isVideoSaving) return
        uiState = uiState.copy(isVideoSaving = true, videoError = null)
        viewModelScope.launch {
            uiState = when (val result = videoStore.save(source)) {
                is SaveVideoResult.Saved -> {
                    copiedVideos += result.token
                    uiState.copy(
                        isVideoSaving = false,
                        form = uiState.form.copy(videoUri = result.token),
                        videoPreview = videoStore.resolve(result.token),
                    )
                }
                SaveVideoResult.TooLarge ->
                    uiState.copy(isVideoSaving = false, videoError = VideoError.TOO_LARGE)
                SaveVideoResult.Failed ->
                    uiState.copy(isVideoSaving = false, videoError = VideoError.FAILED)
            }
        }
    }

    /** Dosya hemen silinmiyor: kullanıcı kaydetmeden vazgeçerse kayıttaki video yerinde kalmalı. */
    fun onVideoRemove() {
        uiState = uiState.copy(form = uiState.form.copy(videoUri = null), videoPreview = null)
    }

    fun onVideoErrorDismiss() {
        uiState = uiState.copy(videoError = null)
    }

    /**
     * Form kaydedilmeden kapatıldı: bu formda kopyalanan videolar artık kimseye ait değil.
     *
     * Silme işi ViewModel kapanmadan yetişmezse dosyalar diskte kalır; uygulamanın bir sonraki
     * açılışında [com.example.grandliftbarbell.GrandLiftApplication] onları temizler.
     */
    fun onCancel() {
        if (copiedVideos.isEmpty()) return
        val orphans = copiedVideos.toList()
        copiedVideos.clear()
        viewModelScope.launch { orphans.forEach { videoStore.delete(it) } }
    }

    fun save() {
        val form = uiState.form
        val nameError = if (form.name.isBlank()) NameError.REQUIRED else null
        val primaryMissing = form.primary.isEmpty()
        if (nameError != null || primaryMissing) {
            uiState = uiState.copy(nameError = nameError, primaryMissing = primaryMissing)
            return
        }
        if (uiState.isSaving) return
        uiState = uiState.copy(isSaving = true)

        viewModelScope.launch {
            val draft = form.toDraft()
            uiState = if (isNew) {
                when (repository.addExercise(draft)) {
                    is AddExerciseResult.Created -> {
                        commitVideo(draft.videoUri)
                        uiState.copy(isDone = true)
                    }
                    is AddExerciseResult.AlreadyExists ->
                        uiState.copy(isSaving = false, nameError = NameError.EXISTS)
                    is AddExerciseResult.Restored -> {
                        // Geri getirilen kayıt kendi videosuyla geliyor (karar 10: draft uygulanmaz),
                        // buraya kopyalanan dosya sahipsiz kalıyor.
                        discardCopiedVideos()
                        uiState.copy(isSaving = false, restoredName = draft.name)
                    }
                }
            } else {
                when (val result = repository.updateExercise(exerciseId, draft)) {
                    UpdateExerciseResult.Updated -> {
                        commitVideo(draft.videoUri)
                        uiState.copy(isDone = true)
                    }
                    UpdateExerciseResult.NotFound -> {
                        discardCopiedVideos()
                        uiState.copy(isDone = true)
                    }
                    is UpdateExerciseResult.NameTaken -> uiState.copy(
                        isSaving = false,
                        nameError = if (result.isDeleted) NameError.TAKEN_BY_DELETED else NameError.EXISTS,
                    )
                }
            }
        }
    }

    /**
     * Sadece düzenleme modunda ve yerleşik olmayan harekette. Soft delete: geçmiş antrenmanlar
     * etkilenmez. Yerleşik harekette düğme zaten çizilmiyor (karar 43).
     */
    fun delete() {
        if (isNew || uiState.isBuiltIn || uiState.isSaving) return
        uiState = uiState.copy(isSaving = true)
        viewModelScope.launch {
            repository.deleteExercise(exerciseId)
            uiState = uiState.copy(isDeleted = true)
        }
    }

    fun onRestoredDialogDismiss() {
        uiState = uiState.copy(restoredName = null, isDone = true)
    }

    /** Kayıt başarılı: kaydedilen video dışındaki dosyalar (kopyalanıp vazgeçilenler, değiştirilen
     *  eski video) artık kimseye ait değil. */
    private suspend fun commitVideo(savedToken: String?) {
        copiedVideos.filterNot { it == savedToken }.forEach { videoStore.delete(it) }
        copiedVideos.clear()
        if (savedVideoUri != savedToken) videoStore.delete(savedVideoUri)
        savedVideoUri = savedToken
    }

    private suspend fun discardCopiedVideos() {
        val orphans = copiedVideos.toList()
        copiedVideos.clear()
        orphans.forEach { videoStore.delete(it) }
    }

    private inline fun updateForm(clearNameError: Boolean = false, change: ExerciseForm.() -> ExerciseForm) {
        val form = uiState.form.change()
        uiState = uiState.copy(
            form = form,
            nameError = if (clearNameError) null else uiState.nameError,
            primaryMissing = uiState.primaryMissing && form.primary.isEmpty(),
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = appContainer()
                ExerciseEditViewModel(createSavedStateHandle(), c.exerciseRepository, c.exerciseVideoStore)
            }
        }
    }
}

private fun Exercise.toForm() = ExerciseForm(
    name = name,
    description = description,
    equipment = equipment,
    isBodyweight = isBodyweight,
    primary = primaryMuscles,
    secondary = secondaryMuscles,
    videoUri = videoUri,
)

private fun ExerciseForm.toDraft() = ExerciseDraft(
    name = name.trim(),
    description = description.trim(),
    equipment = equipment,
    isBodyweight = isBodyweight,
    primaryMuscles = primary,
    secondaryMuscles = secondary - primary,
    videoUri = videoUri,
)
