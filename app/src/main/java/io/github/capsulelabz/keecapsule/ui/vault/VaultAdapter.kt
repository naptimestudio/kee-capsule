package io.github.capsulelabz.keecapsule.ui.vault

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import io.github.capsulelabz.keecapsule.R
import io.github.capsulelabz.keecapsule.data.model.KeePassEntry
import io.github.capsulelabz.keecapsule.data.model.KeePassGroup
import io.github.capsulelabz.keecapsule.databinding.ItemVaultNodeBinding
import io.github.capsulelabz.keecapsule.ui.util.KeePassIconResolver
import kotlin.math.abs

class VaultAdapter(
    private val onGroupClick: (KeePassGroup) -> Unit,
    private val onEntryClick: (KeePassEntry) -> Unit,
    private val onDeleteClick: (Any, Int) -> Unit
) : ListAdapter<Any, VaultAdapter.ViewHolder>(DiffCallback()) {
    fun setData(group: KeePassGroup) {
        val newItems = mutableListOf<Any>()
        newItems.addAll(group.subGroups)
        newItems.addAll(group.entries)
        submitList(newItems)
    }

    fun getItemAt(position: Int): Any? = if (position in 0 until currentList.size) getItem(position) else null

    fun closeSwipeAt(position: Int) {
        notifyItemChanged(position)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemVaultNodeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item)
    }

    class DiffCallback : DiffUtil.ItemCallback<Any>() {
        override fun areItemsTheSame(oldItem: Any, newItem: Any): Boolean = when (oldItem) {
            is KeePassGroup -> newItem is KeePassGroup && oldItem.uuid == newItem.uuid
            is KeePassEntry -> newItem is KeePassEntry && oldItem.uuid == newItem.uuid
            else -> false
        }

        override fun areContentsTheSame(oldItem: Any, newItem: Any): Boolean = when (oldItem) {
            is KeePassGroup -> newItem is KeePassGroup && oldItem == newItem
            is KeePassEntry -> newItem is KeePassEntry && oldItem == newItem
            else -> false
        }
    }

    inner class ViewHolder(val binding: ItemVaultNodeBinding) : RecyclerView.ViewHolder(binding.root) {
        @SuppressLint("ClickableViewAccessibility")
        fun bind(item: Any) {
            val context = binding.root.context
            binding.viewForeground.translationX = 0f

            binding.buttonDelete.setOnClickListener {
                onDeleteClick(item, bindingAdapterPosition)
            }

            binding.viewForeground.setOnClickListener {
                when (item) {
                    is KeePassGroup -> onGroupClick(item)
                    is KeePassEntry -> onEntryClick(item)
                }
            }

            val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
            val swipeDistancePx =
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    72f,
                    context.resources.displayMetrics // 64dp button + 8dp spacing
                )

            var startX = 0f
            var startY = 0f
            var initialTranslationX = 0f
            var isDragging = false

            binding.viewForeground.setOnTouchListener { view, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = event.rawX
                        startY = event.rawY
                        initialTranslationX = view.translationX
                        isDragging = false
                        false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - startX
                        val dy = event.rawY - startY

                        if (!isDragging && abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                            isDragging = true
                            view.parent.requestDisallowInterceptTouchEvent(true)
                        }

                        if (isDragging) {
                            val newTranslation = (initialTranslationX + dx).coerceIn(-swipeDistancePx, 0f)
                            view.translationX = newTranslation
                            true
                        } else {
                            false
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (isDragging) {
                            val targetX = if (view.translationX < -swipeDistancePx / 2) -swipeDistancePx else 0f
                            view
                                .animate()
                                .translationX(targetX)
                                .setDuration(150)
                                .start()
                            view.parent.requestDisallowInterceptTouchEvent(false)
                            true
                        } else {
                            if (event.actionMasked == MotionEvent.ACTION_UP) {
                                if (view.translationX < 0f) {
                                    view
                                        .animate()
                                        .translationX(0f)
                                        .setDuration(150)
                                        .start()
                                } else {
                                    view.performClick()
                                }
                            }
                            false
                        }
                    }
                    else -> false
                }
            }

            when (item) {
                is KeePassGroup -> {
                    binding.textTitle.text = item.name
                    binding.textSubtitle.text = context.getString(R.string.group_subtitle, item.entries.size, item.subGroups.size)
                    setupIcon(item.customIcon, true)
                }
                is KeePassEntry -> {
                    binding.textTitle.text = item.title
                    binding.textSubtitle.text = item.username.ifEmpty { context.getString(R.string.no_username) }
                    setupIcon(item.customIcon, false)
                }
            }
        }

        private fun setupIcon(customIcon: ByteArray?, isGroup: Boolean) {
            val context = binding.root.context
            binding.imageIcon.setImageDrawable(null)

            if (customIcon != null && customIcon.isNotEmpty()) {
                val bitmap = BitmapFactory.decodeByteArray(customIcon, 0, customIcon.size)
                if (bitmap != null) {
                    binding.imageIcon.setImageBitmap(bitmap)
                    binding.imageIcon.imageTintList = null
                    return
                }
            }

            binding.imageIcon.setImageResource(KeePassIconResolver.getIconResource(isGroup))
            binding.imageIcon.imageTintList = context.getColorStateList(android.R.color.darker_gray)
        }
    }
}
