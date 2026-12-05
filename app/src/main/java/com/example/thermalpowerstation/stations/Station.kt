package com.example.thermalpowerstation.stations

enum class UnitType(val label: String, val description: String) {
    CombinedCycle("ПГУ", "Парогазовий блок"),
    GasTurbine("ГТУ", "Газотурбінний блок"),
    Condensing("КЕС", "Конденсаційний блок")
}

enum class StationStatus(val label: String) {
    Active("Активна"), Maintenance("На ремонті"), Reserve("Резерв")
}

data class Coordinates(val latitude: Double, val longitude: Double)

data class Station(
    val id: Int,
    val name: String,
    val type: UnitType,
    val status: StationStatus,
    val powerMw: Int,
    val forecastMw: Int,
    val gasPerHour: Int,
    val updatedOn: String,
    val coordinates: Coordinates,
    val description: String
)

// Навчальні установки й умовні координати в межах України.
val stations = listOf(
    Station(1, "Бузька ТЕС", UnitType.CombinedCycle, StationStatus.Active,
        245, 252, 48, "2026-11-27", Coordinates(49.23, 28.46),
        "Тепло вихлопних газів використовується для виробництва пари."),
    Station(2, "Деснянська ТЕС", UnitType.GasTurbine, StationStatus.Reserve,
        135, 142, 34, "2026-11-19", Coordinates(51.49, 31.30),
        "Резервний блок для швидкого покриття пікових навантажень."),
    Station(3, "Подільська ТЕС", UnitType.Condensing, StationStatus.Maintenance,
        168, 175, 46, "2026-11-24", Coordinates(49.56, 25.60),
        "Паровий блок із газовим котлом і конденсатором."),
    Station(4, "Слобожанська ТЕС", UnitType.CombinedCycle, StationStatus.Active,
        285, 292, 54, "2026-12-01", Coordinates(49.99, 36.23),
        "Парогазова установка для роботи в базовому режимі."),
    Station(5, "Степова ТЕС", UnitType.GasTurbine, StationStatus.Active,
        112, 120, 29, "2026-11-29", Coordinates(47.83, 35.15),
        "Маневровий блок для компенсації змін попиту."),
    Station(6, "Таврійська ТЕС", UnitType.CombinedCycle, StationStatus.Maintenance,
        218, 227, 43, "2026-11-18", Coordinates(46.64, 32.60),
        "Парогазовий блок проходить плановий огляд котла-утилізатора."),
    Station(7, "Дністровська ТЕС", UnitType.GasTurbine, StationStatus.Reserve,
        152, 160, 37, "2026-11-22", Coordinates(48.29, 25.94),
        "Газотурбінний блок утримується в оперативному резерві."),
    Station(8, "Причорноморська ТЕС", UnitType.Condensing, StationStatus.Active,
        195, 201, 49, "2026-11-30", Coordinates(46.48, 30.73),
        "Газовий котел живить парову турбіну конденсаційного циклу.")
)

enum class StationSort(val label: String, val comparator: Comparator<Station>) {
    Name("За назвою", compareBy { it.name }),
    Type("За типом", compareBy({ it.type.label }, { it.name })),
    PowerDescending("Потужність ↓", compareByDescending<Station> { it.powerMw }.thenBy { it.name }),
    PowerAscending("Потужність ↑", compareBy({ it.powerMw }, { it.name })),
    Updated("За датою", compareByDescending<Station> { it.updatedOn }.thenBy { it.name })
}

data class StationFilter(
    val query: String = "",
    val type: UnitType? = null,
    val status: StationStatus? = null,
    val sort: StationSort = StationSort.Name
) {
    fun apply(): List<Station> = stations.filter {
        it.name.contains(query.trim(), ignoreCase = true) &&
            (type == null || it.type == type) && (status == null || it.status == status)
    }.sortedWith(sort.comparator)
}
