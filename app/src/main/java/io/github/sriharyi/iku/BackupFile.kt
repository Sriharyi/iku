package io.github.sriharyi.iku

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Thousands of walks fit in this. Anything bigger is some other file, and reading it could fill the memory. */
private const val MOST_BYTES = 10_000_000

/** False if the place the walker picked didn't take the file, such as a drive app without internet. */
fun writeCopy(resolver: ContentResolver, file: Uri, text: String): Boolean = runCatching {
    // "wt" also clears what was in the file before, if the walker picked one that exists.
    checkNotNull(resolver.openOutputStream(file, "wt")).use { it.write(text.toByteArray()) }
}.isSuccess

fun readCopy(resolver: ContentResolver, file: Uri): ReadBackup = runCatching {
    readBackup(checkNotNull(resolver.openInputStream(file)).use { it.readText() })
}.getOrDefault(ReadBackup.NotIku)

private fun InputStream.readText(): String {
    val all = ByteArrayOutputStream()
    val some = ByteArray(8192)
    while (true) {
        val count = read(some)
        if (count < 0) return all.toString("UTF-8")
        all.write(some, 0, count)
        require(all.size() <= MOST_BYTES)
    }
}
