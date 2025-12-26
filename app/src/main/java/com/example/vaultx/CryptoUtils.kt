package com.example.vaultx

import java.io.InputStream
import java.io.OutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

object CryptoUtils {

    private const val ALGORITHM = "AES"
    private const val TRANSFORMATION = "AES/CBC/PKCS7Padding"

    fun generateKey(): SecretKey {
        val keyGen = KeyGenerator.getInstance(ALGORITHM)
        keyGen.init(256)
        return keyGen.generateKey()
    }

    fun encrypt(key: SecretKey, inputStream: InputStream, outputStream: OutputStream) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        outputStream.use { out ->
            out.write(iv) // Write IV to the beginning of the file
            val buffer = ByteArray(4 * 1024)
            var bytesRead: Int
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                val output = cipher.update(buffer, 0, bytesRead)
                if (output != null) out.write(output)
            }
            val output = cipher.doFinal()
            if (output != null) out.write(output)
        }
    }

    fun decrypt(key: SecretKey, inputStream: InputStream, outputStream: OutputStream) {
        inputStream.use { input ->
            val iv = ByteArray(16)
            input.read(iv) // Read the IV from the beginning of the file
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
            val buffer = ByteArray(4 * 1024)
            var bytesRead: Int
            while (input.read(buffer).also { bytesRead = it } != -1) {
                val output = cipher.update(buffer, 0, bytesRead)
                if (output != null) outputStream.write(output)
            }
            val output = cipher.doFinal()
            if (output != null) outputStream.write(output)
        }
    }
}
