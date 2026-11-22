package com.nkwabyte.cropdiseasedetection.common.navigation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nkwabyte.cropdiseasedetection.common.model.AppData
import com.nkwabyte.cropdiseasedetection.common.model.DetectionModelCatalog
import com.nkwabyte.cropdiseasedetection.common.models.ModelDownloadManager
import com.nkwabyte.cropdiseasedetection.common.model.DetectionResult
import com.nkwabyte.cropdiseasedetection.common.model.RecommendationLanguage
import com.nkwabyte.cropdiseasedetection.common.model.UserRole
import com.nkwabyte.cropdiseasedetection.common.utils.SettingsManager
import com.nkwabyte.cropdiseasedetection.data.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AppViewModel(
    private val settingsManager: SettingsManager,
    private val syncRepository: SyncRepository,
    private val modelDownloads: ModelDownloadManager,
) : ViewModel() {
    private val _appState = MutableStateFlow(
        AppData(
            selectedCrop = null,
            selectedCropId = null,
            selectedImageByteArray = null,
            detectionResult = emptyList(),
            isLoading = false,
            errorMessage = null,
            selectedTheme = settingsManager.getTheme(),
            classifierThreshold = settingsManager.getClassifierThreshold(),
            iouThreshold = settingsManager.getIouThreshold(),
            detectionThreshold = settingsManager.getDetectionThreshold(),
            recommendationLanguage = runCatching {
                RecommendationLanguage.valueOf(settingsManager.getRecommendationLanguage())
            }.getOrDefault(RecommendationLanguage.ENGLISH),
            selectedDetectionModel = modelDownloads.resolve(settingsManager.getDetectionModel()).id
        )
    )
    val appState: StateFlow<AppData> = _appState.asStateFlow()

    init {
        println("AppViewModel initialized with state: ${_appState.value}")
    }

    fun loadUserRole() {
        viewModelScope.launch {
            val role = syncRepository.getUserRole()
            _appState.update { it.copy(userRole = role) }
        }
    }

    fun setUserRole(role: UserRole) {
        _appState.update { it.copy(userRole = role) }
    }

    fun setRecommendationLanguage(language: RecommendationLanguage) {
        settingsManager.setRecommendationLanguage(language.name)
        _appState.update { it.copy(recommendationLanguage = language) }
    }

    /**
     * Records the user's crop choice.
     *
     * @param crop the translated display name, for the UI only.
     * @param cropId the canonical [SupportedCrop] id, which is what the
     *        detection pipeline routes on.
     */
    fun setSelectedCrop(crop: String, cropId: String) {
        _appState.update { currentState ->
            currentState.copy(
                selectedCrop = crop,
                selectedCropId = cropId,
                selectedImageByteArray = null,
                detectionResult = emptyList()
            )
        }
    }

    fun setDetectionResult(result: List<DetectionResult>) {
        _appState.update { currentState ->
            currentState.copy(
                detectionResult = result,
                isLoading = false,
                errorMessage = null
            )
        }
    }

    fun setSelectedImageByteArray(byteArray: ByteArray?) {
        _appState.update { currentState ->
            currentState.copy(
                selectedImageByteArray = byteArray,
                detectionResult = emptyList(),
                isLoading = false,
                errorMessage = null
            )
        }
    }

    fun clearSelectedImageByteArray() {
        _appState.update { currentState ->
            currentState.copy(
                selectedImageByteArray = null,
                detectionResult = emptyList(),
                isLoading = false,
                errorMessage = null
            )
        }
    }

    fun setLoading(isLoading: Boolean) {
        _appState.update { currentState ->
            currentState.copy(
                isLoading = isLoading,
                errorMessage = null
            )
        }
    }

    fun setErrorMessage(errorMessage: String?) {
        _appState.update { currentState ->
            currentState.copy(
                errorMessage = errorMessage,
                isLoading = false
            )
        }
    }

    fun setSelectedTheme(theme: String) {
        settingsManager.setTheme(theme)
        _appState.update { currentState ->
            currentState.copy(selectedTheme = theme)
        }
    }

    fun setClassifierThreshold(value: Float) {
        settingsManager.setClassifierThreshold(value)
        _appState.update { it.copy(classifierThreshold = value) }
    }

    fun setIouThreshold(value: Float) {
        settingsManager.setIouThreshold(value)
        _appState.update { it.copy(iouThreshold = value) }
    }

    fun setDetectionThreshold(value: Float) {
        settingsManager.setDetectionThreshold(value)
        _appState.update { it.copy(detectionThreshold = value) }
    }

    /** Selects a detector. A downloadable one is only selected once its weights are on
     *  the device — call [downloadDetectionModel] first. */
    fun setSelectedDetectionModel(model: String) {
        if (!modelDownloads.isReady(model)) return
        val changed = model != settingsManager.getDetectionModel()
        settingsManager.setDetectionModel(model)
        _appState.update { it.copy(selectedDetectionModel = model) }
        // Each detector has its own calibrated default (RT-DETR-L 0.50, YOLO26n 0.10);
        // switching models resets the slider to it, and the user may adjust it afterwards.
        if (changed) setDetectionThreshold(DetectionModelCatalog.byId(model).defaultDetectionThreshold)
    }

    /** Downloads a model's weights and switches to it when the download finishes. */
    fun downloadDetectionModel(model: String) {
        modelDownloads.download(model) { setSelectedDetectionModel(model) }
    }

    /** Goes back to the bundled default detector. */
    fun useDefaultDetectionModel() = setSelectedDetectionModel(DetectionModelCatalog.default.id)

    /** Deletes a downloaded model, falling back to the default if it was in use. */
    fun deleteDownloadedModel(model: String) {
        modelDownloads.delete(model)
        if (_appState.value.selectedDetectionModel == model) useDefaultDetectionModel()
    }

    fun reset() {
        _appState.update { currentState ->
            AppData(
                selectedCrop = null,
                selectedCropId = null,
                selectedImageByteArray = null,
                detectionResult = emptyList(),
                isLoading = false,
                errorMessage = null,
                selectedTheme = currentState.selectedTheme,
                classifierThreshold = currentState.classifierThreshold,
                iouThreshold = currentState.iouThreshold,
                detectionThreshold = currentState.detectionThreshold,
                userRole = currentState.userRole,
                recommendationLanguage = currentState.recommendationLanguage,
                selectedDetectionModel = currentState.selectedDetectionModel
            )
        }
    }
}
