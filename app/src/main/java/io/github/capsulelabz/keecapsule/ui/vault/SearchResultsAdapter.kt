package io.github.capsulelabz.keecapsule.ui.vault

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.data.model.SearchResultItem
import io.github.capsulelabz.keecapsule.databinding.ItemVaultNodeBinding
import io.github.capsulelabz.keecapsule.ui.util.bindNodeIcon

/**
 * Rows for vault search results. Reuses the vault list's row layout, but the subtitle shows
 * where the match lives ("Personal › Email") and rows cannot be swiped to delete.
 */
class SearchResultsAdapter(
    private val onResultClick: (SearchResultItem) -> Unit
) : ListAdapter<SearchResultItem, SearchResultsAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemVaultNodeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemVaultNodeBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(result: SearchResultItem) {
            binding.buttonDelete.visibility = View.GONE
            binding.viewForeground.translationX = 0f
            binding.viewForeground.setOnClickListener { onResultClick(result) }
            binding.textSubtitle.text = result.path

            when (val item = result.item) {
                is KeePassGroup -> {
                    binding.textTitle.text = item.name
                    binding.imageIcon.bindNodeIcon(item.customIcon, isGroup = true, title = item.name)
                }
                is KeePassEntry -> {
                    binding.textTitle.text = item.title
                    binding.imageIcon.bindNodeIcon(item.customIcon, isGroup = false, title = item.title)
                }
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<SearchResultItem>() {
        override fun areItemsTheSame(oldItem: SearchResultItem, newItem: SearchResultItem): Boolean =
            uuidOf(oldItem.item) == uuidOf(newItem.item)

        override fun areContentsTheSame(oldItem: SearchResultItem, newItem: SearchResultItem): Boolean =
            oldItem == newItem

        private fun uuidOf(item: Any): String? = when (item) {
            is KeePassGroup -> item.uuid
            is KeePassEntry -> item.uuid
            else -> null
        }
    }
}
