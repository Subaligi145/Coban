package com.coban.app.domain.model

/**
 * "Zihin Haritası" ikinci görünümünde bir [ThoughtCategory]'nin kapladığı alanı temsil eder.
 * Alan büyüklüğü iki kaynaktan besleniyor: kategori gerçekten ne kadar seçildiyse zamanla
 * organik büyüyen [selectionCount], ve kullanıcının o alanı tutup büyütmeye/küçültmeye
 * çalıştığında kaydedilen [manualShareOverride]. İkinci bir dokunuşla taşınan alanların son
 * konumu [positionX]/[positionY] içinde (0f-1f arası, otlak alanına göre normalize) saklanır.
 */
data class MindMapRegion(
    val category: ThoughtCategory,
    val selectionCount: Int = 0,
    val manualShareOverride: Float? = null,
    val positionX: Float? = null,
    val positionY: Float? = null
) {
    /** Organik büyüme: her gerçek seçim/karşılaşma payı biraz artırır, elle ayar varsa o esas alınır. */
    val effectiveShare: Float
        get() {
            val organic = category.researchBaseline + selectionCount * GROWTH_PER_SELECTION
            return (manualShareOverride ?: organic).coerceIn(MIN_SHARE, MAX_SHARE)
        }

    companion object {
        private const val GROWTH_PER_SELECTION = 0.01f
        const val MANUAL_STEP = 0.02f
        const val MIN_SHARE = 0.02f
        const val MAX_SHARE = 0.35f
    }
}
