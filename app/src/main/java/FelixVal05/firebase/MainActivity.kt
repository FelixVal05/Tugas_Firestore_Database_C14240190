package FelixVal05.firebase

import FelixVal05.firebase.databinding.ActivityMainBinding
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.SimpleAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    private val CLOUDINARY_CLOUD_NAME = "i8g0zvyb"
    private val UNSIGNED_UPLOAD_PRESET = "ml_default"

    private var selectedImageUri : Uri? = null
    private var cameraImageUri : Uri? = null

    var dataProvinsi: MutableList<Map<String,Any>> = ArrayList()
    lateinit var lvAdapter: SimpleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val config = mapOf("cloud_name" to CLOUDINARY_CLOUD_NAME)
        MediaManager.init(this, config)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val db = Firebase.firestore
        lvAdapter = SimpleAdapter(
            this,
            dataProvinsi,
            R.layout.list_item_with_image,
            arrayOf<String>("Img","Pro","Ibu"),
            intArrayOf(R.id.imgLogo, R.id.text1, R.id.text2)
        )

        lvAdapter.setViewBinder{view, data, _ ->
            if (view.id == R.id.imgLogo){
                val imgView = view as ImageView
                val defaultImage = R.drawable.ic_launcher_background

                if (data is String && data.isNotEmpty()){
                    Glide.with(this@MainActivity)
                        .load(data)
                        .placeholder(defaultImage)
                        .error(defaultImage)
                        .centerCrop()
                        .into(imgView)
                }
                else {
                    imgView.setImageResource(defaultImage)
                }
                return@setViewBinder true
            }
            false
        }
        binding.lvData.adapter = lvAdapter

        binding.btnSimpan.setOnClickListener {
            val provinsi = binding.etProvinsi.text.toString().trim()
            val ibukota = binding.etIbuKota.text.toString().trim()

            if (provinsi.isEmpty() || ibukota.isEmpty()){
                Log.w("Firebase","Provinsi dan ibukota tidak boleh kosong")
                return@setOnClickListener
            }

            if (selectedImageUri != null){
                uploadToCloudinary(db, selectedImageUri!!, provinsi, ibukota)
            }
            else {
                tambahData(db, provinsi, ibukota, "")
            }
        }

        binding.ivUpload.setOnClickListener {
            showImagePickDialog()
        }

        binding.lvData.setOnItemLongClickListener {parent, view, position, id ->
            val namaProvinsi = dataProvinsi[position]["Pro"].toString()
            if (namaProvinsi != null){
                db.collection("tbProvinsi")
                    .document(namaProvinsi)
                    .delete()
                    .addOnSuccessListener {
                        Log.d("Firebase","$namaProvinsi Berhasil dihapus")
                        readData(db)
                    }
                    .addOnFailureListener {
                        Log.w("Firebase",it.message.toString())
                    }
            }
            true
        }

        readData(db)
    }

    fun tambahData(db: FirebaseFirestore, provinsi:String, ibukota:String, imageUrl: String){
        val dataBaru = dtProvinsi(provinsi, ibukota, imageUrl)
        db.collection("tbProvinsi")
            .document(dataBaru.provinsi)
            .set(dataBaru)
            .addOnSuccessListener {
                binding.etProvinsi.setText("")
                binding.etIbuKota.setText("")
                binding.ivUpload.setImageResource(R.drawable.ic_launcher_background)
                selectedImageUri = null
                Log.d("Firebase",dataBaru.provinsi + " Berhasil ditambahkan")
                readData(db)
            }
            .addOnFailureListener {
                Log.d("Firebase",it.message.toString())
            }
    }

    fun readData(db: FirebaseFirestore){
        db.collection("tbProvinsi").get()
            .addOnSuccessListener {
                    result ->
                dataProvinsi.clear()
                for (item in result){
                    val dt: MutableMap<String,Any> = HashMap(3)
                    dt["Img"] = item.data["imageUrl"].toString()
                    dt["Pro"] = item.data["provinsi"].toString()
                    dt["Ibu"] = item.data["ibukota"].toString()
                    dataProvinsi.add(dt)
                }
                lvAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Log.d("Firebase",it.message.toString())
            }
    }

    private val pickImageFromGallery = registerForActivityResult(ActivityResultContracts.GetContent()){
            uri: Uri? ->
        uri?.let{
            selectedImageUri = it
            binding.ivUpload.setImageURI(it)
        }
    }

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()){
            success: Boolean ->
        if (success){
            selectedImageUri = cameraImageUri
            binding.ivUpload.setImageURI(selectedImageUri)
        }
    }

    private fun createImageUri() : Uri? {
        val imageFile = File(
            cacheDir,
            "temp_image_${System.currentTimeMillis()}.jpg"
        )
        return FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            imageFile
        )
    }

    private fun showImagePickDialog() {
        val options = arrayOf("Pilih dari Galeri", "Ambil Foto")
        AlertDialog.Builder(this)
            .setTitle("Pilih Gambar")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> pickImageFromGallery.launch("image/*")
                    1 -> {
                        createImageUri()?.let { uri ->
                            cameraImageUri = uri
                            takePicture.launch(uri)
                        } ?: run {
                            Toast.makeText(
                                this,
                                "Gagal menyiapkan kamera",
                                Toast.LENGTH_SHORT
                            ).show()
                            Log.e("Camera", "createImageUri() mengembalikan null")
                        }
                    }
                }
            }.show()
    }

    private fun uploadToCloudinary(db: FirebaseFirestore, uri: Uri, provinsi: String, ibukota: String) {
        Log.d("Cloudinary", "Uploading with preset: $UNSIGNED_UPLOAD_PRESET")

        MediaManager.get().upload(uri)
            .unsigned(UNSIGNED_UPLOAD_PRESET)
            .option("folder", "cobaUpload")
            .callback(object : UploadCallback {
                override fun onStart(requestId: String?) {
                    Log.d("Cloudinary","Upload started : $requestId")
                }

                override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {
                }

                override fun onSuccess(requestId: String?, resultData: Map<*, *>?) {
                    val url = resultData?.get("secure_url")?.toString()
                    Log.d("Cloudinary","Upload Success: $url")
                    tambahData(db, provinsi, ibukota, url ?: "")
                }

                override fun onError(requestId: String?, error: ErrorInfo?) {
                    val errorMessage = error?.description ?: "Unknown error"
                    Log.e("Cloudinary","Upload error: $errorMessage")
                    Toast.makeText(
                        baseContext,
                        "Upload Gagal: $errorMessage",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onReschedule(requestId: String?, error: ErrorInfo?) {
                    Log.e("Cloudinary","Upload reschedule: $requestId")
                }
            }).dispatch()
    }
}