package hu.unicon.szakdoga.util

import android.app.Activity
import android.app.AlertDialog
import android.view.View
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import hu.unicon.szakdoga.R
import hu.unicon.szakdoga.api.UserSession
import hu.unicon.szakdoga.model.CreateTicketRequest
import hu.unicon.szakdoga.model.Ticket
import hu.unicon.szakdoga.model.TicketCategory
import hu.unicon.szakdoga.repository.RepositoryProvider

/**
 * Közös dialógus-segédosztály új hibajegy vagy hiányjelzés beküldéséhez
 * (hívható a fő hibajegylistából, a cérnakártyákról és a PDF-megjelenítőből is).
 */
object TicketDialogHelper {

    data class PreFillOptions(
        val defaultCategory: TicketCategory = TicketCategory.MATERIAL_SHORTAGE,
        val prefilledTitle: String? = null,
        val relatedItemRef: String? = null,
    )

    fun showReportDialog(
        activity: Activity,
        options: PreFillOptions = PreFillOptions(),
        onTicketCreated: ((Ticket) -> Unit)? = null,
    ) {
        if (!UserSession.canReportTickets(activity)) {
            Toast.makeText(activity, "Nincs jogosultság hibajegy beküldéséhez", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = activity.layoutInflater.inflate(R.layout.dialog_create_ticket, null)
        val tvRelated = dialogView.findViewById<TextView>(R.id.tvRelatedItemBadge)
        val rgCategory = dialogView.findViewById<RadioGroup>(R.id.rgTicketCategory)
        val etTitle = dialogView.findViewById<TextInputEditText>(R.id.etTicketTitle)
        val etDescription = dialogView.findViewById<TextInputEditText>(R.id.etTicketDescription)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelTicket)
        val btnSubmit = dialogView.findViewById<MaterialButton>(R.id.btnSubmitTicket)

        if (!options.relatedItemRef.isNullOrBlank()) {
            tvRelated.text = options.relatedItemRef
            tvRelated.visibility = View.VISIBLE
        } else {
            tvRelated.visibility = View.GONE
        }

        val initialRadioId = when (options.defaultCategory) {
            TicketCategory.MATERIAL_SHORTAGE -> R.id.rbCatShortage
            TicketCategory.MACHINE_FAULT -> R.id.rbCatMachine
            TicketCategory.DOC_ISSUE -> R.id.rbCatDoc
            TicketCategory.OTHER -> R.id.rbCatOther
        }
        rgCategory.check(initialRadioId)

        if (!options.prefilledTitle.isNullOrBlank()) {
            etTitle.setText(options.prefilledTitle)
            etTitle.setSelection(options.prefilledTitle.length)
            etDescription.requestFocus()
        }

        val dialog = AlertDialog.Builder(activity)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSubmit.setOnClickListener {
            val title = etTitle.text?.toString()?.trim().orEmpty()
            val description = etDescription.text?.toString()?.trim().orEmpty()

            if (title.isEmpty()) {
                etTitle.error = "Add meg a bejelentés rövid megnevezését"
                return@setOnClickListener
            }
            if (description.isEmpty()) {
                etDescription.error = "Írd le röviden a hibát vagy hiányt"
                return@setOnClickListener
            }

            val selectedCategory = when (rgCategory.checkedRadioButtonId) {
                R.id.rbCatMachine -> TicketCategory.MACHINE_FAULT.name
                R.id.rbCatDoc -> TicketCategory.DOC_ISSUE.name
                R.id.rbCatOther -> TicketCategory.OTHER.name
                else -> TicketCategory.MATERIAL_SHORTAGE.name
            }

            val reporter = UserSession.getUser(activity)?.name ?: "Dolgozó"
            val request = CreateTicketRequest(
                title = title,
                description = description,
                category = selectedCategory,
                reporterName = reporter,
                relatedItemRef = options.relatedItemRef,
            )

            btnSubmit.isEnabled = false
            RepositoryProvider.getRepository(activity).createTicket(request) { result ->
                btnSubmit.isEnabled = true
                result.onSuccess { created ->
                    Toast.makeText(activity, "Bejelentés rögzítve (#${created.id})", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                    onTicketCreated?.invoke(created)
                }.onFailure {
                    Toast.makeText(activity, "Nem sikerült rögzíteni a bejelentést", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.show()
        dialog.watchUserInteraction()
    }
}
