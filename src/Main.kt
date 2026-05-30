import java.io.File

data class Car(
    val id: Int,
    val brand: String,
    val model: String,
    val licensePlate: String,
    val year: Int,
    val pricePerDay: Double,
    val isAvailable: Boolean,
    val mileage: Int
)

class CarManager {
    private val cars: MutableList<Car> = mutableListOf()
    private var nextId: Int = 1

    fun getAll(): List<Car> = cars.toList()

    fun getById(id: Int): Car? =
        cars.find { it.id == id } //возвращает первый элемент где условие истинно

    fun add(car: Car): Car {
        val newCar = car.copy(id = nextId++)
        cars.add(newCar)
        return newCar
    }

    fun update(updated: Car): Boolean {
        val index = cars.indexOfFirst { it.id == updated.id }
        if (index == -1) return false
        cars[index] = updated // Заменяем старый объект новым по найденной позиции
        return true
    }

    fun delete(id: Int): Boolean = cars.removeIf { it.id == id }

    fun searchByBrand(query: String): List<Car> =
        cars.filter { it.brand.contains(query, ignoreCase = true) } // регистр не важен

    fun searchByModel(query: String): List<Car> =
        cars.filter { it.model.contains(query, ignoreCase = true) }

    fun sortByPrice(): List<Car> =
        cars.sortedBy { it.pricePerDay } // сортировка от меньшего к большему, исходный список не меняется

    fun sortByYear(): List<Car> = cars.sortedByDescending { it.year } // от нового к старому (по убыванию)
    fun sortByMileage(): List<Car> = cars.sortedBy { it.mileage } // сортировка по пробегу от меньшего к большему

    fun averagePrice(): Double = if (cars.isEmpty()) 0.0 else cars.map { it.pricePerDay }
        .average() // проверяем пустой или нет, превращаем в список цен и считаем среднее

    fun maxPrice(): Double = cars.maxOfOrNull { it.pricePerDay } ?: 0.0
    fun minPrice(): Double = cars.minOfOrNull { it.pricePerDay } ?: 0.0
    fun totalMileage(): Long = cars.sumOf { it.mileage.toLong() }
    fun availableCount(): Int = cars.count { it.isAvailable }

    fun saveToJson(path: String): Result<Unit> = runCatching {
        val sb = StringBuilder("[\n")
        cars.forEachIndexed { i, c ->
            sb.append("  {\n")
            sb.append("    \"id\": ${c.id},\n")
            sb.append("    \"brand\": \"${c.brand}\",\n")
            sb.append("    \"model\": \"${c.model}\",\n")
            sb.append("    \"licensePlate\": \"${c.licensePlate}\",\n")
            sb.append("    \"year\": ${c.year},\n")
            sb.append("    \"pricePerDay\": ${c.pricePerDay},\n")
            sb.append("    \"isAvailable\": ${c.isAvailable},\n")
            sb.append("    \"mileage\": ${c.mileage}\n")
            sb.append("  }")
            if (i < cars.size - 1) sb.append(",")
            sb.append("\n")
        }
        sb.append("]")
        File(path).writeText(sb.toString())
    }

    fun loadFromJson(path: String): Result<Int> = runCatching {
        val text = File(path).readText() // читаем файл в одну строку
        cars.clear()
        val blocks = text.split("{").drop(1) //  первый элемент пустой – отбрасываем
        for (block in blocks) {
            val clean = block.substringBefore("}") // берём содержимое до первой '}'
            fun field(name: String): String =
                Regex("\"$name\"\\s*:\\s*\"?([^,\"\\n}]+)\"?")
                    .find(clean)?.groupValues?.get(1)?.trim() ?: ""
            val id = field("id").toIntOrNull() ?: continue
            val brand = field("brand")
            val model = field("model")
            val plate = field("licensePlate")
            val year = field("year").toIntOrNull() ?: continue
            val price = field("pricePerDay").toDoubleOrNull() ?: continue
            val avail = field("isAvailable").toBooleanStrictOrNull() ?: false
            val miles = field("mileage").toIntOrNull() ?: 0
            cars.add(Car(id, brand, model, plate, year, price, avail, miles))
        }
        nextId = (cars.maxOfOrNull { it.id } ?: 0) + 1 // восстанавливаем счётчик ID
        cars.size
    }

