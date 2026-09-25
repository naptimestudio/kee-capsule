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
import io.github.capsulelabz.keecapsule.ui.util.bindNodeIcon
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
                        } else if (event.actionMasked == MotionEvent.ACTION_UP && view.translationX < 0f) {
                            // A tap on a swiped-open row only closes it. Consume the event so
                            // the row's click listener does not also fire.
                            view
                                .animate()
                                .translationX(0f)
                                .setDuration(150)
                                .start()
                            view.isPressed = false
                            true
                        } else {
                            // A plain tap: return false and let the view's own click handling
                            // fire the click listener once. Calling performClick() here as well
                            // made every tap fire twice, entering a group twice (so the first
                            // Back returned to the same group) or opening whatever item the
                            // list had just rebound into this row.
                            false
                        }
                    }
                    else -> false
                }
            }

            when (item) {
                is KeePassGroup -> {
                    binding.textTitle.text = item.name
                    binding.textSubtitle.text = context.getString(R.string.group_subtitle, item.entryCount, item.groupCount)
                    binding.imageIcon.bindNodeIcon(item.customIcon, isGroup = true, title = item.name)
                }
                is KeePassEntry -> {
                    binding.textTitle.text = item.title
                    binding.textSubtitle.text = item.username.ifEmpty { context.getString(R.string.no_username) }
                    binding.imageIcon.bindNodeIcon(item.customIcon, isGroup = false, title = item.title)
                }
            }
        }
    }
}
