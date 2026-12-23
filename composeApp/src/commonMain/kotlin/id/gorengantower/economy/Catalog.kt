package id.gorengantower.economy

import org.jetbrains.compose.resources.StringResource
import id.gorengantower.resources.Res
import id.gorengantower.resources.*

enum class Texture { DOTS, STREAKS, SPECKLES, SMOOTH, BUBBLES, STRIPES }

/** A gorengan look. Colors are ARGB longs so the model stays free of UI types. */
data class Skin(
    val id: String,
    val name: StringResource,
    val price: Int,
    val body: Long,
    val crust: Long,
    val detail: Long,
    val texture: Texture,
)

/** A plate together with its table/background. */
data class Plate(
    val id: String,
    val name: StringResource,
    val price: Int,
    val plate: Long,
    val plateRim: Long,
    val skyTop: Long,
    val skyBottom: Long,
    val table: Long,
)

object Catalog {
    val skins = listOf(
        Skin("tempe", Res.string.skin_tempe, 0, 0xFFE9C46AL, 0xFFB5822EL, 0xFFF6E7B8L, Texture.DOTS),
        Skin("tahu", Res.string.skin_tahu, 50, 0xFFF2B45AL, 0xFFC27A2CL, 0xFFFFE2A8L, Texture.SMOOTH),
        Skin("bakwan", Res.string.skin_bakwan, 150, 0xFFD9A03FL, 0xFF9C6420L, 0xFF7FA34AL, Texture.STREAKS),
        Skin("pisang", Res.string.skin_pisang, 300, 0xFFF0A93BL, 0xFFB86B1EL, 0xFFFFD27AL, Texture.STRIPES),
        Skin("cireng", Res.string.skin_cireng, 500, 0xFFF5DEB0L, 0xFFD2A56AL, 0xFFFFF4DCL, Texture.BUBBLES),
        Skin("risol", Res.string.skin_risol, 800, 0xFFE3A54FL, 0xFFA8692AL, 0xFFF3C98BL, Texture.SPECKLES),
    )

    val plates = listOf(
        Plate("piring", Res.string.plate_piring, 0, 0xFFFBF7F0L, 0xFFD9CFC0L, 0xFFFFE8C7L, 0xFFFFC98BL, 0xFF8B5A3CL),
        Plate("daun", Res.string.plate_daun, 200, 0xFF4E9A45L, 0xFF2F6B2AL, 0xFFE6F2D5L, 0xFFB9DB9AL, 0xFF6B4A2FL),
        Plate("rotan", Res.string.plate_rotan, 400, 0xFFD8B27AL, 0xFFA77E46L, 0xFFFFE1D0L, 0xFFF4A98CL, 0xFF5C3A28L),
        Plate("seng", Res.string.plate_seng, 700, 0xFFF4F6F8L, 0xFF2E6DB4L, 0xFFD7E9F7L, 0xFF9CC5EBL, 0xFF3E4A5CL),
    )

    fun skin(id: String) = skins.firstOrNull { it.id == id } ?: skins.first()
    fun plate(id: String) = plates.firstOrNull { it.id == id } ?: plates.first()
}
