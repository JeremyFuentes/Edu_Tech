package sv.edu.edutech.ui.cursos

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import sv.edu.edutech.databinding.ItemDiplomaBinding
import sv.edu.edutech.models.Diploma
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiplomaAdapter(
    private val diplomas: MutableList<Diploma>,
    private val onAbrirClick: (Diploma) -> Unit
) : RecyclerView.Adapter<DiplomaAdapter.DiplomaViewHolder>() {

    inner class DiplomaViewHolder(
        private val binding: ItemDiplomaBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(diploma: Diploma) {
            binding.tvNombreCursoDiploma.text = diploma.nombreCurso

            val fecha = if (diploma.fechaEmision > 0) {
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    .format(Date(diploma.fechaEmision))
            } else {
                "Fecha no disponible"
            }

            binding.tvFechaDiploma.text = "Fecha de emisión: $fecha"
            binding.tvEstadoDiploma.text = "Estado: ${diploma.estado}"

            binding.btnAbrirDiploma.setOnClickListener {
                onAbrirClick(diploma)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiplomaViewHolder {
        val binding = ItemDiplomaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DiplomaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiplomaViewHolder, position: Int) {
        holder.bind(diplomas[position])
    }

    override fun getItemCount(): Int = diplomas.size

    fun submitList(nuevaLista: List<Diploma>) {
        diplomas.clear()
        diplomas.addAll(nuevaLista)
        notifyDataSetChanged()
    }
}