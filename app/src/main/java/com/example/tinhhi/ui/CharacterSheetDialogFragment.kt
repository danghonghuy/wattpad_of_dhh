package com.example.tinhhi.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.example.tinhhi.AdvancedInteractiveStoryViewModel
import com.example.tinhhi.database.ItemDatabase
import com.example.tinhhi.databinding.DialogCharacterSheetBinding
import com.example.tinhhi.models.AdvancedGameState

class CharacterSheetDialogFragment : DialogFragment() {

    private var _binding: DialogCharacterSheetBinding? = null
    private val binding get() = _binding!!

    // SỬA Ở ĐÂY: Lấy ViewModel được chia sẻ từ Activity
    private val viewModel: AdvancedInteractiveStoryViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogCharacterSheetBinding.inflate(inflater, container, false)
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Quan sát LiveData từ ViewModel
        viewModel.gameState.observe(viewLifecycleOwner) { gameState ->
            gameState?.let {
                bindDataToViews(it)
            }
        }

        binding.buttonClose.setOnClickListener {
            dismiss()
        }
    }

    private fun bindDataToViews(state: AdvancedGameState) {
        binding.textViewCharacterName.text = "${state.characterName} - ${state.cultivationRealm.title}"
        binding.textViewLevelAndExp.text = "Tu vi: ${state.cultivationPoints} | EXP: ${state.combatExperience}"

        val stats = state.baseStats
        binding.textViewStrength.text = stats.strength.toString()
        binding.textViewAgility.text = stats.agility.toString()
        binding.textViewConstitution.text = stats.constitution.toString()
        binding.textViewIntelligence.text = stats.intelligence.toString()
        binding.textViewPerception.text = stats.perception.toString()
        binding.textViewLuck.text = stats.luck.toString()
        binding.textViewSpirituality.text = stats.spirituality.toString()
        binding.textViewWillpower.text = stats.willpower.toString()

        if (state.equipment.isEmpty()) {
            binding.textViewEquipmentList.text = "Chưa trang bị vật phẩm nào."
        } else {
            val equipmentText = state.equipment.mapNotNull { (_, itemId) ->
                ItemDatabase.getItem(itemId)?.let { item ->
                    "- ${item.type.name.replace("_", " ").lowercase().replaceFirstChar { it.titlecase() }}: ${item.name}"
                }
            }.joinToString("\n")
            binding.textViewEquipmentList.text = equipmentText
        }

        if (state.knownSkills.isEmpty()) {
            binding.textViewSkillsList.text = "Chưa học được kỹ năng nào."
        } else {
            val skillsText = state.knownSkills.values.joinToString("\n") { skill ->
                "- ${skill.name} (Cấp ${skill.level})"
            }
            binding.textViewSkillsList.text = skillsText
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "CharacterSheetDialog"
        // Không cần truyền dữ liệu nữa nên hàm newInstance rất đơn giản
        fun newInstance(): CharacterSheetDialogFragment {
            return CharacterSheetDialogFragment()
        }
    }
}