    fun saveToCsv(path: String): Result<Unit> = runCatching {
        val header = "id;brand;model;licensePlate;year;pricePerDay;isAvailable;mileage" // название колонок
        val rows = cars.joinToString("\n") {
            "${it.id};${it.brand};${it.model};${it.licensePlate};${it.year};${it.pricePerDay};${it.isAvailable};${it.mileage}"
        }
        File(path).writeText("$header\n$rows") // записываем в файл
    }

    fun loadFromCsv(path: String): Result<Int> = runCatching {
        val lines = File(path).readLines() // читаем файл и разбиваем на строки
        cars.clear()
        lines.drop(1).forEach { line -> // пропускаем первую строку (заголовок) и перебираем остальное
            val p = line.split(";")
            if (p.size == 8) { // проверяем кол-во полей
                cars.add(
                    Car(
                        id = p[0].trim().toInt(),
                        brand = p[1].trim(),
                        model = p[2].trim(),
                        licensePlate = p[3].trim(),
                        year = p[4].trim().toInt(),
                        pricePerDay = p[5].trim().toDouble(),
                        isAvailable = p[6].trim().toBoolean(),
                        mileage = p[7].trim().toInt()
                    )
                )
            }
        }
        nextId = (cars.maxOfOrNull { it.id } ?: 0) + 1
        cars.size
    }

    fun printTable(list: List<Car>) {
        val line = "-".repeat(95)
        val header = "%-4s | %-14s | %-14s | %-10s | %-4s | %-10s | %-9s | %s"
            .format("ID", "Марка", "Модель", "Гос.номер", "Год", "Цена/день", "Доступен", "Пробег") // форматируем заголовок
        if (list.isEmpty()) {
            println("  (список пуст)")
            return
        }
        println(line)
        println(header)
        println(line)
        list.forEach { c ->
            println(
                "%-4d | %-14s | %-14s | %-10s | %-4d | %-10.2f | %-9s | %d км"
                    .format(
                        c.id, c.brand, c.model, c.licensePlate,
                        c.year, c.pricePerDay,
                        if (c.isAvailable) "Да" else "Нет",
                        c.mileage
                    )
            )
        }
        println(line)
        println("Всего записей: ${list.size}")
    }

    private fun readNonBlank(prompt: String): String {
        while (true) { // бесконечный цикл
            print(prompt)
            val s = readLine()?.trim() ?: ""
            if (s.isNotEmpty()) return s // если строка не пустая возвращаем и выходим
            println("  ! Поле не может быть пустым. Повторите ввод.")
        }
    }

    private fun readInt(prompt: String, min: Int = Int.MIN_VALUE, max: Int = Int.MAX_VALUE): Int {
        while (true) {
            print(prompt)
            val n = readLine()?.trim()?.toIntOrNull()
            if (n != null && n in min..max) return n
            println("  ! Введите целое число от $min до $max.")
        }
    }

    private fun readDouble(prompt: String, min: Double = 0.0): Double {
        while (true) {
            print(prompt)
            val d = readLine()?.trim()?.replace(",", ".")?.toDoubleOrNull()
            if (d != null && d >= min) return d
            println("  ! Введите число >= $min.")
        }
    }

    private fun readBoolean(prompt: String): Boolean {
        while (true) {
            print("$prompt [д/н]: ")
            return when (readLine()?.trim()?.lowercase()) {
                "д", "да", "y", "yes", "1" -> true
                "н", "нет", "n", "no", "0" -> false
                else -> {
                    println("  ! Введите 'д' или 'н'.")
                    continue
                }
            }
        }
    }

