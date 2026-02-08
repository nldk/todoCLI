package org.example

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.main
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.arguments.argument
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BasicAuthCredentials
import io.ktor.client.plugins.auth.providers.basic
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.content
import io.ktor.http.isSuccess
import io.ktor.util.Platform
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.typesafe.config.ConfigFactory
import java.io.File
import java.util.Scanner

data class AppConfig(
    val host: String,
    val port: Int,
    val username: String,
    val password: String
)

object ConfigManager {
    private val configFile = File(System.getProperty("user.home"), ".todo.conf")

    fun loadConfig(): AppConfig {
        if (!configFile.exists()) {
            println("Config file not found at ${configFile.path}. Run 'todo setup' first.")
            throw IllegalStateException("Configuration required")
        }

        val configText = configFile.readText()
        val config = ConfigFactory.parseString(configText).resolve()

        return AppConfig(
            host = config.getString("server.host"),
            port = config.getInt("server.port"),
            username = config.getString("server.username"),
            password = config.getString("server.password")
        )
    }

    fun createConfigInteractively() {
        val scanner = Scanner(System.`in`)
        println("Config file not found. Let's set it up:")

        print("Host: ")
        val host = scanner.nextLine().trim()

        print("Port: ")
        val port = scanner.nextLine().trim().toIntOrNull() ?: 8080

        print("Username: ")
        val username = scanner.nextLine().trim()

        print("Password: ")
        val password = scanner.nextLine().trim()

        val content = """
            server {
                host = "$host"
                port = $port
                username = "$username"
                password = "$password"
            }
        """.trimIndent()

        configFile.writeText(content)
        println("Configuration saved to ${configFile.path}")
    }
}
var password = ""
var username = ""
var host = ""
var port = 0
@Serializable
data class TodoFile(val name: String,val todos: MutableList<Todo>)
@Serializable
data class Todo(val id: Int, var text: String, var done: Boolean = false)

class TodoCMD: CliktCommand(name="todo") {
    override fun run() {}
}

class AddTodo: CliktCommand(name="add") {
    val content by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
                realm = "Todo Server"
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            response = cient.post("http://$host:$port/AddTodo") {
                setBody(content)
            }
        }
        if (response.status.isSuccess()) {
            echo("Added todo with content: $content")
        }else{
            echo("Something went wrong: ${response.status.description}")
        }
    }
}

class ListTodos: CliktCommand(name="ls") {
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            response = cient.get("http://$host:$port/getTodos")
            if (response.status.isSuccess()) {
                val todofile = Json.decodeFromString<TodoFile>(response.bodyAsText())
                echo("Listing todos: ")
                for (i in todofile.todos){
                    echo("${i.id}: ${if (i.done) "done" else "not done"}: ${i.text}")
                }
            }else{
                echo("Something went wrong")
            }
        }
    }
}

class TodoDone: CliktCommand(name="done") {
    val id by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            response = cient.post("http://$host:$port/TodoDone"){
                setBody(Json.encodeToString(Todo(id.toInt(),"")))
            }
        }
    }
}
class TodoUnDone: CliktCommand(name="not done") {
    val id by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            response = cient.post("http://$host:$port/TodoUndone"){
                setBody(Json.encodeToString(Todo(id.toInt(),"")))
            }
        }
    }
}
class TodoDelete: CliktCommand(name="delete") {
    val id by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            response = cient.post("http://$host:$port/DeleteTodo"){
                setBody(Json.encodeToString(Todo(id.toInt(),"")))
            }
        }
    }
}
class TodoUpdate: CliktCommand(name="update") {
    val id by argument()
    val replacementText by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        lateinit var response: HttpResponse
        runBlocking {
            val todoR = cient.get("http://$host:$port/getTodoWithId") {
                setBody(id)
            }
            if (todoR.status.isSuccess()){
                val todo = Json.decodeFromString<Todo>(todoR.bodyAsText())
                response = cient.post("http://$host:$port/DeleteTodo"){
                    setBody(Json.encodeToString(Todo(id.toInt(),replacementText,todo.done)))
                }
                if (!response.status.isSuccess()) {
                    echo("something went wrong: ${response.status.description}")
                }
            }else{
                echo("Something went wrong: ${todoR.status.description}")
            }
        }
    }
}
class GetTodo: CliktCommand(name="get") {
    val id by argument()
    val cient = HttpClient(CIO){
        install(Auth){
            basic {
                sendWithoutRequest { true }
                credentials {
                    BasicAuthCredentials(
                        username = org.example.username,
                        password = org.example.password
                    )
                }
            }
        }
    }
    override fun run() {
        runBlocking {
            val todoR = cient.get("http://$host:$port/getTodoWithId"){
                setBody(id)
            }
            if (todoR.status.isSuccess()){
                val todo = Json.decodeFromString<Todo>(todoR.bodyAsText())
                echo("${todo.id}: ${if (todo.done) "done" else "not done"}: ${todo.text}")
            }else{
                echo("Something went wrong: ${todoR.status.description}")
            }
        }
    }
}
class SetupCommand : CliktCommand(name = "setup") {
    override fun run() {
        ConfigManager.createConfigInteractively()
    }
}
fun main(args: Array<String>) {
    if(File(System.getProperty("user.home"), ".todo.conf").exists()){
        val config = ConfigManager.loadConfig()
        host = config.host
        port = config.port
        username = config.username
        password = config.password
    }
    val root = TodoCMD()
    root.subcommands(AddTodo(), TodoDone(), ListTodos(), TodoUnDone(), TodoUpdate(), TodoDelete(), GetTodo(), SetupCommand())
    root.main(args)
}