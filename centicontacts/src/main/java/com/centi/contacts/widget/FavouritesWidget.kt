package com.centi.contacts.widget

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.ContactsContract
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.centi.contacts.MainActivity
import com.centi.contacts.R
import com.centi.contacts.data.Contact
import com.centi.contacts.data.ContactsRepository
import com.centi.contacts.ui.ContactActions
import com.centi.kit.theme.NmColors
import com.centi.kit.widget.CentiWidget
import com.centi.kit.widget.WidgetSize
import com.centi.kit.widget.card
import com.centi.kit.widget.rounded
import com.centi.kit.widget.text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Favourite people on the home screen; a tap calls them. */
class FavouritesWidget : CentiWidget() {
    override suspend fun draw(context: Context, colors: NmColors, size: WidgetSize): RemoteViews {
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val people = if (allowed) withContext(Dispatchers.IO) { ContactsRepository(context).favourites() } else null
        return views(context, colors, size, people) { photo(context, it) }
    }

    companion object {
        private const val PHOTO_PX = 138

        /** [people] is null while the app may not read contacts. */
        fun views(context: Context, colors: NmColors, size: WidgetSize, people: List<Contact>?, photo: (Contact) -> Bitmap?): RemoteViews {
            val columns = ((if (size.width <= 0) 320 else size.width) - 16).div(70).coerceIn(2, 6)
            val rows = ((if (size.height <= 0) 84 else size.height) / 82).coerceIn(1, 3)
            val shown = people.orEmpty().take(columns * rows)
            return RemoteViews(context.packageName, R.layout.widget_favourites).apply {
                card(colors)
                text(
                    R.id.widget_hint,
                    if (people == null) "Open CentiContact to allow contacts" else "Star people in CentiContact to call them from here",
                    colors.textPrimary,
                )
                setViewVisibility(R.id.widget_hint, if (shown.isEmpty()) View.VISIBLE else View.GONE)
                removeAllViews(R.id.widget_rows)
                setOnClickPendingIntent(R.id.widget_root, activity(context, 0, Intent(context, MainActivity::class.java)))
                shown.chunked(columns).forEach { row ->
                    val line = RemoteViews(context.packageName, R.layout.widget_people)
                    row.forEach { line.addView(R.id.widget_people, person(context, colors, it, photo(it))) }
                    // Later rows keep the columns of the first.
                    if (shown.size > columns) repeat(columns - row.size) {
                        line.addView(R.id.widget_people, RemoteViews(context.packageName, R.layout.widget_person).apply { setViewVisibility(R.id.widget_person, View.INVISIBLE) })
                    }
                    addView(R.id.widget_rows, line)
                }
            }
        }

        private fun person(context: Context, colors: NmColors, contact: Contact, photo: Bitmap?): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_person).apply {
                setImageViewBitmap(R.id.widget_photo, photo?.rounded(PHOTO_PX, PHOTO_PX / 2f) ?: initials(contact, colors))
                // Two people can share a first name, but a full name rarely fits.
                text(R.id.widget_name, contact.name.substringBefore(' ').ifEmpty { contact.name }, colors.textPrimary)
                val number = contact.phone
                setContentDescription(R.id.widget_person, if (number != null) "Call ${contact.name}" else "Open ${contact.name}")
                val intent = when {
                    number == null -> Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
                        .setData(ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey))
                    // Without permission to call, the number is put on the keypad instead.
                    ContactActions.canCallDirectly(context) -> Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null))
                    else -> Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
                }
                setOnClickPendingIntent(R.id.widget_person, activity(context, 1, intent))
            }

        // The intents differ in action or address, so they never replace one another.
        private fun activity(context: Context, code: Int, intent: Intent) = PendingIntent.getActivity(
            context, code, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun photo(context: Context, contact: Contact): Bitmap? = contact.photoThumbUri?.let { uri ->
            runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use(BitmapFactory::decodeStream) }.getOrNull()
        }

        private fun initials(contact: Contact, colors: NmColors): Bitmap {
            val out = Bitmap.createBitmap(PHOTO_PX, PHOTO_PX, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val canvas = Canvas(out)
            val middle = PHOTO_PX / 2f
            canvas.drawCircle(middle, middle, middle, paint.apply { color = colors.surfaceHigh.toArgb() })
            paint.apply {
                color = colors.textPrimary.toArgb()
                textSize = PHOTO_PX * 0.36f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            canvas.drawText(contact.initials, middle, (middle - (paint.ascent() + paint.descent()) / 2).roundToInt().toFloat(), paint)
            return out
        }
    }
}
