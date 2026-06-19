package com.jeevan.aibookstore

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PdfAdapter(
    private val pdfList: MutableList<PdfModel>,
    private val onItemClick: (PdfModel) -> Unit,
    private val onDeleteClick: (PdfModel) -> Unit
) : RecyclerView.Adapter<PdfAdapter.PdfViewHolder>() {

    class PdfViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTxt: TextView = view.findViewById(R.id.pdfNameTxt)
        val infoTxt: TextView = view.findViewById(R.id.pdfInfoTxt)
        val deleteBtn: View = view.findViewById(R.id.deletePdfBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PdfViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_pdf, parent, false)
        return PdfViewHolder(view)
    }

    override fun onBindViewHolder(holder: PdfViewHolder, position: Int) {
        val pdf = pdfList[position]
        holder.nameTxt.text = pdf.name
        holder.infoTxt.text = "${pdf.size} • ${pdf.date}"
        
        holder.itemView.setOnClickListener { onItemClick(pdf) }
        
        holder.deleteBtn.setOnClickListener {
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100).withEndAction {
                it.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                it.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                onDeleteClick(pdf)
            }.start()
        }
    }

    override fun getItemCount(): Int = pdfList.size
}