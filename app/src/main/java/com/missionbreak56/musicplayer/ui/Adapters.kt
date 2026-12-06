package com.missionbreak56.musicplayer.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.missionbreak56.musicplayer.R
import com.missionbreak56.musicplayer.data.Group
import com.missionbreak56.musicplayer.data.Kind
import com.missionbreak56.musicplayer.data.Library
import com.missionbreak56.musicplayer.data.LyricLine
import com.missionbreak56.musicplayer.data.Song
import com.missionbreak56.musicplayer.databinding.ItemLyricBinding
import com.missionbreak56.musicplayer.databinding.ItemSongBinding

class SongAdapter(
    private val onClick: (List<Song>, Int) -> Unit,
    private val onMore: (View, Song) -> Unit
) : RecyclerView.Adapter<SongAdapter.VH>() {
    private var items: List<Song> = emptyList()

    /** Optional per-song line shown instead of "artist | album" (e.g. a lyrics match). */
    var snippets: Map<Long, String> = emptyMap()

    var playingId: Long = -1L
        set(value) {
            if (field != value) {
                field = value
                notifyItemRangeChanged(0, itemCount)
            }
        }

    // ----- Custom order: a drag handle on every row -----

    /** True while the list uses the "Personalizada" sort: rows show a handle to drag them. */
    var reorderMode = false
        set(value) {
            if (field != value) {
                field = value
                notifyItemRangeChanged(0, itemCount)
            }
        }

    var onStartDrag: ((RecyclerView.ViewHolder) -> Unit)? = null

    /** Moves a row while it is dragged. */
    fun move(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        val moved = items.toMutableList()
        moved.add(to, moved.removeAt(from))
        items = moved
        notifyItemMoved(from, to)
    }

    // ----- Multi-select (folders, playlist song picker) -----

    /** While true every row shows a checkbox and tapping a row toggles it. */
    var selecting = false
        private set
    private val selected = linkedSetOf<Long>()

    /** The picker filters the list while searching and must not forget songs hidden by the filter. */
    var keepSelectionOnFilter = false

    var onSelectionChanged: (() -> Unit)? = null

    /** Long press on a row (used to start selecting). */
    var onLongPress: ((Song) -> Unit)? = null

    val selectedCount: Int get() = selected.size

    fun selectedIds(): Set<Long> = selected.toSet()

    fun selectedSongs(): List<Song> = items.filter { it.id in selected }

    fun startSelecting(first: Song? = null) {
        selecting = true
        selected.clear()
        if (first != null) selected.add(first.id)
        notifyItemRangeChanged(0, itemCount)
        onSelectionChanged?.invoke()
    }

    fun stopSelecting() {
        selecting = false
        selected.clear()
        notifyItemRangeChanged(0, itemCount)
        onSelectionChanged?.invoke()
    }

    /** Selects every song in the list, or clears the selection when all were already selected. */
    fun toggleSelectAll() {
        val all = items.map { it.id }
        if (all.isNotEmpty() && selected.containsAll(all)) selected.removeAll(all.toSet()) else selected.addAll(all)
        notifyItemRangeChanged(0, itemCount)
        onSelectionChanged?.invoke()
    }

    fun allSelected(): Boolean = items.isNotEmpty() && selected.containsAll(items.map { it.id })

    private fun toggle(song: Song, position: Int) {
        if (!selected.add(song.id)) selected.remove(song.id)
        notifyItemChanged(position)
        onSelectionChanged?.invoke()
    }

    fun submit(list: List<Song>) {
        if (list == items) return
        val old = items
        val next = list.toList()
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = next.size
            override fun areItemsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition].id == next[newPosition].id
            override fun areContentsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition] == next[newPosition]
        })
        items = next
        if (selecting && !keepSelectionOnFilter) selected.retainAll(next.map { it.id }.toSet())
        diff.dispatchUpdatesTo(this)
        if (selecting) onSelectionChanged?.invoke()
    }

    fun current(): List<Song> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSongBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    inner class VH(private val b: ItemSongBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(song: Song) {
            b.textTitle.text = song.displayTitle
            b.textTitle.setTextColor(if (song.id == playingId) b.root.primaryColor() else b.root.onSurfaceColor())
            val snippet = snippets[song.id]
            b.textSubtitle.text = if (snippet != null) {
                "\u266A $snippet"
            } else {
                "${song.displayArtist} | ${song.displayAlbum}"
            }
            b.textDuration.text = Format.time(song.durationMs)
            ArtLoader.load(b.imageArt, song, 160)
            b.checkSelect.visibility = if (selecting) View.VISIBLE else View.GONE
            b.checkSelect.isChecked = song.id in selected
            b.btnMore.visibility = if (selecting) View.INVISIBLE else View.VISIBLE
            val showHandle = reorderMode && !selecting
            b.dragHandle.visibility = if (showHandle) View.VISIBLE else View.GONE
            b.dragHandle.isLongClickable = showHandle
            b.dragHandle.setOnLongClickListener {
                if (showHandle) {
                    onStartDrag?.invoke(this@VH)
                    true
                } else {
                    false
                }
            }
            b.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                if (selecting) toggle(song, pos) else onClick(items, pos)
            }
            b.root.setOnLongClickListener {
                val handler = onLongPress
                if (handler != null && !selecting) {
                    handler(song)
                    true
                } else {
                    false
                }
            }
            b.btnMore.setOnClickListener { onMore(it, song) }
        }
    }
}

