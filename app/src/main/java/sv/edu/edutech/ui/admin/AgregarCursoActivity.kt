package sv.edu.edutech.ui.admin

import android.app.Activity
import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.databinding.ActivityAgregarCursoBinding

class AgregarCursoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAgregarCursoBinding
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var imagenUri: Uri? = null
    private lateinit var progress: ProgressDialog

    private var cursoId: String? = null
    private var modoEdicion = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAgregarCursoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        progress = ProgressDialog(this).apply {
            setTitle("Guardando curso...")
            setCanceledOnTouchOutside(false)
        }

        // Recibir si viene de edición
        cursoId = intent.getStringExtra("cursoId")
        modoEdicion = cursoId != null

        // Si estamos en modo edición, ocultar ID y preparar vista
        if (modoEdicion) {
            title = "Editar curso"
            binding.btnGuardarCurso.text = "Actualizar curso"
            binding.etIdCurso.visibility = View.GONE
            binding.etIdCurso.isEnabled = false
            cargarDatosCurso(cursoId!!)
        }

        // Botón seleccionar imagen
        binding.btnSeleccionarPortada.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            startActivityForResult(intent, 1001)
        }

        // Botón guardar o actualizar
        binding.btnGuardarCurso.setOnClickListener {
            if (modoEdicion && cursoId != null) {
                actualizarCurso(cursoId!!)
            } else {
                guardarCurso()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK && requestCode == 1001) {
            imagenUri = data?.data
            Glide.with(this).load(imagenUri).into(binding.imgPreviewPortada)
        }
    }

    private fun cargarDatosCurso(id: String) {
        db.collection("cursos").document(id)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.etTituloCurso.setText(doc.getString("titulo") ?: "")
                    binding.etDescripcionCurso.setText(doc.getString("descripcion") ?: "")
                    binding.etCategoria.setText(doc.getString("categoria") ?: "")
                    binding.etDocente.setText(doc.getString("docenteId") ?: "")
                    binding.etRating.setText((doc.getDouble("rating") ?: 0.0).toString())
                    binding.switchPublicado.isChecked = doc.getBoolean("publicado") ?: false

                    val portada = doc.getString("portadaUrl")
                    if (!portada.isNullOrEmpty()) {
                        Glide.with(this).load(portada).into(binding.imgPreviewPortada)
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar datos: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun guardarCurso() {
        val idManual = binding.etIdCurso.text.toString().trim()
        val titulo = binding.etTituloCurso.text.toString().trim()
        val descripcion = binding.etDescripcionCurso.text.toString().trim()
        val categoria = binding.etCategoria.text.toString().trim()
        val docente = binding.etDocente.text.toString().trim()
        val publicado = binding.switchPublicado.isChecked
        val rating = binding.etRating.text.toString().toDoubleOrNull() ?: 0.0

        if (titulo.isEmpty() || descripcion.isEmpty() || categoria.isEmpty() || docente.isEmpty()) {
            Toast.makeText(this, "Complete todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        progress.show()

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val cursoRef = if (idManual.isNotEmpty()) {
                    db.collection("cursos").document(idManual)
                } else {
                    db.collection("cursos").document()
                }

                var portadaUrl: String? = null

                if (imagenUri != null) {
                    val ref = storage.reference.child("cursos/${cursoRef.id}/portada.jpg")
                    ref.putFile(imagenUri!!).await()
                    portadaUrl = ref.downloadUrl.await().toString()
                }

                val curso = mapOf(
                    "id" to cursoRef.id,
                    "titulo" to titulo,
                    "descripcion" to descripcion,
                    "docenteId" to docente,
                    "categoria" to categoria,
                    "portadaUrl" to (portadaUrl ?: ""),
                    "rating" to rating,
                    "publicado" to publicado,
                    "creadoEn" to System.currentTimeMillis()
                )

                cursoRef.set(curso).await()
                progress.dismiss()
                Toast.makeText(this@AgregarCursoActivity, "✅ Curso guardado correctamente", Toast.LENGTH_LONG).show()
                finish()

            } catch (e: Exception) {
                progress.dismiss()
                Toast.makeText(this@AgregarCursoActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun actualizarCurso(id: String) {
        val titulo = binding.etTituloCurso.text.toString().trim()
        val descripcion = binding.etDescripcionCurso.text.toString().trim()
        val categoria = binding.etCategoria.text.toString().trim()
        val docente = binding.etDocente.text.toString().trim()
        val publicado = binding.switchPublicado.isChecked
        val rating = binding.etRating.text.toString().toDoubleOrNull() ?: 0.0

        if (titulo.isEmpty() || descripcion.isEmpty() || categoria.isEmpty() || docente.isEmpty()) {
            Toast.makeText(this, "Complete todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        progress.show()

        CoroutineScope(Dispatchers.Main).launch {
            try {
                var portadaUrl: String? = null
                if (imagenUri != null) {
                    val ref = storage.reference.child("cursos/$id/portada.jpg")
                    ref.putFile(imagenUri!!).await()
                    portadaUrl = ref.downloadUrl.await().toString()
                }

                val data = mutableMapOf<String, Any>(
                    "titulo" to titulo,
                    "descripcion" to descripcion,
                    "categoria" to categoria,
                    "docenteId" to docente,
                    "rating" to rating,
                    "publicado" to publicado,
                    "fechaActualizacion" to System.currentTimeMillis()
                )

                portadaUrl?.let { data["portadaUrl"] = it }

                db.collection("cursos").document(id)
                    .update(data)
                    .addOnSuccessListener {
                        progress.dismiss()
                        Toast.makeText(this@AgregarCursoActivity, "✅ Curso actualizado correctamente", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener {
                        progress.dismiss()
                        Toast.makeText(this@AgregarCursoActivity, "❌ Error al actualizar: ${it.message}", Toast.LENGTH_SHORT).show()
                    }

            } catch (e: Exception) {
                progress.dismiss()
                Toast.makeText(this@AgregarCursoActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
