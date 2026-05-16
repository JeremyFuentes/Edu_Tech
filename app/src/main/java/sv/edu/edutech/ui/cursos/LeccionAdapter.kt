package sv.edu.edutech.ui.cursos

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import sv.edu.edutech.R
import sv.edu.edutech.models.Leccion

// Adaptador que muestra las lecciones dentro de un curso.
// Cada ítem se puede expandir para ver más información y abrir su detalle.
class LeccionAdapter(
    private val items: MutableList<Leccion>,           // Lista de lecciones que se muestran
    private val onOpen: (Leccion) -> Unit              // Acción al presionar "Abrir"
) : RecyclerView.Adapter<LeccionAdapter.VH>() {

    // ViewHolder: guarda referencias a las vistas del ítem para no buscarlas cada vez.
    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val header: View = view.findViewById(R.id.header)          // Cabecera clickeable
        val tvTitulo: TextView = view.findViewById(R.id.tvTitulo)  // Título de la lección
        val tvDuracion: TextView = view.findViewById(R.id.tvDuracion)
        val ivExpand: ImageView = view.findViewById(R.id.ivExpand) // Flechita de expandir/colapsar
        val ivEstado: ImageView = view.findViewById(R.id.ivEstado) // Ícono de completado o pendiente

        // Parte expandible (se muestra/oculta al tocar la cabecera)
        val expandable: View = view.findViewById(R.id.expandable)
        val tvDescripcion: TextView = view.findViewById(R.id.tvDescripcion)
        val btnAbrir: MaterialButton = view.findViewById(R.id.btnAbrir)
    }

    // Crea el ViewHolder inflando el layout del ítem (item_leccion.xml)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_leccion, parent, false)
        return VH(v)
    }

    // Vincula los datos de una lección con las vistas del ViewHolder
    override fun onBindViewHolder(h: VH, position: Int) {
        val item = items[position]
        h.tvTitulo.text = item.titulo

        // 🔹 Muestra la duración o un guion si no hay dato.
        val dur = item.duracion.ifBlank {
            if (item.duracionMinutos > 0) "${item.duracionMinutos} min" else "—"
        }
        h.tvDuracion.text = dur

        // 🔹 Cambia el icono según si la lección está realizada o pendiente.
        if (item.realizado) {
            h.ivEstado.setImageResource(R.drawable.ic_check_circl)
            h.ivEstado.setColorFilter(h.itemView.context.getColor(R.color.estado_ok))
        } else {
            h.ivEstado.setImageResource(R.drawable.ic_uncheck_circle)
            h.ivEstado.setColorFilter(h.itemView.context.getColor(R.color.estado_pendiente))
        }

        // 🔹 Muestra una pequeña descripción o introducción de la lección.
        h.tvDescripcion.text = item.descripcion.ifBlank { item.introduccion }

        // 🔹 Permite expandir o colapsar la sección para ver más detalles.
        h.header.setOnClickListener {
            val show = h.expandable.visibility != View.VISIBLE
            h.expandable.visibility = if (show) View.VISIBLE else View.GONE
            h.ivExpand.setImageResource(
                if (show) R.drawable.ic_arrow_expand_less else R.drawable.ic_arrow_expand_more
            )
        }

        // 🔹 Botón que abre el detalle completo de la lección.
        h.btnAbrir.setOnClickListener { onOpen(item) }
    }

    // Cantidad total de elementos en la lista
    override fun getItemCount() = items.size

    // Método auxiliar para actualizar toda la lista cuando cambien los datos.
    fun submit(newItems: List<Leccion>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
