package sv.edu.edutech.Fragmentos

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import sv.edu.edutech.databinding.FragmentLeccionDetalleBinding
import sv.edu.edutech.models.Leccion
import java.text.SimpleDateFormat
import java.util.*
import java.io.File
import sv.edu.edutech.R
import com.github.barteksc.pdfviewer.scroll.DefaultScrollHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

// Fragmento que muestra el contenido completo de una lección:
// texto, video, imagen de apoyo y archivo PDF. También permite marcarla como completada.
class FragmentLeccionDetalle : Fragment() {

    // ViewBinding para acceder fácilmente a los elementos del layout.
    private var _binding: FragmentLeccionDetalleBinding? = null
    private val binding get() = _binding!!

    // Lección seleccionada que llega desde el fragmento anterior.
    private var leccion: Leccion? = null

    // ID del video de YouTube (extraído del enlace).
    private var videoId: String? = null

    // Referencias a Firebase para guardar progreso y obtener recursos.
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflamos el layout con binding.
        _binding = FragmentLeccionDetalleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Activamos el ciclo de vida del reproductor de YouTube para que se maneje automáticamente.
        lifecycle.addObserver(binding.youtubePlayerView)

        // Obtenemos la lección pasada por argumento.
        leccion = arguments?.getParcelable("leccion")

        if (leccion == null) {
            Toast.makeText(requireContext(), "No se encontró la lección.", Toast.LENGTH_SHORT).show()
            return
        }

        // Mostramos la información general y los recursos de la lección.
        mostrarLeccion(leccion!!)
        inicializarYouTubePlayer(leccion!!.videoUrl)

        // Botón para marcar la lección como completada.
        binding.btnMarcarRealizada.setOnClickListener {
            marcarLeccionRealizada(leccion!!)
        }