class GroupAdapter(
    private val grid: Boolean,
    private val onClick: (Group) -> Unit
) : RecyclerView.Adapter<GroupAdapter.VH>() {
    private var items: List<Group> = emptyList()

    fun current(): List<Group> = items

    /** Overflow button shown on folder rows (hide folder, photo) and on the user's playlists (photo). */
    var onMore: ((View, Group) -> Unit)? = null

    fun submit(list: List<Group>) {
        if (list == items) return
        val old = items
        val next = list.toList()
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = next.size
            override fun areItemsTheSame(oldPosition: Int, newPosition: Int): Boolean {
                val a = old[oldPosition]; val b = next[newPosition]
                return a.kind == b.kind && a.key == b.key
            }
            override fun areContentsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition] == next[newPosition]
        })
        items = next
        diff.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val layout = if (grid) R.layout.item_album_grid else R.layout.item_group_list
        return VH(LayoutInflater.from(parent.context).inflate(layout, parent, false))
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    override fun getItemCount(): Int = items.size

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val art: ImageView = view.findViewById(R.id.imageArt)
        private val title: TextView = view.findViewById(R.id.textTitle)
        private val subtitle: TextView = view.findViewById(R.id.textSubtitle)

        fun bind(group: Group) {
            val res = itemView.resources
            title.text = group.title
            val count = res.getQuantityString(R.plurals.n_songs, group.songs.size, group.songs.size)
            subtitle.text = if (group.extra.isNotBlank()) "${group.extra} \u00B7 $count" else count

            val customPlaylistArt = group.kind == Kind.PLAYLIST &&
                FolderArt.has(itemView.context, FolderArt.playlistKey(group.key))
            val iconRes = when {
                customPlaylistArt -> 0
                group.kind == Kind.FOLDER -> R.drawable.ic_folder
                group.kind == Kind.GENRE -> R.drawable.ic_genre
                (group.kind == Kind.PLAYLIST || group.kind == Kind.AUTO) && group.songs.isEmpty() ->
                    R.drawable.ic_playlist
                else -> 0
            }
            if (iconRes != 0) {
                val pad = (res.displayMetrics.density * 6).toInt()
                art.setTag(R.id.tag_art, null)
                art.setBackgroundColor(android.graphics.Color.TRANSPARENT)
                art.scaleType = ImageView.ScaleType.CENTER_INSIDE
                art.setPadding(pad, pad, pad, pad)
                art.imageTintList = ColorStateList.valueOf(itemView.primaryColor())
                art.setImageResource(iconRes)
            } else {
                art.scaleType = ImageView.ScaleType.CENTER_CROP
                art.setBackgroundResource(R.color.surface_high)
                art.setPadding(0, 0, 0, 0)
                art.imageTintList = null
                if (customPlaylistArt) {
                    // the picture chosen for the playlist replaces its small cover in the list
                    ArtLoader.loadFolder(art, FolderArt.playlistKey(group.key), 320)
                } else {
                    ArtLoader.load(art, group.songs.firstOrNull(), 320)
                }
            }
            itemView.setOnClickListener { onClick(group) }

            val more: View? = itemView.findViewById(R.id.btnMore)
            val chevron: View? = itemView.findViewById(R.id.chevron)
            val handler = onMore
            if (more != null) {
                val show = handler != null && (group.kind == Kind.FOLDER || group.kind == Kind.PLAYLIST)
                more.visibility = if (show) View.VISIBLE else View.GONE
                chevron?.visibility = if (show) View.GONE else View.VISIBLE
                more.setOnClickListener { v -> handler?.invoke(v, group) }
            }
            itemView.setOnLongClickListener {
                if (handler != null && (group.kind == Kind.FOLDER || group.kind == Kind.PLAYLIST)) {
                    handler(itemView, group)
                    true
                } else {
                    false
                }
            }
        }
    }
}

