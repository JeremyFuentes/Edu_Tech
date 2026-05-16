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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import sv.edu.edutech.databinding.ActivityAgregarLeccionBinding

class AgregarLeccionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAgregarLeccionBinding
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val scope = CoroutineScope(Dispatchers.Main)

    private var imagenUri: Uri? = null
    private var pdfUri: Uri? = null
    private lateinit var progress: ProgressDialog

    private var selectedCursoId: String? = null
    private val cursosMap = mutableMapOf<String, String>()

    private var leccionId: String? = null
    private var cursoId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAgregarLeccionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        progress = ProgressDialog(this).apply {
            setTitle("Guardando lección...")
            setCanceledOnTouchOutside(false)
        }

        leccionId = intent.getStringExtra("leccionId")
        cursoId = intent.getStringExtra("cursoId")

        if (leccionId != null) {
            binding.btnEliminarLeccion.visibility = View.VISIBLE
        } else {
            binding.btnEliminarLeccion.visibility = View.GONE
        }

        binding.btnEliminarLeccion.setOnClickListener {
            mostrarDialogoEliminarLeccion()
        }

        if (!leccionId.isNullOrEmpty() && !cursoId.isNullOrEmpty()) {
            // 🔹 Modo edición
            title = "Editar lección"
            binding.btnGuardarLeccion.text = "Actualizar lección"
            binding.autoCurso.visibility = View.GONE
            selectedCursoId = cursoId
            cargarDatosLeccion(cursoId!!, leccionId!!)
        } else {
            // 🔹 Modo agregar
            title = "Agregar lección"
            binding.autoCurso.visibility = View.VISIBLE
            cargarCursosEnSelector()
        }

        // 📷 Imagen
        binding.btnSeleccionarImagen.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "image/*"
            startActivityForResult(intent, 1001)
        }

        // 📄 PDF
        binding.btnSeleccionarPdf.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "application/pdf"
            startActivityForResult(intent, 1002)
        }

        // 💾 Guardar
        binding.btnGuardarLeccion.setOnClickListener {
            if (!leccionId.isNullOrEmpty() && !cursoId.isNullOrEmpty()) {
                actualizarLeccion(cursoId!!, leccionId!!)
            } else {
                guardarLeccion()
            }
        }
    }

    private fun mostrarDialogoEliminarLeccion() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Eliminar lección")
            .setMessage(
                "Se eliminará esta lección y todos los documentos relacionados con ella en la base de datos. " +
                        "Esta acción no se puede deshacer.\n\n¿Estás seguro de que quieres eliminarla?"
            )
            .setPositiveButton("Sí, eliminar") { _, _ ->
                eliminarLeccion()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarLeccion() {
        val idCurso = cursoId
        val idLeccion = leccionId

        if (idCurso.isNullOrBlank() || idLeccion.isNullOrBlank()) {
            Toast.makeText(this, "No se pudo identificar la lección", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogo = android.app.ProgressDialog(this).apply {
            setTitle("Eliminando lección")
            setMessage("Por favor espera...")
            setCanceledOnTouchOutside(false)
            show()
        }

        val leccionRef = db.collection("cursos")
            .document(idCurso)
            .collection("Lecciones")
            .document(idLeccion)

        // 1. Eliminar archivos de Storage
        eliminarCarpetaStorage("cursos/$idCurso/lecciones/$idLeccion") {

            // 2. Eliminar progreso de esa lección en todos los usuarios
            eliminarProgresoLeccionEnUsuarios(idCurso, idLeccion) {

                // 3. Eliminar documento principal de la lección
                leccionRef.delete()
                    .addOnSuccessListener {
                        dialogo.dismiss()
                        Toast.makeText(this, "Lección eliminada correctamente", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener { e ->
                        dialogo.dismiss()
                        Toast.makeText(
                            this,
                            "Error al eliminar lección: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }
    }

    private fun eliminarProgresoLeccionEnUsuarios(
        cursoId: String,
        leccionId: String,
        onComplete: () -> Unit
    ) {
        db.collection("Usuarios")
            .get()
            .addOnSuccessListener { usuariosSnapshot ->

                val usuarios = usuariosSnapshot.documents

                if (usuarios.isEmpty()) {
                    onComplete()
                    return@addOnSuccessListener
                }

                var pendientes = usuarios.size

                usuarios.forEach { usuarioDoc ->
                    db.collection("Usuarios")
                        .document(usuarioDoc.id)
                        .collection("ProgresoCursos")
                        .document(cursoId)
                        .collection("Lecciones")
                        .document(leccionId)
                        .delete()
                        .addOnSuccessListener {
                            pendientes--
                            if (pendientes <= 0) onComplete()
                        }
                        .addOnFailureListener {
                            pendientes--
                            if (pendientes <= 0) onComplete()
                        }
                }
            }
            .addOnFailureListener {
                onComplete()
            }
    }

    private fun eliminarCarpetaStorage(ruta: String, onComplete: () -> Unit) {
        val ref = storage.reference.child(ruta)

        ref.listAll()
            .addOnSuccessListener { listResult ->

                val archivos = listResult.items
                val carpetas = listResult.prefixes

                if (archivos.isEmpty() && carpetas.isEmpty()) {
                    onComplete()
                    return@addOnSuccessListener
                }

                var pendientes = archivos.size + carpetas.size

                fun finalizarUno() {
                    pendientes--
                    if (pendientes <= 0) {
                        onComplete()
                    }
                }

                archivos.forEach { archivo ->
                    archivo.delete()
                        .addOnSuccessListener { finalizarUno() }
                        .addOnFailureListener { finalizarUno() }
                }

                carpetas.forEach { carpeta ->
                    eliminarCarpetaStorage(carpeta.path) {
                        finalizarUno()
                    }
                }
            }
            .addOnFailureListener {
                // Si no encuentra carpeta o falla Storage, seguimos para no bloquear el borrado en Firestore
                onComplete()
            }
    }

    private fun cargarCursosEnSelector() {
        db.collection("cursos")
            .get()
            .addOnSuccessListener { result ->
                val nombres = mutableListOf<String>()
                cursosMap.clear()
                for (doc in result) {
                    val nombre = doc.getString("titulo") ?: "Sin título"
                    nombres.add(nombre)
                    cursosMap[nombre] = doc.id
                }

                val adapter = android.widget.ArrayAdapter(
                    this,
                    android.R.layout.simple_dropdown_item_1line,
                    nombres
                )
                binding.autoCurso.setAdapter(adapter)

                binding.autoCurso.setOnItemClickListener { _, _, position, _ ->
                    val nombreCurso = nombres[position]
                    selectedCursoId = cursosMap[nombreCurso]
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar cursos: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun cargarDatosLeccion(cursoId: String, leccionId: String) {
        db.collection("cursos").document(cursoId)
            .collection("Lecciones").document(leccionId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.etTitulo.setText(doc.getString("titulo") ?: "")
                    binding.etIntroduccion.setText(doc.getString("introduccion") ?: "")
                    binding.etContenido.setText(doc.getString("contenido") ?: "")
                    binding.etDuracion.setText((doc.getLong("duracionMinutos") ?: 0).toString())
                    binding.etVideoUrl.setText(doc.getString("videoUrl") ?: "")

                    binding.switchPublicado.isChecked = doc.getBoolean("publicado") ?: true

                    val img = doc.getString("imagenUrl")
                    if (!img.isNullOrEmpty()) {
                        Glide.with(this).load(img).into(binding.imgPreview)
                    }

                    val pdf = doc.getString("recursoPdfUrl")
                    if (!pdf.isNullOrEmpty()) {
                        binding.tvPdfSeleccionado.text = "PDF cargado actualmente"
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar lección: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK && data?.data != null) {
            when (requestCode) {
                1001 -> {
                    imagenUri = data.data
                    Glide.with(this).load(imagenUri).into(binding.imgPreview)
                }
                1002 -> {
                    pdfUri = data.data
                    binding.tvPdfSeleccionado.text = pdfUri?.lastPathSegment ?: "Archivo seleccionado"
                }
            }
        }
    }

    private fun guardarLeccion() {
        val cursoFinal = (selectedCursoId ?: cursoId).orEmpty()
        val titulo = binding.etTitulo.text.toString().trim()
        val introduccion = binding.etIntroduccion.text.toString().trim()
        val contenido = binding.etContenido.text.toString().trim()
        val duracion = binding.etDuracion.text.toString().trim().toIntOrNull() ?: 0
        val videoUrl = binding.etVideoUrl.text.toString().trim()

        if (cursoFinal.isEmpty() || titulo.isEmpty()) {
            Toast.makeText(this, "Seleccione un curso y complete los campos requeridos", Toast.LENGTH_SHORT).show()
            return
        }

        progress.show()

        scope.launch {
            try {
                val cursoRef = db.collection("cursos").document(cursoFinal)
                val leccionesRef = cursoRef.collection("Lecciones")
                val numero = leccionesRef.get().await().size() + 1
                val leccionId = "Leccion_$numero"

                val imagenUrl = uploadFile("cursos/$cursoFinal/lecciones/$leccionId/imagen.jpg", imagenUri)
                val pdfUrl = uploadFile("cursos/$cursoFinal/lecciones/$leccionId/material.pdf", pdfUri)

                val leccion = mapOf(
                    "id" to leccionId,
                    "titulo" to titulo,
                    "introduccion" to introduccion,
                    "contenido" to contenido,
                    "duracionMinutos" to duracion,
                    "videoUrl" to videoUrl,
                    "imagenUrl" to imagenUrl,
                    "recursoPdfUrl" to pdfUrl,
                    "realizado" to false,
                    "publicado" to binding.switchPublicado.isChecked,
                    "fechaCreacion" to System.currentTimeMillis(),
                    "autor" to "Administrador",
                    "idCurso" to cursoFinal
                )

                leccionesRef.document(leccionId).set(leccion).await()

                progress.dismiss()
                Toast.makeText(this@AgregarLeccionActivity, "✅ Lección agregada correctamente", Toast.LENGTH_LONG).show()
                finish()
            } catch (e: Exception) {
                progress.dismiss()
                Toast.makeText(this@AgregarLeccionActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun actualizarLeccion(cursoId: String, leccionId: String) {
        val data = hashMapOf<String, Any>(
            "titulo" to binding.etTitulo.text.toString().trim(),
            "introduccion" to binding.etIntroduccion.text.toString().trim(),
            "contenido" to binding.etContenido.text.toString().trim(),
            "duracionMinutos" to (binding.etDuracion.text.toString().toIntOrNull() ?: 0),
            "videoUrl" to binding.etVideoUrl.text.toString().trim(),
            "publicado" to binding.switchPublicado.isChecked,
            "fechaActualizacion" to System.currentTimeMillis()
        )

        db.collection("cursos").document(cursoId)
            .collection("Lecciones").document(leccionId)
            .update(data)
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Lección actualizada correctamente", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "❌ Error al actualizar: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private suspend fun uploadFile(path: String, uri: Uri?): String? {
        if (uri == null) return null
        val ref = storage.reference.child(path)
        ref.putFile(uri).await()
        return ref.downloadUrl.await().toString()
    }
}
