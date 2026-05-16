package sv.edu.edutech.utils

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiplomaGenerator {

    fun generarDiploma(
        context: Context,
        nombreUsuario: String,
        nombreCurso: String
    ): File {
        val pdfDocument = PdfDocument()

        val pageWidth = 1120
        val pageHeight = 790

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Fondo
        canvas.drawColor(Color.WHITE)

        // Borde exterior
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 12f
        paint.color = Color.rgb(33, 150, 243)
        canvas.drawRect(40f, 40f, pageWidth - 40f, pageHeight - 40f, paint)

        // Borde interior
        paint.strokeWidth = 4f
        paint.color = Color.rgb(120, 120, 120)
        canvas.drawRect(70f, 70f, pageWidth - 70f, pageHeight - 70f, paint)

        // Título app
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.rgb(33, 150, 243)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 46f
        canvas.drawText("EduTech", pageWidth / 2f, 150f, paint)

        // Título diploma
        paint.color = Color.BLACK
        paint.textSize = 54f
        canvas.drawText("Diploma de Finalización", pageWidth / 2f, 240f, paint)

        // Texto introductorio
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 26f
        paint.color = Color.DKGRAY
        canvas.drawText("Se otorga el presente diploma a:", pageWidth / 2f, 310f, paint)

        // Nombre usuario
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 44f
        paint.color = Color.BLACK
        canvas.drawText(nombreUsuario, pageWidth / 2f, 380f, paint)

        // Texto curso
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 26f
        paint.color = Color.DKGRAY
        canvas.drawText("por haber completado satisfactoriamente el curso:", pageWidth / 2f, 440f, paint)

        // Nombre curso
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 36f
        paint.color = Color.rgb(33, 150, 243)
        canvas.drawText(nombreCurso, pageWidth / 2f, 500f, paint)

        // Fecha
        val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 24f
        paint.color = Color.DKGRAY
        canvas.drawText("Fecha de emisión: $fecha", pageWidth / 2f, 580f, paint)

        // Línea firma
        paint.color = Color.BLACK
        paint.strokeWidth = 2f
        canvas.drawLine(420f, 670f, 700f, 670f, paint)

        paint.style = Paint.Style.FILL
        paint.textSize = 22f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Dirección Académica EduTech", pageWidth / 2f, 705f, paint)

        pdfDocument.finishPage(page)

        val carpeta = File(context.getExternalFilesDir(null), "diplomas")
        if (!carpeta.exists()) {
            carpeta.mkdirs()
        }

        val nombreSeguroCurso = nombreCurso
            .replace(" ", "_")
            .replace("/", "_")
            .replace("\\", "_")
            .replace(":", "_")
            .replace("*", "_")
            .replace("?", "_")
            .replace("\"", "_")
            .replace("<", "_")
            .replace(">", "_")
            .replace("|", "_")

        val nombreArchivo = "Diploma_$nombreSeguroCurso.pdf"
        val archivo = File(carpeta, nombreArchivo)

        pdfDocument.writeTo(FileOutputStream(archivo))
        pdfDocument.close()

        return archivo
    }
}