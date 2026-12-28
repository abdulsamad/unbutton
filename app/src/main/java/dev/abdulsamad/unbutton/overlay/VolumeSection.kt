package dev.abdulsamad.unbutton.overlay

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.ui.LevelSlider
import dev.abdulsamad.unbutton.ui.MorphButton
import dev.abdulsamad.unbutton.volume.VolumeController
import dev.abdulsamad.unbutton.volume.VolumeStream

/** Volume part of the panel: one slider for the relevant stream, more when expanded. */
internal class VolumeSection(
    private val root: View,
    private val volume: VolumeController,
    private val onResize: () -> Unit,
    private val onLeave: () -> Unit,
) {
    private val context = root.context
    private val stream = volume.relevantStream()
    private val slider = root.findViewById<LevelSlider>(R.id.slider)
    private val mute = root.findViewById<MorphButton>(R.id.mute)
    private val expand = root.findViewById<MorphButton>(R.id.expand)
    private val message = root.findViewById<TextView>(R.id.volume_message)
    private val others = root.findViewById<ViewGroup>(R.id.all_streams)
    private val sliders = mutableMapOf(stream to slider)

    init {
        root.findViewById<TextView>(R.id.stream_name).setText(label(stream))
        bind(stream, slider)
        root.findViewById<View>(R.id.volume_up).setOnClickListener { change { volume.step(stream, up = true) } }
        root.findViewById<View>(R.id.volume_down).setOnClickListener { change { volume.step(stream, up = false) } }
        mute.setOnClickListener { change { volume.toggleMute(stream) } }
        expand.setOnClickListener { setExpanded(others.visibility != View.VISIBLE) }
        expand.contentDescription = context.getString(R.string.show_all_volumes)

        if (volume.isFixed) {
            listOf(R.id.volume_up, R.id.volume_down, R.id.mute, R.id.expand)
                .forEach { root.findViewById<View>(it).isEnabled = false }
            slider.isEnabled = false
            message.setText(R.string.volume_fixed)
            message.visibility = View.VISIBLE
        }
        refresh()
    }

    /** Shows current levels. A slider being dragged is left alone. */
    fun refresh() {
        sliders.forEach { (stream, slider) ->
            if (!slider.isPressed) slider.progress = volume.level(stream)
        }
        val muted = volume.isMuted(stream)
        mute.isSelected = muted
        mute.setImageResource(if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume)
        mute.contentDescription = context.getString(if (muted) R.string.unmute else R.string.mute)
    }

    private fun bind(stream: VolumeStream, slider: LevelSlider) {
        slider.contentDescription = context.getString(label(stream))
        slider.max = volume.max(stream)
        slider.min = volume.min(stream)
        slider.progress = volume.level(stream)
        slider.onUserChange = { level -> change { volume.setLevel(stream, level) } }
    }

    private fun change(action: () -> Boolean) {
        if (!action()) askForDoNotDisturbAccess()
        refresh()
    }

    private fun setExpanded(expanded: Boolean) {
        if (expanded && others.childCount == 0) {
            VolumeStream.entries.filter { it != stream }.forEach { other ->
                val row = LayoutInflater.from(context).inflate(R.layout.overlay_stream, others, false)
                row.findViewById<TextView>(R.id.stream_name).setText(label(other))
                val otherSlider = row.findViewById<LevelSlider>(R.id.slider)
                bind(other, otherSlider)
                sliders[other] = otherSlider
                others.addView(row)
            }
        }
        others.visibility = if (expanded) View.VISIBLE else View.GONE
        expand.rotation = if (expanded) 180f else 0f
        expand.contentDescription =
            context.getString(if (expanded) R.string.show_one_volume else R.string.show_all_volumes)
        refresh()
        onResize()
    }

    private fun askForDoNotDisturbAccess() {
        if (message.visibility == View.VISIBLE) return
        message.setText(R.string.allow_dnd)
        message.visibility = View.VISIBLE
        message.setOnClickListener {
            onLeave()
            try {
                openSettings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            } catch (_: ActivityNotFoundException) {
                openSettings(Settings.ACTION_SETTINGS) // Some phones do not have the page.
            }
        }
        onResize()
    }

    private fun openSettings(page: String) =
        context.startActivity(Intent(page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun label(stream: VolumeStream) = when (stream) {
        VolumeStream.MEDIA -> R.string.stream_media
        VolumeStream.RING -> R.string.stream_ring
        VolumeStream.NOTIFICATION -> R.string.stream_notification
        VolumeStream.ALARM -> R.string.stream_alarm
        VolumeStream.CALL -> R.string.stream_call
    }
}
