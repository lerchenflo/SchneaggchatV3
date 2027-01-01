package org.lerchenflo.schneaggchatv3mp.utilities.format

import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.lerchenflo.schneaggchatv3mp.MAX_GROUPNAME_LENGTH
import org.lerchenflo.schneaggchatv3mp.MIN_GROUPNAME_LENGTH
import schneaggchatv3mp.composeapp.generated.resources.Res
import schneaggchatv3mp.composeapp.generated.resources.name_bad_start_or_end
import schneaggchatv3mp.composeapp.generated.resources.name_invalid_characters
import schneaggchatv3mp.composeapp.generated.resources.name_reserved
import schneaggchatv3mp.composeapp.generated.resources.name_too_long
import schneaggchatv3mp.composeapp.generated.resources.name_too_short
import schneaggchatv3mp.composeapp.generated.resources.password_part_digits_in_order
import schneaggchatv3mp.composeapp.generated.resources.password_part_easy_to_guess
import schneaggchatv3mp.composeapp.generated.resources.password_part_keyboard_row
import schneaggchatv3mp.composeapp.generated.resources.requirement_digit
import schneaggchatv3mp.composeapp.generated.resources.requirement_forbidden
import schneaggchatv3mp.composeapp.generated.resources.requirement_length
import schneaggchatv3mp.composeapp.generated.resources.requirement_lowercase
import schneaggchatv3mp.composeapp.generated.resources.requirement_special
import schneaggchatv3mp.composeapp.generated.resources.requirement_uppercase

fun isEmailValid(email: String): Boolean {
    // More comprehensive RFC 5322 compliant regex
    val emailRegex = "^[a-zA-Z0-9.!#\$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*\$"

    //println("Validating email: $email")

    // Additional checks beyond regex
    if (email.isEmpty()) {
        //println("Email validation failed: Email is empty")
        return false
    }

    if (email.length > 254) {
        //println("Email validation failed: Email exceeds maximum length of 254 characters")
        return false
    }

    // Check for exactly one @ symbol
    val atCount = email.count { it == '@' }
    if (atCount != 1) {
        //println("Email validation failed: Email must contain exactly one @ symbol (found $atCount)")
        return false
    }

    // Split into local and domain parts
    val parts = email.split('@')
    val localPart = parts[0]
    val domainPart = parts[1]

    // Check local part length (max 64 chars per RFC)
    if (localPart.isEmpty()) {
        //println("Email validation failed: Local part (before @) is empty")
        return false
    }

    if (localPart.length > 64) {
        //println("Email validation failed: Local part exceeds maximum length of 64 characters")
        return false
    }

    // Check domain part
    if (domainPart.isEmpty()) {
        //println("Email validation failed: Domain part (after @) is empty")
        return false
    }

    // Check domain part has at least one dot
    if (!domainPart.contains('.')) {
        //println("Email validation failed: Domain part must contain at least one dot")
        return false
    }

    // Check domain part segments
    val domainSegments = domainPart.split('.')
    for (segment in domainSegments) {
        if (segment.isEmpty()) {
            //println("Email validation failed: Domain contains empty segment")
            return false
        }
        if (segment.length > 63) {
            //println("Email validation failed: Domain segment '$segment' exceeds maximum length of 63 characters")
            return false
        }
    }

    // Final regex check
    if (!email.matches(emailRegex.toRegex())) {
        //println("Email validation failed: Email format doesn't match RFC 5322 standard")
        return false
    }

    //println("Email validation passed: $email")
    return true
}

/**
 * Validates a phone number, loosely.
 * - Blank is allowed (used to clear the stored number)
 * - Allows digits, spaces, +, -, /, (, ), .
 * - At most one leading +
 * - Stripped of separators, must be 6-20 digits
 */
private val phoneAllowedCharsRegex = "^\\+?[0-9 \\-/().]*$".toRegex()
fun isPhoneNumberValid(phoneNumber: String): Boolean {
    if (phoneNumber.isBlank()) return true

    if (phoneNumber.length > 25) return false
    if (!phoneAllowedCharsRegex.matches(phoneNumber)) return false

    val digitsOnly = phoneNumber.filter { it.isDigit() }
    return digitsOnly.length in 6..20
}

