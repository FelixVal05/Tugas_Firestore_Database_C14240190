package FelixVal05.firebase

import FelixVal05.firebase.databinding.ActivityMainBinding
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.SimpleAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import android.widget.ImageView

private lateinit var binding: ActivityMainBinding
class MainActivity : AppCompatActivity() {
//    var dataProvinsi = ArrayList<dtProvinsi>()
    var dataProvinsi: MutableList<Map<String,Any>> = ArrayList()
//    lateinit var lvAdapter: ArrayAdapter<dtProvinsi>
    lateinit var lvAdapter: SimpleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val db = Firebase.firestore
//        lvAdapter = ArrayAdapter<dtProvinsi>(
//            this,
//            android.R.layout.simple_list_item_1,
//            dataProvinsi
//        )
        lvAdapter = SimpleAdapter(
            this,
            dataProvinsi,
            android.R.layout.simple_list_item_2,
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
            val provinsi = binding.etProvinsi.text.toString()
            val ibukota = binding.etIbuKota.text.toString()
            tambahData(db,provinsi,ibukota)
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

    fun tambahData(db: FirebaseFirestore, provinsi:String, ibukota:String){
        val dataBaru = dtProvinsi(provinsi,ibukota)
        db.collection("tbProvinsi")
            .document(dataBaru.provinsi)
            .set(dataBaru)
            .addOnSuccessListener {
                binding.etProvinsi.setText("")
                binding.etIbuKota.setText("")
                Log.d("Firebase",dataBaru.provinsi + "Berhasil ditambahkan")
            }
            .addOnFailureListener {
                Log.d("Firebase",it.message.toString())
            }
        readData(db)
    }

    fun readData(db: FirebaseFirestore){
        db.collection("tbProvinsi").get()
            .addOnSuccessListener {
                result ->
                dataProvinsi.clear()
                for (item in result){
//                    val itemdata = dtProvinsi(item.data["provinsi"].toString(),
//                        item.data["ibukota"].toString()
//                    )
//                    dataProvinsi.add(itemdata)
                    val dt: MutableMap<String,Any> = HashMap(3)
                    dt["Img"] = R.drawable.ic_launcher_background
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
}