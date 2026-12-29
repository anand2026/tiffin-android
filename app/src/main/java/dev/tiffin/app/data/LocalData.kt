package dev.tiffin.app.data

import com.google.gson.JsonParser
import dev.tiffin.app.domain.*
import java.io.*
import java.util.Properties

class JsonCatalogue(private val open: () -> Reader) : Catalogue {
    override fun load(): List<Kitchen> = open().use { reader ->
        val ids = mutableSetOf<String>()
        JsonParser.parseReader(reader).asJsonArray.map { row ->
            val item = row.asJsonObject
            fun text(key: String) = item[key].asString.trim().also { require(it.isNotBlank()) }
            val meals = item["menu"].asJsonArray.map { it.asString.trim() }
            require(meals.size == 7 && meals.none(String::isBlank))
            Kitchen(
                text("id").also { require(ids.add(it)) }, text("name"), text("cuisine"),
                item["price"].asInt.also { require(it > 0) },
                text("veg").toBooleanStrict(),
                item["rating"].asDouble.also { require(it in 0.0..5.0) }, meals
            )
        }
    }
}

// Both files live in the same private directory. Publish only after a successful sync.
class FileAccountStore(private val file: File) : AccountStore {
    override fun read(): Account {
        if (!file.exists()) return Account()
        val data = Properties().apply { file.inputStream().use { load(it) } }
        return Account(data.getProperty("launches").toInt().also { require(it >= 0) },
            data.getProperty("paidAt")?.toLong())
    }

    override fun write(account: Account) {
        val temp = File(file.parentFile, file.name + ".tmp")
        val data = Properties().apply {
            setProperty("launches", account.launches.toString())
            account.paidAt?.let { setProperty("paidAt", it.toString()) }
        }
        temp.outputStream().use { data.store(it, null); it.fd.sync() }
        if (!temp.renameTo(file)) throw IOException("Account update failed")
    }
}