class QueueEntry(val mediaId: String, val title: String, val artist: String)

class QueueAdapter(
    private val items: MutableList<QueueEntry>,
    private var currentIndex: Int,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<QueueAdapter.VH>() {
    /** Set when the queue can be reordered: each row then shows a drag handle that calls this. */
    var onStartDrag: ((RecyclerView.ViewHolder) -> Unit)? = null

    /** Moves a row while it is being dragged and keeps track of which row is playing. */
    fun move(from: Int, to: Int) {
        if (from == to || from !in items.indices || to !in items.indices) return
        items.add(to, items.removeAt(from))
        currentIndex = when {
            currentIndex == from -> to
            from < currentIndex && to >= currentIndex -> currentIndex - 1
            from > currentIndex && to <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        notifyItemMoved(from, to)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemSongBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position], position)

    override fun getItemCount(): Int = items.size

    inner class VH(private val b: ItemSongBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(entry: QueueEntry, position: Int) {
            b.textTitle.text = entry.title
            b.textTitle.setTextColor(
                if (position == currentIndex) b.root.primaryColor() else b.root.onSurfaceColor()
            )
            b.textSubtitle.text = entry.artist
            b.textDuration.visibility = View.GONE
            val drag = onStartDrag
            if (drag != null) {
                b.btnMore.visibility = View.VISIBLE
                b.btnMore.setImageResource(R.drawable.ic_drag_handle)
                b.btnMore.contentDescription = b.root.context.getString(R.string.cd_drag_handle)
                b.btnMore.isLongClickable = true
                b.btnMore.setOnLongClickListener { drag(this@VH); true }
            } else {
                b.btnMore.visibility = View.GONE
                b.btnMore.setOnLongClickListener(null)
                b.btnMore.isLongClickable = false
            }
            ArtLoader.load(b.imageArt, Library.song(entry.mediaId.toLongOrNull() ?: -1L), 160)
            b.root.setOnClickListener {
                val pos = bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) onClick(pos)
            }
        }
    }
}

class LyricsAdapter(
    private val onLineClick: (LyricLine) -> Unit
) : RecyclerView.Adapter<LyricsAdapter.VH>() {
    private var lines: List<LyricLine> = emptyList()
    private var translations: List<String>? = null
    private var current = -1

    /** Optional colours (used by the full-screen player's coloured background). */
    var colorActive: Int? = null
    var colorIdle: Int? = null

    fun submit(list: List<LyricLine>) {
        val old = lines
        val next = list.toList()
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = old.size
            override fun getNewListSize() = next.size
            override fun areItemsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition].timeMs == next[newPosition].timeMs
            override fun areContentsTheSame(oldPosition: Int, newPosition: Int) = old[oldPosition] == next[newPosition]
        })
        lines = next
        translations = null
        current = -1
        diff.dispatchUpdatesTo(this)
    }

    fun setTranslations(values: List<String>?) {
        translations = values?.takeIf { it.size == lines.size }
        if (lines.isNotEmpty()) notifyItemRangeChanged(0, lines.size)
    }

    fun setCurrent(index: Int) {
        val old = current
        current = index
        if (old >= 0) notifyItemChanged(old)
        if (index >= 0) notifyItemChanged(index)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemLyricBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(lines[position], position)

    override fun getItemCount(): Int = lines.size

    inner class VH(private val b: ItemLyricBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(line: LyricLine, position: Int) {
            val original = b.textOriginal
            val active = position == current
            original.text = line.text.ifBlank { "\u266A" }
            original.setTextColor(
                if (active) colorActive ?: original.primaryColor()
                else colorIdle ?: original.onSurfaceVariantColor()
            )
            original.textSize = if (active) 24f else 20f

            val translated = translations?.getOrNull(position).orEmpty()
            b.textTranslation.text = translated
            b.textTranslation.visibility = if (translated.isBlank()) View.GONE else View.VISIBLE
            b.textTranslation.setTextColor(colorIdle ?: b.textTranslation.onSurfaceVariantColor())
            b.root.setOnClickListener { onLineClick(line) }
        }
    }
}
