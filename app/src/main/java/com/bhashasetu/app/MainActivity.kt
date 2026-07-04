package com.bhashasetu.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bhashasetu.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var recorder: AudioRecorder

    private var isRecording  = false
    private var selectedModel: AsrModel? = null

    // Separate model lists per language tab
    private val assameseModels get() = ModelRepository.forLanguage(Language.ASSAMESE)
    private val bengaliModels  get() = ModelRepository.forLanguage(Language.BENGALI)

    companion object {
        private const val REQUEST_AUDIO = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recorder = AudioRecorder(this)

        setupLanguageTabs()
        setupRecordButton()
        setupActionButtons()
    }

    // ── Language tab + model spinner ─────────────────────────────────────────

    private fun setupLanguageTabs() {
        // Default: Assamese tab selected
        selectLanguage(Language.ASSAMESE)

        binding.tabAssamese.setOnClickListener { selectLanguage(Language.ASSAMESE) }
        binding.tabBengali.setOnClickListener  { selectLanguage(Language.BENGALI)  }

        binding.modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                selectedModel = p?.getItemAtPosition(pos) as? AsrModel
                updateModelBadge()
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun selectLanguage(lang: Language) {
        val models = if (lang == Language.ASSAMESE) assameseModels else bengaliModels
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, models)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.modelSpinner.adapter = adapter

        // Visual tab highlight
        val activeText  = ContextCompat.getColor(this, R.color.white)
        val inactiveText = ContextCompat.getColor(this, R.color.tab_inactive_text)
        val activeBg    = ContextCompat.getColor(this, R.color.accent_gold)
        val inactiveBg  = ContextCompat.getColor(this, R.color.tab_inactive_bg)

        if (lang == Language.ASSAMESE) {
            binding.tabAssamese.setBackgroundColor(activeBg)
            binding.tabAssamese.setTextColor(activeText)
            binding.tabBengali.setBackgroundColor(inactiveBg)
            binding.tabBengali.setTextColor(inactiveText)
        } else {
            binding.tabBengali.setBackgroundColor(activeBg)
            binding.tabBengali.setTextColor(activeText)
            binding.tabAssamese.setBackgroundColor(inactiveBg)
            binding.tabAssamese.setTextColor(inactiveText)
        }
    }

    private fun updateModelBadge() {
        val m = selectedModel ?: return
        binding.modelBadge.text = "⚙ ${m.architecture}"
    }

    // ── Record button ────────────────────────────────────────────────────────

    private fun setupRecordButton() {
        binding.btnRecord.setOnClickListener {
            if (!hasAudioPermission()) {
                requestAudioPermission(); return@setOnClickListener
            }
            if (isRecording) stopRecording() else startRecording()
        }
    }

    private fun startRecording() {
        if (selectedModel == null) {
            toast("Please select a model first"); return
        }
        isRecording = true
        binding.btnRecord.text      = "⏹  Stop"
        binding.btnRecord.setBackgroundColor(ContextCompat.getColor(this, R.color.stop_red))
        binding.waveform.startAnimation()
        binding.statusText.text     = "Recording…"
        binding.transcriptionCard.visibility = View.GONE
        recorder.startRecording()
    }

    private fun stopRecording() {
        isRecording = false
        binding.btnRecord.text = "● Record"
        binding.btnRecord.setBackgroundColor(ContextCompat.getColor(this, R.color.accent_gold))
        binding.waveform.stopAnimation()
        transcribeRecording()
    }

    // ── Transcription ────────────────────────────────────────────────────────

    private fun transcribeRecording() {
        val model = selectedModel ?: return
        val audioFile = recorder.stopRecording()

        binding.statusText.text    = "Uploading audio…"
        binding.progressBar.visibility = View.VISIBLE
        binding.btnRecord.isEnabled    = false

        lifecycleScope.launch {
            val result = HuggingFaceApi.transcribe(
                modelId   = model.modelId,
                audioFile = audioFile,
                onStatus  = { msg -> runOnUiThread { binding.statusText.text = msg } }
            )

            binding.progressBar.visibility = View.GONE
            binding.btnRecord.isEnabled    = true

            result.fold(
                onSuccess = { text ->
                    binding.statusText.text = "✓ Done  ·  ${model.displayName}"
                    binding.transcriptionText.text = text
                    binding.transcriptionCard.visibility = View.VISIBLE
                    binding.btnCopy.visibility  = View.VISIBLE
                    binding.btnShare.visibility = View.VISIBLE
                },
                onFailure = { err ->
                    binding.statusText.text = "⚠ ${err.message}"
                    binding.transcriptionCard.visibility = View.GONE
                }
            )
        }
    }

    // ── Copy / Share ─────────────────────────────────────────────────────────

    private fun setupActionButtons() {
        binding.btnCopy.setOnClickListener {
            val text = binding.transcriptionText.text.toString()
            val cm = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("BhashaSetu transcription", text))
            toast("Copied to clipboard")
        }

        binding.btnShare.setOnClickListener {
            val text = binding.transcriptionText.text.toString()
            startActivity(Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }, "Share transcription"
            ))
        }

        binding.btnClear.setOnClickListener {
            binding.transcriptionCard.visibility = View.GONE
            binding.btnCopy.visibility           = View.GONE
            binding.btnShare.visibility          = View.GONE
            binding.statusText.text              = "Choose a language, pick a model, then record."
        }
    }

    // ── Permission helpers ───────────────────────────────────────────────────

    private fun hasAudioPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    private fun requestAudioPermission() =
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(req, perms, results)
        if (req == REQUEST_AUDIO && results.firstOrNull() == PackageManager.PERMISSION_GRANTED)
            startRecording()
        else
            toast("Microphone permission is required to record audio.")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
