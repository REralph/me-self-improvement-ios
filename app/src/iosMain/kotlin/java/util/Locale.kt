package java.util

/** A language and country. The app itself is in English, so this only has to be named, not looked anything up in. */
class Locale(val language: String, val country: String = "") {
    override fun equals(other: Any?): Boolean = other is Locale && language == other.language && country == other.country
    override fun hashCode(): Int = language.hashCode() * 31 + country.hashCode()
    override fun toString(): String = if (country.isEmpty()) language else "${language}_$country"

    companion object {
        val ROOT: Locale = Locale("")
        val ENGLISH: Locale = Locale("en")
        val UK: Locale = Locale("en", "GB")
        val US: Locale = Locale("en", "US")
        fun getDefault(): Locale = UK
    }
}
