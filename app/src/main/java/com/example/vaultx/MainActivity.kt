package com.example.vaultx

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var photoAdapter: PhotoAdapter
    private val hiddenFiles = mutableListOf<File>()

    private val pickMediaLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                copyAndEncryptFile(uri)
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (!isGranted) {
            Toast.makeText(this, "Notifications needed to open vault via dialer on newer Android versions", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Ensure the launcher component is enabled on startup
        enableAppIcon()

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = GridLayoutManager(this, 3)

        loadHiddenFiles()
        photoAdapter = PhotoAdapter(hiddenFiles)
        recyclerView.adapter = photoAdapter

        findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            pickMedia()
        }

        checkNotificationPermission()
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        finish()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return super.onOptionsItemSelected(item)
    }

    private fun enableAppIcon() {
        try {
            val componentName = ComponentName(this, "com.example.vaultx.CalculatorAlias")
            packageManager.setComponentEnabledSetting(
                componentName,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun pickMedia() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
        }
        pickMediaLauncher.launch(intent)
    }

    private fun copyAndEncryptFile(sourceUri: Uri) {
        try {
            val key = KeyManager.getKey(this)
            val inputStream = contentResolver.openInputStream(sourceUri) ?: return

            val fileName = "vault_enc_${System.currentTimeMillis()}"
            val destinationDir = File(filesDir, "secure")
            if (!destinationDir.exists()) {
                destinationDir.mkdirs()
            }
            val destinationFile = File(destinationDir, fileName)

            FileOutputStream(destinationFile).use { outputStream ->
                CryptoUtils.encrypt(key, inputStream, outputStream)
            }

            inputStream.close()
            // contentResolver.delete(sourceUri, null, null)

            hiddenFiles.add(destinationFile)
            photoAdapter.notifyItemInserted(hiddenFiles.size - 1)
            Toast.makeText(this, "File hidden successfully", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to hide file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadHiddenFiles() {
        val secureDir = File(filesDir, "secure")
        if (secureDir.exists()) {
            hiddenFiles.addAll(secureDir.listFiles() ?: emptyArray())
        }
    }
}
