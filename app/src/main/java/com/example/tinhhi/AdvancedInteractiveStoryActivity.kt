package com.example.tinhhi

import android.graphics.Typeface
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.StyleSpan
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.children
import com.example.tinhhi.database.ItemDatabase
import com.example.tinhhi.databinding.ActivityInteractiveStoryBinding
import com.example.tinhhi.engine.ActionResult
import com.example.tinhhi.engine.Stat
import com.example.tinhhi.engine.StateChange
import com.example.tinhhi.models.ActionType
import com.example.tinhhi.models.PlayerAction
import com.example.tinhhi.ui.CharacterSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

class AdvancedInteractiveStoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInteractiveStoryBinding
    private val viewModel: AdvancedInteractiveStoryViewModel by viewModels()
    private var lastPlayerAction: PlayerAction? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInteractiveStoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        setupObservers()

        if (savedInstanceState == null) {
            handleInitialLaunch()
        }
    }

    private fun handleInitialLaunch() {
        val launchMode = intent.getStringExtra(MainActivity.EXTRA_LAUNCH_MODE)
        if (launchMode == MainActivity.LAUNCH_MODE_NEW) {
            showNewGameDialog()
        } else {
            viewModel.loadGame()
        }
    }

    private fun showNewGameDialog() {
        val input = android.widget.EditText(this).apply { hint = "Nhập tên nhân vật..." }
        AlertDialog.Builder(this)
            .setTitle("Tân Thủ Thí Luyện")
            .setMessage("Xin hãy cho biết quý danh của đạo hữu:")
            .setView(input)
            .setPositiveButton("Bắt Đầu") { _, _ ->
                viewModel.startNewGame(input.text.toString().ifBlank { "Vô Danh Giả" })
            }
            .setCancelable(false)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_story, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_character_sheet -> {
                showCharacterSheet()
                true
            }
            R.id.action_restart_game -> {
                showRestartConfirmationDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showCharacterSheet() {
        val dialog = CharacterSheetDialogFragment.newInstance()
        dialog.show(supportFragmentManager, CharacterSheetDialogFragment.TAG)
    }

    private fun showRestartConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Trùng Sinh")
            .setMessage("Bạn có chắc muốn bắt đầu lại? Mọi tiến trình sẽ bị mất.")
            .setPositiveButton("Quyết Ý") { _, _ ->
                showNewGameDialog()
            }
            .setNegativeButton("Do Dự", null)
            .show()
    }

    private fun setupObservers() {
        viewModel.isLoading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.choicesContainer.children.forEach { it.isEnabled = !isLoading }
        }

        viewModel.gameState.observe(this) { gameState ->
            gameState?.let { state ->
                binding.hpBar.max = state.combatStats.maxHP
                binding.hpBar.progress = state.combatStats.currentHP
                binding.hpText.text = "${state.combatStats.currentHP} / ${state.combatStats.maxHP}"

                binding.qiBar.max = state.combatStats.maxQi
                binding.qiBar.progress = state.combatStats.currentQi
                binding.qiText.text = "${state.combatStats.currentQi} / ${state.combatStats.maxQi}"

                binding.realmText.text = state.cultivationRealm.title

                val realmLevel = state.cultivationRealm.level
                val realmRequirement = 100 * (realmLevel + 1) * (realmLevel + 1) + 500
                binding.cultivationPointsText.text = "Tu Vi: ${state.cultivationPoints} / $realmRequirement"
                binding.coinsText.text = "Linh Thạch: ${state.coins}"
            }
        }

        viewModel.currentTurnData.observe(this) { turnData ->
            if (turnData != null) {
                val storyText = SpannableStringBuilder()
                storyText.append(turnData.storyTurn.scene)

                val resultText = buildResultString(turnData.actionResult)
                if (resultText.isNotBlank()) {
                    storyText.append("\n\n")
                    val start = storyText.length
                    storyText.append(resultText)
                    storyText.setSpan(StyleSpan(Typeface.ITALIC), start, storyText.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }

                binding.storyTextView.text = storyText
                updateChoices(turnData.storyTurn.choices)
                binding.scrollView.post { binding.scrollView.fullScroll(View.FOCUS_DOWN) }
            } else {
                showNewGameDialog()
            }
        }

        viewModel.notification.observe(this) { event ->
            event.getContentIfNotHandled()?.let { message ->
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun buildResultString(result: ActionResult?): String {
        if (result == null) return ""
        val builder = StringBuilder()

        val stateChangesAsText = result.stateChanges.mapNotNull { it.toPlayerFriendlyString() }
        val combinedFeedback = stateChangesAsText.distinct()

        if(combinedFeedback.isNotEmpty()) {
            builder.append("[Kết Quả]:")
            combinedFeedback.forEach { feedback ->
                builder.append("\n- ").append(feedback)
            }
        }

        return builder.toString()
    }

    private fun StateChange.toPlayerFriendlyString(): String? {
        return when (this) {
            is StateChange.StatChange -> {
                // "TỪ ĐIỂN" DỊCH THUẬT
                val statNameInVietnamese = when (this.stat) {
                    Stat.CULTIVATION_POINTS -> "Tu vi"
                    Stat.COMBAT_EXPERIENCE -> "Kinh nghiệm chiến đấu"
                    Stat.QI -> "Nội lực"
                    Stat.HP -> "Sinh lực"
                    Stat.COINS -> "Linh thạch"
                    Stat.STRENGTH -> "Sức mạnh"
                    // Thêm các chỉ số khác vào đây...
                    else -> this.stat.name.lowercase().replaceFirstChar { it.titlecase() } // Mặc định
                }

                val sign = if (this.delta > 0) "+" else ""
                "$statNameInVietnamese $sign${this.delta}"
            }
            is StateChange.ItemChange -> {
                val action = if (this.quantity > 0) "Nhận được" else "Mất"
                val itemName = ItemDatabase.getItem(this.itemId)?.name ?: this.itemId
                "$action ${kotlin.math.abs(this.quantity)} x $itemName"
            }
            else -> null
        }
    }

    private fun updateChoices(choices: List<Choice>) {
        binding.choicesContainer.removeAllViews()
        choices.forEach { choiceData ->
            val button = MaterialButton(this).apply {
                text = choiceData.text
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 8, 0, 8) }

                setOnClickListener {
                    val actionType = try {
                        ActionType.valueOf(choiceData.action_type)
                    } catch (e: Exception) { ActionType.UNKNOWN }

                    val playerAction = PlayerAction(
                        type = actionType,
                        description = choiceData.text,
                        target = choiceData.target_id,
                        intensity = choiceData.intensity ?: "normal",
                        extraParam = choiceData.extra_param
                    )

                    lastPlayerAction = if (actionType == ActionType.RETRY_LAST) lastPlayerAction else playerAction
                    lastPlayerAction?.let { viewModel.processAction(it) }
                }
            }
            binding.choicesContainer.addView(button)
        }
    }
}