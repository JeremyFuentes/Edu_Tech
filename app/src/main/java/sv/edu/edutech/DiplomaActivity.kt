package sv.edu.edutech

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.github.barteksc.pdfviewer.scroll.DefaultScrollHandle
import sv.edu.edutech.databinding.ActivityDiplomaBinding
import sv.edu.edutech.utils.DiplomaGenerator
import java.io.File

class DiplomaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDiplomaBinding
    private var archivoDiploma: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiplomaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val nombreUsuario = intent.getStringExtra("nombreUsuario") ?: "Estudiante"
        val nombreCurso = intent.getStringExtra("nombreCurso") ?: "Curso completado"

        archivoDiploma = DiplomaGenerator.generarDiploma(
            context = this,
            nombreUsuario = nombreUsuario,
            nombreCurso = nombreCurso
        )

        mostrarDiploma()

        binding.btnDescargarDiploma.setOnClickListener {
            compartirDiploma()
        }

        binding.btnRegresar.setOnClickListener {
            finish()
        }
    }

    private fun mostrarDiploma() {
        val archivo = archivoDiploma ?: return

        binding.pdfDiploma.fromFile(archivo)
            .enableSwipe(true)
            .swipeHorizontal(false)
            .enableDoubletap(true)
            .defaultPage(0)
            .scrollHandle(DefaultScrollHandle(this))
            .spacing(10)
            .load()
    }

    private fun compartirDiploma() {
        val archivo = archivoDiploma ?: return

        val uri: Uri = FileProvider.getUriForFile(
            this,
            "${packageName}.provider",
            archivo
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(intent, "Guardar o compartir diploma"))
    }
}