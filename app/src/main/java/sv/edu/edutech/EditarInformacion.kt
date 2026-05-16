package sv.edu.edutech

import android.app.ProgressDialog
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import sv.edu.edutech.databinding.ActivityEditarInformacionBinding

class EditarInformacion : AppCompatActivity() {

    private lateinit var binding: ActivityEditarInformacionBinding

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private var nuevaImagenUri: Uri? = null
    private lateinit var progress: ProgressDialog

    private val selectorImagen = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            nuevaImagenUri = uri
            Glide.with(this)
                .load(uri)
                .placeholder(R.drawable.ic_perfil)
                .into(binding.imgFotoPerfil)
        } else {
            Toast.makeText(this, "No se seleccionó ninguna imagen", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditarInformacionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        progress = ProgressDialog(this).apply {
            setTitle("Actualizando perfil...")
            setMessage("Por favor espera")
            setCanceledOnTouchOutside(false)
        }

        val user = auth.currentUser
        if (user == null) {
            Toast.makeText(this, "No se ha iniciado sesión", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        cargarDatosActuales(user.uid)

        binding.btnCambiarFoto.setOnClickListener {
            selectorImagen.launch("image/*")
        }

        binding.btnGuardar.setOnClickListener {
            val nuevoNombre = binding.etNombre.text.toString().trim()

            if (nuevoNombre.isEmpty()) {
                Toast.makeText(this, "El nombre no puede estar vacío", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            progress.show()

            if (nuevaImagenUri != null) {
                subirImagenYGuardar(user.uid, nuevoNombre, nuevaImagenUri!!)
            } else {
                guardarDatosFirestore(user.uid, nuevoNombre, null)
            }
        }

        binding.Ibregresar.setOnClickListener {
            finish()
        }
    }

    private fun cargarDatosActuales(uid: String) {
        db.collection("Usuarios").document(uid).get()
            .addOnSuccessListener { doc ->
                val nombre = doc.getString("nombres") ?: ""
                val fotoUrl = doc.getString("fotoPerfil") ?: ""

                binding.etNombre.setText(nombre)

                if (fotoUrl.isNotEmpty()) {
                    Glide.with(this)
                        .load(fotoUrl)
                        .placeholder(R.drawable.ic_perfil)
                        .error(R.drawable.ic_perfil)
                        .into(binding.imgFotoPerfil)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar datos del perfil", Toast.LENGTH_SHORT).show()
            }
    }

    private fun subirImagenYGuardar(uid: String, nombre: String, imagenUri: Uri) {
        val nombreArchivo = "fotoPerfil_${System.currentTimeMillis()}.jpg"
        val ref = storage.reference.child("usuarios/$uid/$nombreArchivo")

        ref.putFile(imagenUri)
            .addOnSuccessListener {
                ref.downloadUrl
                    .addOnSuccessListener { downloadUri ->
                        guardarDatosFirestore(uid, nombre, downloadUri.toString())
                    }
                    .addOnFailureListener { e ->
                        progress.dismiss()
                        Toast.makeText(
                            this,
                            "Error al obtener URL: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
            .addOnFailureListener { e ->
                progress.dismiss()
                Toast.makeText(
                    this,
                    "Error al subir imagen: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun guardarDatosFirestore(uid: String, nombre: String, fotoUrl: String?) {
        val data = mutableMapOf<String, Any>(
            "nombres" to nombre
        )

        if (!fotoUrl.isNullOrBlank()) {
            data["fotoPerfil"] = fotoUrl
        }

        db.collection("Usuarios").document(uid)
            .update(data)
            .addOnSuccessListener {
                progress.dismiss()
                Toast.makeText(this, "Perfil actualizado", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener { e ->
                progress.dismiss()
                Toast.makeText(
                    this,
                    "Error al guardar datos: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}