    fun actionAdd() {
        println("\n-- Добавление нового автомобиля --------------")
        val brand = readNonBlank("Марка: ")
        val model = readNonBlank("Модель: ")
        val licensePlate = readNonBlank("Гос. номер: ")
        val year = readInt("Год выпуска: ", 1900, 2100)
        val price = readDouble("Цена аренды в день (руб.): ")
        val available = readBoolean("Доступен для аренды?")
        val mileage = readInt("Пробег (км): ", 0)
        val car = add(Car(0, brand, model, licensePlate, year, price, available, mileage))
        println("  + Автомобиль добавлен с ID = ${car.id}")
    }

    fun actionEdit() {
        println("\n-- Редактирование автомобиля ------------------")
        if (getAll().isEmpty()) { // проверяем есть ли автомобили
            println("  (список пуст)")
            return
        }
        val id = readInt("Введите ID автомобиля: ")
        val car = getById(id) ?: run {
            println("  ! ID=$id не найден.")
            return
        }
        println("Текущие данные:")
        printTable(listOf(car))
        println("Оставьте поле пустым, чтобы не менять значение.")

        fun ask(prompt: String, current: String): String {
            print("$prompt [$current]: ")
            val s = readLine()?.trim() ?: ""
            return if (s.isEmpty()) current else s
        }

        val brand = ask("Марка", car.brand)
        val model = ask("Модель", car.model)
        val licensePlate = ask("Гос. номер", car.licensePlate)

        print("Год выпуска [${car.year}]: ")
        val year = readLine()?.trim()?.toIntOrNull()?.takeIf { it in 1900..2100 } ?: car.year

        print("Цена/день [${car.pricePerDay}]: ")
        val price = readLine()?.trim()?.replace(",", ".")?.toDoubleOrNull()
            ?.takeIf { it >= 0 } ?: car.pricePerDay

        print("Доступен? [${if (car.isAvailable) "д" else "н"}]: ")
        val available = when (readLine()?.trim()?.lowercase()) {
            "д", "да" -> true
            "н", "нет" -> false
            else -> car.isAvailable
        }

        print("Пробег [${car.mileage}]: ")
        val mileage = readLine()?.trim()?.toIntOrNull()?.takeIf { it >= 0 } ?: car.mileage

        update(
            car.copy(
                brand = brand, model = model, licensePlate = licensePlate,
                year = year, pricePerDay = price, isAvailable = available, mileage = mileage
            )
        )
        println("  + Данные обновлены.")
    }

    fun actionDelete() {
        println("\n-- Удаление автомобиля ------------------------")
        if (getAll().isEmpty()) {
            println("  (список пуст)")
            return
        }
        val id = readInt("Введите ID: ")
        val car = getById(id) ?: run {
            println("  ! ID=$id не найден.")
            return
        }
        println("Будет удалён: ${car.brand} ${car.model} (${car.licensePlate})")
        if (readBoolean("Подтвердить?")) {
            delete(id)
            println("  + Удалён.")
        } else {
            println("  Отменено.")
        }
    }

    fun actionSearch() {
        println("\n-- Поиск --------------------------------------")
        println("  1. По марке")
        println("  2. По модели")
        val choice = readInt("Выберите: ", 1, 2)
        val query = readNonBlank("Строка поиска: ")
        printTable(if (choice == 1) searchByBrand(query) else searchByModel(query))
    }

    fun actionSort() {
        println("\n-- Сортировка ---------------------------------")
        println("  1. По цене (возрастание)")
        println("  2. По году (сначала новые)")
        println("  3. По пробегу (возрастание)")
        printTable(
            when (readInt("Выберите: ", 1, 3)) {
                1 -> sortByPrice()
                2 -> sortByYear()
                else -> sortByMileage()
            }
        )
    }

    fun actionAggregate() {
        println("\n-- Агрегированные показатели ------------------")
        if (getAll().isEmpty()) {
            println("  (список пуст)")
            return
        }
        println("  Всего автомобилей:      ${getAll().size}")
        println("  Доступно для аренды:    ${availableCount()}")
        println("  Средняя цена/день:      ${"%.2f".format(averagePrice())} руб.")
        println("  Максимальная цена/день: ${"%.2f".format(maxPrice())} руб.")
        println("  Минимальная цена/день:  ${"%.2f".format(minPrice())} руб.")
        println("  Суммарный пробег парка: ${totalMileage()} км")
    }

