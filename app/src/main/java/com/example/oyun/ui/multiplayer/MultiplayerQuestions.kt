package com.example.oyun.ui.multiplayer

import com.example.oyun.data.MultiplayerQuestion
import java.util.Random

/**
 * Multiplayer oyun soruları ve tohum (seed) tabanlı senkronizasyon motoru
 */
object MultiplayerQuestions {

    /**
     * Zengin şehir temalı varsayılan soru havuzu (30 adet özgün şehir sorusu)
     */
    val questionSet = listOf(
        MultiplayerQuestion(
            "Türkiye'nin başkenti neresidir?",
            listOf("İstanbul", "Ankara", "İzmir", "Bursa"),
            1
        ),
        MultiplayerQuestion(
            "Boğaz Köprüsü hangi şehrimizdedir?",
            listOf("İzmir", "İstanbul", "Çanakkale", "Mersin"),
            1
        ),
        MultiplayerQuestion(
            "Anıtkabir hangi şehrimizdedir?",
            listOf("Ankara", "Konya", "Sivas", "Erzurum"),
            0
        ),
        MultiplayerQuestion(
            "Efes Antik Kenti hangi ilimiz sınırları içerisindedir?",
            listOf("Aydın", "Muğla", "İzmir", "Antalya"),
            2
        ),
        MultiplayerQuestion(
            "Güneşin doğuşunun ve batışının en güzel izlendiği Nemrut Dağı hangi ilimizdedir?",
            listOf("Malatya", "Adıyaman", "Şanlıurfa", "Diyarbakır"),
            1
        ),
        MultiplayerQuestion(
            "Mevlana Müzesi hangi şehrimizdedir?",
            listOf("Konya", "Kayseri", "Nevşehir", "Karaman"),
            0
        ),
        MultiplayerQuestion(
            "Beyaz travertenleri ile dünyaca ünlü Pamukkale hangi ilimizdedir?",
            listOf("Afyonkarahisar", "Uşak", "Denizli", "Burdur"),
            2
        ),
        MultiplayerQuestion(
            "Tarihi Sümela Manastırı hangi ilimizdedir?",
            listOf("Rize", "Trabzon", "Artvin", "Giresun"),
            1
        ),
        MultiplayerQuestion(
            "İshak Paşa Sarayı hangi ilimizdedir?",
            listOf("Kars", "Ağrı", "Van", "Iğdır"),
            1
        ),
        MultiplayerQuestion(
            "Peri bacaları ile ünlü Kapadokya bölgesi hangi ilimizin merkezindedir?",
            listOf("Aksaray", "Niğde", "Kırşehir", "Nevşehir"),
            3
        ),
        MultiplayerQuestion(
            "Çifte Minareli Medrese hangi ilimizdedir?",
            listOf("Erzurum", "Sivas", "Tokat", "Erzincan"),
            0
        ),
        MultiplayerQuestion(
            "Tarihi konaklarıyla ünlü Safranbolu ilçesi hangi ilimize bağlıdır?",
            listOf("Kastamonu", "Karabük", "Bolu", "Bartın"),
            1
        ),
        MultiplayerQuestion(
            "Düden ve Manavgat Şelaleleri hangi ilimizdedir?",
            listOf("Muğla", "Antalya", "Mersin", "Adana"),
            1
        ),
        MultiplayerQuestion(
            "Truva (Troya) Antik Kenti hangi ilimizdedir?",
            listOf("Çanakkale", "Balıkesir", "Edirne", "Tekirdağ"),
            0
        ),
        MultiplayerQuestion(
            "Ulu Cami ve Yeşil Türbe hangi şehrimizin simgelerindendir?",
            listOf("Bursa", "Edirne", "Konya", "Kütahya"),
            0
        ),
        MultiplayerQuestion(
            "Zeugma Mozaik Müzesi hangi ilimizdedir?",
            listOf("Şanlıurfa", "Gaziantep", "Hatay", "Kahramanmaraş"),
            1
        ),
        MultiplayerQuestion(
            "Tarihi Balıklıgöl hangi ilimizdedir?",
            listOf("Mardin", "Diyarbakır", "Şanlıurfa", "Batman"),
            2
        ),
        MultiplayerQuestion(
            "Mimar Sinan'ın 'Ustalık Eserim' dediği Selimiye Camii hangi ilimizdedir?",
            listOf("İstanbul", "Edirne", "Tekirdağ", "Kırklareli"),
            1
        ),
        MultiplayerQuestion(
            "Kızkalesi deniz kalesi hangi ilimiz sınırları içerisindedir?",
            listOf("Antalya", "Mersin", "Adana", "Hatay"),
            1
        ),
        MultiplayerQuestion(
            "Tarihi Saat Kulesi hangi ilimizin Konak Meydanı'nda yer alır?",
            listOf("İzmir", "Bursa", "Çanakkale", "Antalya"),
            0
        ),
        MultiplayerQuestion(
            "Tarihi Taşköprü hangi ilimizde Seyhan Nehri üzerindedir?",
            listOf("Gaziantep", "Adana", "Hatay", "Osmaniye"),
            1
        ),
        MultiplayerQuestion(
            "Göbeklitepe Arkeolojik Alanı hangi ilimiz sınırları içerisindedir?",
            listOf("Mardin", "Şanlıurfa", "Adıyaman", "Gaziantep"),
            1
        ),
        MultiplayerQuestion(
            "Palandöken Kayak Merkezi hangi ilimizdedir?",
            listOf("Kars", "Erzurum", "Bolu", "Kayseri"),
            1
        ),
        MultiplayerQuestion(
            "Uzungöl turizm merkezi hangi ilimizdedir?",
            listOf("Rize", "Trabzon", "Artvin", "Giresun"),
            1
        ),
        MultiplayerQuestion(
            "Uludağ Milli Parkı ve Kayak Merkezi hangi ilimizdedir?",
            listOf("Bursa", "Kocaeli", "Yalova", "Bolu"),
            0
        ),
        MultiplayerQuestion(
            "Cennet ve Cehennem Obrukları hangi ilimizdedir?",
            listOf("Mersin", "Antalya", "Konya", "Karaman"),
            0
        ),
        MultiplayerQuestion(
            "Yedigöller Milli Parkı hangi ilimiz sınırları içerisindedir?",
            listOf("Bolu", "Düzce", "Zonguldak", "Karabük"),
            0
        ),
        MultiplayerQuestion(
            "Dünyaca ünlü Aspendos Antik Tiyatrosu hangi ilimizdedir?",
            listOf("İzmir", "Aydın", "Antalya", "Muğla"),
            2
        ),
        MultiplayerQuestion(
            "Kral Kaya Mezarları ile ünlü tarihi şehrimiz hangisidir?",
            listOf("Amasya", "Tokat", "Çorum", "Sinop"),
            0
        ),
        MultiplayerQuestion(
            "Eiffel Kulesi hangi dünya başkentindedir?",
            listOf("Londra", "Paris", "Roma", "Berlin"),
            1
        )
    )

    /**
     * Oda tohumuna (questionSeed) göre hem soru havuzunun sırasını
     * hem de her sorunun şıklarını iki oyuncuda da birebir aynı olacak şekilde
     * deterministik olarak karıştırır ve 'count' adet soru döner.
     */
    fun getQuestionsForGame(
        seed: Long,
        count: Int = 10,
        sourceQuestions: List<MultiplayerQuestion>? = null
    ): List<MultiplayerQuestion> {
        val random = Random(seed)
        val pool = if (!sourceQuestions.isNullOrEmpty()) {
            sourceQuestions
        } else {
            questionSet
        }

        // 1. Soru havuzunu deterministik olarak karıştır ve ilk 'count' adedini seç
        val selectedQuestions = pool.shuffled(random).take(count)

        // 2. Her sorunun kendi şıklarını da tohum ile deterministik olarak karıştır
        return selectedQuestions.map { it.shuffled(random) }
    }
}