/** One rule a new password must meet, see [checkPasswordRequirements]. */
enum class PasswordRequirement {
    LENGTH,
    DIGIT,
    SPECIAL,
    UPPERCASE,
    LOWERCASE,
    NO_EASY_PARTS,
}

/**
 * Every password rule and whether [password] meets it, in display order. An empty password meets none.
 * Keywords: password, rules, requirements, check, strength, signup
 */
fun checkPasswordRequirements(password: String): Map<PasswordRequirement, Boolean> =
    PasswordRequirement.entries.associateWith { requirement ->
        when (requirement) {
            PasswordRequirement.LENGTH -> password.length >= 8
            PasswordRequirement.DIGIT -> password.any { it.isDigit() }
            PasswordRequirement.SPECIAL -> password.any { !it.isLetterOrDigit() }
            PasswordRequirement.UPPERCASE -> password.any { it.isUpperCase() }
            PasswordRequirement.LOWERCASE -> password.any { it.isLowerCase() }
            PasswordRequirement.NO_EASY_PARTS -> password.isNotEmpty() && findForbiddenPasswordParts(password).isEmpty()
        }
    }

/**
 * The text shown for a password rule.
 * Keywords: password, rule, requirement, text, label
 */
fun PasswordRequirement.toStringResource(): StringResource = when (this) {
    PasswordRequirement.LENGTH -> Res.string.requirement_length
    PasswordRequirement.DIGIT -> Res.string.requirement_digit
    PasswordRequirement.SPECIAL -> Res.string.requirement_special
    PasswordRequirement.UPPERCASE -> Res.string.requirement_uppercase
    PasswordRequirement.LOWERCASE -> Res.string.requirement_lowercase
    PasswordRequirement.NO_EASY_PARTS -> Res.string.requirement_forbidden
}

/** Why a part of a password is easy to guess, with the [patterns] it looks for (app-side only, the server doesn't check them). See [findForbiddenPasswordParts]. */
enum class ForbiddenPasswordRule(val patterns: List<String>) {
    DIGITS_IN_ORDER(
        listOf(
            "123", "234", "345", "456", "567", "678", "789", "890",
            "987", "876", "765", "654", "543", "432", "321", "210",
        )
    ),
    KEYBOARD_ROW(listOf("qwerty", "asdfgh", "zxcvbn")),
    EASY_TO_GUESS(
        listOf(
            "geheim", "test", "password", "letmein", "admin", "welcome",
            "111111", "abc123", "passwort", "fortnite",
        )
    ),
}

/** The [range] of a password that is easy to guess and the [rule] it breaks. Found by [findForbiddenPasswordParts]. */
data class ForbiddenPasswordPart(val range: IntRange, val rule: ForbiddenPasswordRule)

/**
 * All easy to guess parts of [password] in the order they stand in it. Overlapping ones of the same rule are one part ("12345", not "123", "234" and "345").
 * Keywords: password, forbidden, easy, guess, pattern, parts, weak
 */
fun findForbiddenPasswordParts(password: String): List<ForbiddenPasswordPart> {
    val found = ForbiddenPasswordRule.entries.flatMap { rule -> rangesOf(rule, password).map { range -> ForbiddenPasswordPart(range, rule) } }
    return found
        .filterNot { (range) -> found.any { (other) -> other != range && range.first >= other.first && range.last <= other.last } }
        .sortedBy { it.range.first }
}

/**
 * Where the patterns of [rule] stand in [password], ignoring upper and lower case. Overlapping places are joined to one.
 * Keywords: password, pattern, ranges, overlap, merge, find
 */
private fun rangesOf(rule: ForbiddenPasswordRule, password: String): List<IntRange> =
    rule.patterns
        .flatMap { pattern -> password.indices.filter { password.startsWith(pattern, it, ignoreCase = true) }.map { it until it + pattern.length } }
        .sortedBy { it.first }
        .fold(emptyList()) { joined, next ->
            val last = joined.lastOrNull()
            if (last == null || next.first > last.last) joined + listOf(next)
            else joined.dropLast(1) + listOf(last.first..maxOf(last.last, next.last))
        }