        // Botón para abrir el video directamente en la app de YouTube.
        binding.btnAbrirYouTube.setOnClickListener {
            videoId?.let { openInYouTube(it) }
        }
    }

    private fun cargarPdfDesdeUrl(url: String) {
        binding.pdfView.visibility = View.VISIBLE
        binding.btnAbrirPdf.visibility = View.VISIBLE

        val localFile = File(requireContext().cacheDir, "leccion_${System.currentTimeMillis()}.pdf")

        CoroutineScope(Dispatchers.Main).launch {
            try {
                withContext(Dispatchers.IO) {
                    URL(url).openStream().use { input ->
                        localFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                }

                binding.pdfView.fromFile(localFile)
                    .enableSwipe(true)
                    .swipeHorizontal(true)
                    .pageSnap(true)
                    .autoSpacing(true)
                    .pageFling(true)
                    .enableDoubletap(true)
                    .defaultPage(0)
                    .fitEachPage(true)
                    .scrollHandle(DefaultScrollHandle(requireContext()))
                    .spacing(10)
                    .load()

            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Error al cargar PDF: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        binding.btnAbrirPdf.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "No se pudo abrir el PDF", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ==========================================
    // 🔹 Mostrar información general de la lección
    // ==========================================
    private fun mostrarLeccion(leccion: Leccion) {
        binding.tvTituloLeccion.text = leccion.titulo

        // Mostramos la fecha de creación si está disponible.
        val fechaTxt = leccion.fechaCreacion?.let {
            val f = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            "Creado el: ${f.format(Date(it))}"
        } ?: "Creado el: —"
        binding.tvFechaCreacion.text = fechaTxt

        // Mostramos la duración (formato flexible).
        val durTxt = when {
            leccion.duracion.isNotBlank() -> "Duración: ${leccion.duracion}"
            leccion.duracionMinutos > 0 -> "Duración: ${leccion.duracionMinutos} min"
            else -> "Duración: —"
        }
        binding.tvDuracion.text = durTxt

        // Mostramos el texto de introducción y contenido.
        binding.tvIntroduccionLeccion.text = leccion.introduccion.ifBlank { "—" }
        binding.tvContenidoLeccion.text = leccion.contenido.ifBlank { "—" }

        // Si hay imagen, la mostramos; si no, ocultamos el contenedor.
        if (!leccion.imagenUrl.isNullOrBlank()) {
            binding.imgApoyo.visibility = View.VISIBLE
            Glide.with(this).load(leccion.imagenUrl).into(binding.imgApoyo)
        } else {
            binding.imgApoyo.visibility = View.GONE
        }

        // Si hay PDF adjunto, lo mostramos con un visor interno y botón para abrirlo fuera.
        if (!leccion.recursoPdfUrl.isNullOrBlank()) {
            cargarPdfDesdeUrl(leccion.recursoPdfUrl)
        } else {
            binding.pdfView.visibility = View.GONE
            binding.btnAbrirPdf.visibility = View.GONE
        }

        // Guardamos el ID del video (si hay link válido) para el reproductor y el botón de YouTube.
        videoId = extraerVideoId(leccion.videoUrl)
    }

    // ==========================================
    // 🔹 Guardar progreso de la lección (por usuario)
    // ==========================================
    private fun marcarLeccionRealizada(leccion: Leccion) {
        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(requireContext(), "Inicia sesión para marcar la lección.", Toast.LENGTH_SHORT).show()
            return
        }

        val cursoId = leccion.idCurso
        val leccionId = leccion.id

        if (cursoId.isBlank() || leccionId.isBlank()) {
            Toast.makeText(requireContext(), "Datos incompletos de la lección.", Toast.LENGTH_SHORT).show()
            return
        }

        // Guardamos el progreso en la colección del usuario.
        val progresoRef = db.collection("Usuarios")
            .document(user.uid)
            .collection("ProgresoCursos")
            .document(cursoId)
            .collection("Lecciones")
            .document(leccionId)

        val data = mapOf(
            "realizado" to true,
            "fecha" to System.currentTimeMillis()
        )

        progresoRef.set(data)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "✅ Lección marcada como realizada", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "❌ Error al guardar progreso", Toast.LENGTH_SHORT).show()
            }
    }

    // ==========================================
    // 🔹 Configuración del reproductor de YouTube
    // ==========================================
    private fun inicializarYouTubePlayer(url: String?) {
        val id = extraerVideoId(url)
        videoId = id

        if (id == null) {
            binding.youtubePlayerView.visibility = View.GONE
            binding.btnAbrirYouTube.visibility = View.GONE
            return
        }

        binding.youtubePlayerView.visibility = View.VISIBLE
        binding.btnAbrirYouTube.visibility = View.VISIBLE

        binding.youtubePlayerView.addYouTubePlayerListener(object : AbstractYouTubePlayerListener() {
            override fun onReady(youTubePlayer: YouTubePlayer) {
                youTubePlayer.cueVideo(id, 0f)
            }

            override fun onError(
                youTubePlayer: YouTubePlayer,
                error: PlayerConstants.PlayerError
            ) {
                Toast.makeText(
                    requireContext(),
                    "No se pudo reproducir dentro de la app. Ábrelo en YouTube.",
                    Toast.LENGTH_LONG
                ).show()

                binding.btnAbrirYouTube.visibility = View.VISIBLE
            }
        })
    }

    // ==========================================
    // 🔹 Funciones utilitarias (abrir video, extraer ID)
    // ==========================================
    private fun openInYouTube(id: String) {
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$id"))
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id"))
        try {
            startActivity(appIntent)
        } catch (_: ActivityNotFoundException) {
            startActivity(webIntent)
        }
    }

    // Extrae el ID de un video de YouTube sin importar el formato del enlace.
    private fun extraerVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null

        return when {
            url.contains("watch?v=") ->
                url.substringAfter("watch?v=").substringBefore("&")

            url.contains("youtu.be/") ->
                url.substringAfter("youtu.be/").substringBefore("?")

            url.contains("/embed/") ->
                url.substringAfter("/embed/").substringBefore("?")

            url.contains("/shorts/") ->
                url.substringAfter("/shorts/").substringBefore("?")

            url.length == 11 && !url.contains("/") ->
                url

            else -> null
        }
    }

    // Limpiamos el binding al destruir la vista.
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
