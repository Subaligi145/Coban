package com.coban.app.domain.model

/**
 * Bir insanın günlük "sabit" (tekrar eden) düşüncelerinin kabaca hangi başlıklara
 * dağıldığını temsil eder. [researchBaseline] değerleri, mümkün olduğunca Zhang, Fang ve
 * Tasoff'un "What Do People Think About?" adlı çalışmasına (SSRN ön-baskı; 258 kişi,
 * deneyim örneklemesiyle toplanan 23.113 anlık düşünce) dayanır. O çalışma 12 kategori
 * kullanmış ama yalnızca birkaçının yüzdesini raporlamış; oradan alınmayan başlıklar
 * (📱 telefon/sosyal medya, 🧾 ev işi/para, 🌀 gelecek kaygısı, 💭 diğer) için makul birer
 * tahmin kullanılmıştır. Toplamları 1.0 eder.
 */
enum class ThoughtCategory(
    val id: String,
    val displayName: String,
    val emoji: String,
    val researchBaseline: Float,
    val isResearchBacked: Boolean
) {
    BODY_SENSES("body_senses", "Beden ve Duyular", "🌡️", 0.20f, isResearchBacked = true),
    WORK("work", "İş ve Görevler", "💼", 0.17f, isResearchBacked = true),
    FOOD("food", "Yemek ve İçecek", "🍽️", 0.14f, isResearchBacked = true),
    RELATIONSHIPS("relationships", "İlişkiler", "❤️", 0.10f, isResearchBacked = true),
    LEISURE("leisure", "Hobi ve Eğlence", "🎮", 0.10f, isResearchBacked = true),
    PHONE_SOCIAL("phone_social", "Telefon ve Sosyal Medya", "📱", 0.12f, isResearchBacked = false),
    CHORES_MONEY("chores_money", "Ev İşi ve Para", "🧾", 0.08f, isResearchBacked = false),
    FUTURE_WORRY("future_worry", "Gelecek ve Kaygı", "🌀", 0.06f, isResearchBacked = false),
    OTHER("other", "Diğer", "💭", 0.03f, isResearchBacked = false);

    companion object {
        fun fromId(id: String): ThoughtCategory = entries.find { it.id == id } ?: OTHER
    }
}