/**
 * One text for each [ForbiddenPasswordRule] that [password] breaks. It never names the part itself, so nobody can read a hidden password there. Empty when there is none.
 * Keywords: password, forbidden, message, error, text, easy, guess
 */
suspend fun getForbiddenPasswordMessages(password: String): List<String> =
    findForbiddenPasswordParts(password).map { it.rule }.distinct().map { rule -> getString(rule.toStringResource()) }

/**
 * The text shown when a password breaks this rule.
 * Keywords: password, forbidden, rule, text, label
 */
private fun ForbiddenPasswordRule.toStringResource(): StringResource = when (this) {
    ForbiddenPasswordRule.DIGITS_IN_ORDER -> Res.string.password_part_digits_in_order
    ForbiddenPasswordRule.KEYBOARD_ROW -> Res.string.password_part_keyboard_row
    ForbiddenPasswordRule.EASY_TO_GUESS -> Res.string.password_part_easy_to_guess
}

/**
 * The texts of all rules [password] breaks. Easy to guess parts count as one rule, see [getForbiddenPasswordMessages] for which ones.
 * Keywords: password, missing, requirements, rules, error, text
 */
suspend fun getMissingPasswordRequirements(password: String): List<String> =
    checkPasswordRequirements(password)
        .filterValues { met -> !met }
        .keys
        .map { getString(it.toStringResource()) }

/** Why a user or group name is refused, see [validateName] and [validateUsername]. */
enum class NameError {
    TOO_SHORT,
    TOO_LONG,
    BAD_START_OR_END,
    INVALID_CHARACTERS,
    RESERVED,
}

// Same list as the server's ValidationUtils (schneaggchatv3server), compared in lowercase.
private val RESERVED_NAMES = setOf(
    "admin", "administrator", "root", "system", "api",
    "www", "mail", "ftp", "localhost", "test", "demo"
)

private val NAME_SYMBOLS = setOf('_', '-', '.', ' ')

/**
 * Null when [name] can be used as a group name. Mirrors the server's
 * ValidationUtils.validateUsername (schneaggchatv3server), which checks group names and
 * usernames; keep both in sync. The length limits are the group name ones, which the server
 * uses for usernames as well.
 */
fun validateName(name: String): NameError? = when {
    name.length < MIN_GROUPNAME_LENGTH -> NameError.TOO_SHORT
    name.length > MAX_GROUPNAME_LENGTH -> NameError.TOO_LONG
    !name.first().isLetterOrDigit() || !name.last().isLetterOrDigit() -> NameError.BAD_START_OR_END
    !name.all { it.isLetterOrDigit() || it in NAME_SYMBOLS } -> NameError.INVALID_CHARACTERS
    name.lowercase() in RESERVED_NAMES -> NameError.RESERVED
    else -> null
}

private const val FORK_NAME_SUFFIX = " Fork"

/**
 * The suggested name for a fork of the group [parentName], always valid for [validateName]: characters
 * that are not allowed are dropped (event groups carry the full event title) and a long name is cut.
 */
fun forkGroupName(parentName: String): String {
    val cleanedName = parentName
        .filter { it.isLetterOrDigit() || it in NAME_SYMBOLS }
        .replace(Regex(" +"), " ")
        .dropWhile { !it.isLetterOrDigit() }
    return (cleanedName.take(MAX_GROUPNAME_LENGTH - FORK_NAME_SUFFIX.length).trimEnd() + FORK_NAME_SUFFIX).trimStart()
}

/**
 * Null when [name] can be used as a username: the [validateName] rules, and no "admin" anywhere
 * (any case). The server has this extra rule for usernames only (2026-11-18).
 */
fun validateUsername(name: String): NameError? =
    validateName(name) ?: NameError.RESERVED.takeIf { "admin" in name.lowercase() }

/** The text shown under a user or group name field for this error. */
fun NameError.toStringResource(): StringResource = when (this) {
    NameError.TOO_SHORT -> Res.string.name_too_short
    NameError.TOO_LONG -> Res.string.name_too_long
    NameError.BAD_START_OR_END -> Res.string.name_bad_start_or_end
    NameError.INVALID_CHARACTERS -> Res.string.name_invalid_characters
    NameError.RESERVED -> Res.string.name_reserved
}
