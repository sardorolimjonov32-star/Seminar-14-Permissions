data class PermissionModel(
    var granted: Boolean = false,
    var rationale: Boolean = false,
    var dialogShows: Boolean = true,
    private var denialCount: Int = 0
) {
    fun request(userAllows: Boolean) {
        if (!dialogShows) {
            println("no dialog, denied immediately")
            granted = false
            rationale = false
            return
        }

        if (userAllows) {
            granted = true
            rationale = false
        } else {
            granted = false
            denialCount++
            rationale = denialCount == 1
            if (denialCount >= 2) dialogShows = false
        }
    }

    fun printState(step: String) {
        println("$step -> granted=$granted, rationale=$rationale, dialogShows=$dialogShows")
    }
}

fun main() {
    val permission = PermissionModel()

    permission.request(userAllows = false)
    permission.printState("1. deny")

    permission.request(userAllows = false)
    permission.printState("2. deny")

    permission.request(userAllows = false)
    permission.printState("3. request")

    // The model's assignment scenario asks for an allow after the third attempt.
    // After two denials the dialog is no longer shown, so this attempt is also denied.
    permission.request(userAllows = true)
    permission.printState("4. allow attempt")
}
