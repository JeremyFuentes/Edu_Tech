package sv.edu.edutech.ui.cursos

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import sv.edu.edutech.R
import sv.edu.edutech.models.Curso

// Adaptador del listado de cursos: pinta cada tarjeta y responde a los clics.
class CursoAdapter(
    private val lista: List<Curso>,           // Fuente de datos que se muestra
    private val onClick: (Curso) -> Unit      // Acción al tocar "Ver curso"
) : RecyclerView.Adapter<CursoAdapter.CursoViewHolder>() {

    // ViewHolder: referencia rápida a las vistas del ítem para reuso eficiente.
    inner class CursoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val img: ImageView = itemView.findViewById(R.id.imgCurso)
        val titulo: TextView = itemView.findViewById(R.id.tvTituloCurso)
        val instructor: TextView = itemView.findViewById(R.id.tvInstructor)
        val rating: RatingBar = itemView.findViewById(R.id.ratingCurso)
        val tvRating: TextView = itemView.findViewById(R.id.tvRating)
        val btnVer: Button = itemView.findViewById(R.id.btnVerCurso)
    }

    // Crea la vista del ítem desde el layout y arma el ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CursoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_curso, parent, false)
        return CursoViewHolder(view)
    }

    // Vincula los datos del curso con las vistas del ítem.
    override fun onBindViewHolder(holder: CursoViewHolder, position: Int) {
        val curso = lista[position]

        // Texto principal de la tarjeta.
        holder.titulo.text = curso.titulo
        holder.instructor.text = curso.docenteId

        // Valor y numerito del rating.
        holder.rating.rating = curso.rating
        holder.tvRating.text = "%.1f".format(curso.rating)

        // Carga de imagen con Glide; si no hay portada, usa un ícono por defecto.
        Glide.with(holder.img.context)
            .load(curso.portadaUrl.ifEmpty { R.drawable.ic_launcher_foreground })
            .placeholder(R.drawable.bg_card_blanca) // suaviza el loading
            .into(holder.img)

        // Acción del botón: delega el evento al callback que recibe el adaptador.
        holder.btnVer.setOnClickListener { onClick(curso) }
    }

    // Tamaño de la lista a renderizar.
    override fun getItemCount() = lista.size
}
