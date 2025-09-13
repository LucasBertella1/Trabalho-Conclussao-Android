    package br.edu.utfpr.cataractdetect

    import android.content.Intent
    import android.content.pm.PackageManager
    import android.graphics.Bitmap
    import android.media.ThumbnailUtils
    import android.os.Bundle
    import android.provider.MediaStore
    import android.widget.Button
    import android.widget.ImageView
    import android.widget.TextView
    import androidx.activity.enableEdgeToEdge
    import androidx.appcompat.app.AppCompatActivity
    import org.tensorflow.lite.DataType
    import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
    import java.nio.ByteBuffer
    import java.nio.ByteOrder
    import androidx.core.app.ActivityCompat
    import androidx.core.content.ContextCompat
    import br.edu.utfpr.cataractdetect.ml.Mobilenetv2Convertido
    import java.text.SimpleDateFormat
    import java.util.Date
    import java.util.Locale


    class MainActivity : AppCompatActivity() {

        private lateinit var camera: Button
        private lateinit var gallery: Button
        private lateinit var history: Button
        private lateinit var imageView: ImageView
        private lateinit var result: TextView
        private val imageSize = 224


        private val classificationHistory = mutableListOf<String>()

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            enableEdgeToEdge()
            setContentView(R.layout.activity_main)

            camera = findViewById(R.id.button)
            gallery = findViewById(R.id.button2)
            history = findViewById(R.id.button3)
            imageView = findViewById(R.id.imageView)
            result = findViewById(R.id.result)

            camera.setOnClickListener {
                if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    startActivityForResult(cameraIntent, 3)
                } else {
                    ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.CAMERA), 100)
                }
            }

            history.setOnClickListener {
                val intent = Intent(this, HistoricoActivity::class.java)
                intent.putStringArrayListExtra("historyList", ArrayList(classificationHistory))
                startActivity(intent)
            }

            gallery.setOnClickListener {
                val galleryIntent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                startActivityForResult(galleryIntent, 1)
            }
        }

        data class ClassificationResult(
            val date: String,
            val result: String,
            val confidence: Float
        )

        private fun addToHistory(resultText: String, confidence: Float) {
            val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val currentDate = dateFormat.format(Date())

            classificationHistory.add(
                ClassificationResult(
                    date = currentDate,
                    result = resultText,
                    confidence = confidence
                ).toString()
            )
        }


        private fun classifyImage(image: Bitmap) {
            try {
                val model = Mobilenetv2Convertido.newInstance(applicationContext)

                val input = TensorBuffer.createFixedSize(intArrayOf(1, 224, 224, 3), DataType.FLOAT32)
                val byteBuffer = ByteBuffer.allocateDirect(4 * 224 * 224 * 3)
                byteBuffer.order(ByteOrder.nativeOrder())

                val pixels = IntArray(224 * 224)
                image.getPixels(pixels, 0, 224, 0, 0, 224, 224)

                var index = 0
                for (i in 0 until 224) {
                    for (j in 0 until 224) {
                        val pixel = pixels[index++]
                        byteBuffer.putFloat(((pixel shr 16 and 0xFF) / 127.5f) - 1f)
                        byteBuffer.putFloat(((pixel shr 8 and 0xFF) / 127.5f) - 1f)
                        byteBuffer.putFloat(((pixel and 0xFF) / 127.5f) - 1f)
                    }
                }

                input.loadBuffer(byteBuffer)

                val outputs = model.process(input)
                val output = outputs.outputFeature0AsTensorBuffer

                val confidences = output.floatArray
                val maxConfidenceIndex = confidences.indices.maxByOrNull { confidences[it] } ?: -1

                val classes = arrayOf("Com Catarata", "Sem Catarata")
                val resultText = classes[maxConfidenceIndex]
                val confidence = confidences[maxConfidenceIndex] * 100

                result.text = "$resultText (${"%.2f".format(confidence)}%)"

                addToHistory(resultText, confidence)

                model.close()
            } catch (e: Exception) {
                e.printStackTrace()
                result.text = "Erro na classificação"
            }
        }

        override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
            super.onActivityResult(requestCode, resultCode, data)

            if (resultCode == RESULT_OK) {
                when (requestCode) {
                    3 -> {
                        val image = data?.extras?.get("data") as? Bitmap
                        image?.let {
                            val dimension = minOf(it.width, it.height)
                            val croppedImage = ThumbnailUtils.extractThumbnail(it, dimension, dimension)
                            imageView.setImageBitmap(croppedImage)
                            val resized = Bitmap.createScaledBitmap(croppedImage, 224, 224, false)
                            classifyImage(resized)
                        }
                    }
                    1 -> {
                        val uri = data?.data
                        try {
                            val image = uri?.let { MediaStore.Images.Media.getBitmap(this.contentResolver, it) }
                            image?.let {
                                imageView.setImageBitmap(it)
                                val resized = Bitmap.createScaledBitmap(it, 224, 224, false)
                                classifyImage(resized)
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }

        override fun onRequestPermissionsResult(
            requestCode: Int,
            permissions: Array<out String>,
            grantResults: IntArray
        ) {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)
            if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                val cameraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                startActivityForResult(cameraIntent, 3)
            }
        }
    }
