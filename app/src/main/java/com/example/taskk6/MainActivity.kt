package com.example.taskk6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.taskk6.ui.theme.Taskk6Theme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Priority(val label: String, val color: Color) {
    LOW("Низкий", Color(0xFF43A047)),
    MEDIUM("Средний", Color(0xFFFFA000)),
    HIGH("Высокий", Color(0xFFE53935))
}

enum class Filter(val label: String) {
    ALL("Все"),
    ACTIVE("Активные"),
    DONE("Выполненные")
}

data class Task(
    val id: Int,
    val title: String,
    val priority: Priority,
    val done: Boolean = false
)

data class TodoState(
    val tasks: List<Task> = emptyList(),
    val filter: Filter = Filter.ALL,
    val title: String = "",
    val priority: Priority = Priority.MEDIUM,
    val error: Boolean = false
) {
    val visibleTasks: List<Task>
        get() = when (filter) {
            Filter.ALL -> tasks
            Filter.ACTIVE -> tasks.filter { !it.done }
            Filter.DONE -> tasks.filter { it.done }
        }

    val activeCount: Int
        get() = tasks.count { !it.done }
}

sealed interface Command {
    data class TitleChanged(val text: String) : Command
    data class PriorityChanged(val priority: Priority) : Command
    data object Add : Command
    data class Toggle(val id: Int) : Command
    data class Delete(val id: Int) : Command
    data class FilterChanged(val filter: Filter) : Command
}

class TodoViewModel : ViewModel() {

    private val _state = MutableStateFlow(
        TodoState(
            tasks = listOf(
                Task(1, "Сдать лабораторную", Priority.HIGH),
                Task(2, "Прочитать конспект", Priority.MEDIUM),
                Task(3, "Купить тетрадь", Priority.LOW, done = true)
            )
        )
    )
    val state: StateFlow<TodoState> = _state.asStateFlow()

    private var nextId = 4

    fun onCommand(command: Command) {
        when (command) {
            is Command.TitleChanged -> _state.update {
                it.copy(title = command.text, error = false)
            }

            is Command.PriorityChanged -> _state.update {
                it.copy(priority = command.priority)
            }

            Command.Add -> _state.update {
                if (it.title.isBlank()) {
                    it.copy(error = true)
                } else {
                    val task = Task(nextId++, it.title.trim(), it.priority)
                    it.copy(tasks = listOf(task) + it.tasks, title = "")
                }
            }

            is Command.Toggle -> _state.update { s ->
                s.copy(tasks = s.tasks.map {
                    if (it.id == command.id) it.copy(done = !it.done) else it
                })
            }

            is Command.Delete -> _state.update { s ->
                s.copy(tasks = s.tasks.filter { it.id != command.id })
            }

            is Command.FilterChanged -> _state.update {
                it.copy(filter = command.filter)
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Taskk6Theme {
                val viewModel: TodoViewModel = viewModel()
                val state by viewModel.state.collectAsState()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TodoScreen(
                        state = state,
                        onCommand = viewModel::onCommand,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

// ---------- UI ----------

@Composable
fun TodoScreen(
    state: TodoState,
    onCommand: (Command) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Планировщик задач", style = MaterialTheme.typography.headlineMedium)
        Text("Активных задач: ${state.activeCount}", fontSize = 16.sp)

        // Ввод новой задачи
        OutlinedTextField(
            value = state.title,
            onValueChange = { onCommand(Command.TitleChanged(it)) },
            label = { Text("Название задачи") },
            isError = state.error,
            supportingText = { if (state.error) Text("Введите название") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // Выбор приоритета
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Priority.entries.forEach { p ->
                ChoiceButton(
                    text = p.label,
                    selected = p == state.priority,
                    onClick = { onCommand(Command.PriorityChanged(p)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Button(
            onClick = { onCommand(Command.Add) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Добавить")
        }

        // Фильтры
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Filter.entries.forEach { f ->
                ChoiceButton(
                    text = f.label,
                    selected = f == state.filter,
                    onClick = { onCommand(Command.FilterChanged(f)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Список или пустое состояние
        val tasks = state.visibleTasks
        if (tasks.isEmpty()) {
            Text(
                text = if (state.tasks.isEmpty()) "Задач пока нет" else "В этом фильтре задач нет",
                modifier = Modifier.padding(top = 24.dp)
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(
                        task = task,
                        onToggle = { onCommand(Command.Toggle(task.id)) },
                        onDelete = { onCommand(Command.Delete(task.id)) }
                    )
                }
            }
        }
    }
}

@Composable
fun ChoiceButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(onClick = onClick, modifier = modifier) { Text(text, fontSize = 12.sp, maxLines = 1) }
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier) { Text(text, fontSize = 12.sp, maxLines = 1) }
    }
}

@Composable
fun TaskRow(
    task: Task,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Цветная полоска приоритета
        Box(
            modifier = Modifier
                .size(width = 8.dp, height = 40.dp)
                .background(task.priority.color)
        )
        Checkbox(checked = task.done, onCheckedChange = { onToggle() })
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                textDecoration = if (task.done) TextDecoration.LineThrough else null
            )
            Text(task.priority.label, fontSize = 12.sp, color = task.priority.color)
        }
        TextButton(onClick = onDelete) { Text("Удалить") }
    }
}

// ---------- Preview ----------

@Preview(showBackground = true)
@Composable
fun TodoScreenPreview() {
    Taskk6Theme {
        TodoScreen(
            state = TodoState(
                tasks = listOf(
                    Task(1, "Сдать лабораторную", Priority.HIGH),
                    Task(2, "Купить тетрадь", Priority.LOW, done = true)
                )
            ),
            onCommand = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun TodoScreenEmptyPreview() {
    Taskk6Theme {
        TodoScreen(state = TodoState(), onCommand = {})
    }
}