    fun actionSave() {
        println("\n-- Сохранение ---------------------------------")
        println("  1. JSON")
        println("  2. CSV")
        val fmt = readInt("Формат: ", 1, 2)
        val default = if (fmt == 1) "cars.json" else "cars.csv"
        print("Имя файла [$default]: ")
        val input = readLine()?.trim() ?: ""
        val path = if (input.isEmpty()) default else input // если ввод пустой, используем имя по умолчанию
        val result = if (fmt == 1) saveToJson(path) else saveToCsv(path)
        result
            .onSuccess { println("  + Сохранено в $path") }
            .onFailure { println("  ! Ошибка: ${it.message}") }
    }

    fun actionLoad() {
        println("\n-- Загрузка -----------------------------------")
        println("  1. JSON")
        println("  2. CSV")
        val fmt = readInt("Формат: ", 1, 2)
        val default = if (fmt == 1) "cars.json" else "cars.csv"
        print("Имя файла [$default]: ")
        val input = readLine()?.trim() ?: ""
        val path = if (input.isEmpty()) default else input
        val result = if (fmt == 1) loadFromJson(path) else loadFromCsv(path)
        result
            .onSuccess { println("  + Загружено $it записей из $path") }
            .onFailure { println("  ! Ошибка: ${it.message}") }
    }

    fun seedData() {
        listOf(
            Car(0, "Toyota", "Camry", "A001AA77", 2021, 3500.0, true, 45000),
            Car(0, "BMW", "X5", "B002BB77", 2022, 7200.0, false, 22000),
            Car(0, "Hyundai", "Solaris", "C003CC77", 2020, 1800.0, true, 78000),
            Car(0, "Kia", "Sportage", "E004EE77", 2023, 4100.0, true, 11000),
            Car(0, "Volkswagen", "Polo", "K005KK77", 2019, 1600.0, false, 110000),
            Car(0, "Mercedes", "E-Class", "M006MM77", 2022, 8500.0, true, 18500),
            Car(0, "Lada", "Vesta", "N007NN77", 2020, 1100.0, true, 55000),
        ).forEach { add(it) }
    }
}

fun main() {
    val manager = CarManager()
    val defaultFile = "cars.json"

    if (File(defaultFile).exists()) {
        manager.loadFromJson(defaultFile)
            .onSuccess { println("+ Загружено $it записей из $defaultFile") }
            .onFailure { println("! Не удалось загрузить файл: ${it.message}") }
    } else {
        println("i Файл данных не найден. Загружены демонстрационные данные.")
        manager.seedData()
    }

    while (true) {
        // Меню прямо в main
        println()
        println("===========================================")
        println("  СИСТЕМА УЧЁТА АВТОМОБИЛЕЙ В ПРОКАТЕ")
        println("===========================================")
        println("  1. Показать все автомобили")
        println("  2. Добавить автомобиль")
        println("  3. Редактировать автомобиль")
        println("  4. Удалить автомобиль")
        println("  5. Поиск")
        println("  6. Сортировка")
        println("  7. Агрегированные показатели")
        println("  8. Сохранить данные")
        println("  9. Загрузить данные")
        println("  0. Выход")
        println("===========================================")
        print("Выберите пункт меню: ")

        when (readLine()?.trim()) {
            "1" -> manager.printTable(manager.getAll())
            "2" -> manager.actionAdd()
            "3" -> manager.actionEdit()
            "4" -> manager.actionDelete()
            "5" -> manager.actionSearch()
            "6" -> manager.actionSort()
            "7" -> manager.actionAggregate()
            "8" -> manager.actionSave()
            "9" -> manager.actionLoad()
            "0" -> {
                manager.saveToJson(defaultFile)
                    .onSuccess { println("\n+ Данные сохранены в $defaultFile. До свидания!") }
                    .onFailure { println("\n! Ошибка автосохранения: ${it.message}") }
                return
            }
            else -> println("  ! Неверный пункт. Введите число от 0 до 9.")
        }
    }
}