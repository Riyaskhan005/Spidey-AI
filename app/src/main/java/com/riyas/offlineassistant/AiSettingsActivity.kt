package com.riyas.thingsrio

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AiSettingsActivity : AppCompatActivity() {

    private lateinit var settingsStore: AiSettingsStore
    private lateinit var providerGroup: RadioGroup
    private lateinit var modelInput: EditText
    private lateinit var apiKeyInput: EditText
    private lateinit var tavilyApiKeyInput: EditText
    private lateinit var geminiTtsVoiceSpinner: Spinner
    private val drafts = mutableMapOf<AiProvider, AiSettings>()
    private var selectedProvider = AiProvider.GROK

    private val providerRadioIds = mapOf(
        AiProvider.GEMINI to R.id.providerGemini,
        AiProvider.GROK to R.id.providerGrok,
        AiProvider.GROQ to R.id.providerGroq,
        AiProvider.OPENAI to R.id.providerOpenAi,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_settings)

        settingsStore = AiSettingsStore(this)
        providerGroup = findViewById(R.id.providerGroup)
        modelInput = findViewById(R.id.modelInput)
        apiKeyInput = findViewById(R.id.apiKeyInput)
        tavilyApiKeyInput = findViewById(R.id.tavilyApiKeyInput)
        geminiTtsVoiceSpinner = findViewById(R.id.geminiTtsVoiceSpinner)
        geminiTtsVoiceSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            GeminiTtsProtocol.availableVoices.map { it.first },
        )
        val savedVoice = settingsStore.loadGeminiTtsVoice()
        geminiTtsVoiceSpinner.setSelection(
            GeminiTtsProtocol.availableVoices.indexOfFirst { it.second == savedVoice }.coerceAtLeast(0),
        )

        selectedProvider = settingsStore.load().provider
        tavilyApiKeyInput.setText(settingsStore.loadTavilyApiKey())
        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        providerGroup.check(providerRadioIds.getValue(selectedProvider))
        showProfile(settingsStore.load(selectedProvider))
        providerGroup.setOnCheckedChangeListener { _, checkedId ->
            val nextProvider = providerRadioIds.entries.firstOrNull { it.value == checkedId }?.key
                ?: return@setOnCheckedChangeListener
            if (nextProvider == selectedProvider) return@setOnCheckedChangeListener
            drafts[selectedProvider] = currentProfile()
            selectedProvider = nextProvider
            showProfile(drafts[nextProvider] ?: settingsStore.load(nextProvider))
        }
        findViewById<MaterialButton>(R.id.saveButton).setOnClickListener { saveSettings() }
    }

    private fun showProfile(settings: AiSettings) {
        modelInput.setText(settings.model)
        apiKeyInput.setText(settings.apiKey)
    }

    private fun currentProfile(): AiSettings {
        val saved = drafts[selectedProvider] ?: settingsStore.load(selectedProvider)
        return saved.copy(
            provider = selectedProvider,
            apiKey = apiKeyInput.text.toString(),
            model = modelInput.text.toString(),
        )
    }

    private fun saveSettings() {
        val active = currentProfile()
        if (active.model.isBlank()) {
            modelInput.error = "Enter a model name"
            return
        }
        settingsStore.saveTavilyApiKey(tavilyApiKeyInput.text.toString())
        settingsStore.saveGeminiTtsVoice(
            GeminiTtsProtocol.availableVoices[geminiTtsVoiceSpinner.selectedItemPosition].second,
        )
        drafts[selectedProvider] = active
        drafts.forEach { (provider, settings) ->
            settingsStore.save(settings, selectProvider = provider == selectedProvider)
        }
        setResult(RESULT_OK, Intent())
        Toast.makeText(this, "${selectedProvider.label} settings saved", Toast.LENGTH_SHORT).show()
        finish()
    }
}
