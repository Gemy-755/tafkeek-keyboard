package com.tafkeek.keyboard.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionRepositoryTest {

    @Test
    fun answersIslamicHistoryScienceAndRiddlesRegardlessOfPhrasing() {
        val q1 = QuestionRepository.solve("كم عدد سور القران الكريم؟").firstOrNull()
        assertEquals("114 سورة", q1?.entry?.answer)

        val q1Alt = QuestionRepository.solve("كام سوره في القران").firstOrNull()
        assertEquals("114 سورة", q1Alt?.entry?.answer)

        val q2 = QuestionRepository.solve("مين اول الخلفاء الراشدين").firstOrNull()
        assertEquals("أبو بكر الصديق", q2?.entry?.answer)

        val q3 = QuestionRepository.solve("ما هو الكوكب الاحمر؟").firstOrNull()
        assertEquals("المريخ", q3?.entry?.answer)

        val q4 = QuestionRepository.solve("ايه هي عمله اليابان").firstOrNull()
        assertEquals("الين الياباني", q4?.entry?.answer)

        val q5 = QuestionRepository.solve("الرمز الكيميائي للذهب ايه").firstOrNull()
        assertEquals("Au", q5?.entry?.answer)

        val q6 = QuestionRepository.solve("اللي كلما اخدت منه كبر؟").firstOrNull()
        assertEquals("الحفرة", q6?.entry?.answer)

        val q7 = QuestionRepository.solve("من اسس علم الجبر").firstOrNull()
        assertEquals("محمد بن موسى الخوارزمي", q7?.entry?.answer)

        // Exact cases reported by user
        val popResults = QuestionRepository.solve("ما هي اكبر دوله في العالم من حيث السكان")
        assertEquals("الهند", popResults.firstOrNull()?.entry?.answer)
        assertTrue(popResults.any { it.entry.answer == "الصين" })
        assertTrue(popResults.none { it.entry.answer == "روسيا" })

        val area = QuestionRepository.solve("ما هي اكبر دوله في العالم من حيث المساحه").firstOrNull()
        assertEquals("روسيا", area?.entry?.answer)

        val seedorf = QuestionRepository.solve("من اللاعب الحاصل على دوري ابطال اوروبا مع 3 انديه مختلفه")
        assertEquals("كلارنس سيدورف", seedorf.firstOrNull()?.entry?.answer)
        assertTrue(seedorf.none { it.entry.answer == "ريال مدريد" })

        // Landmark location vs property disambiguation & specific-year award vs overall leader
        assertEquals("باريس (فرنسا)", QuestionRepository.solve("اين يوجد برج ايفل").firstOrNull()?.entry?.answer)
        assertTrue(QuestionRepository.solve("ما هو ارتفاع برج ايفيل").isEmpty())
        assertEquals("ليونيل ميسي (8 مرات)", QuestionRepository.solve("من اللاعب الاكثر تتويجا بالكرة الذهبية").firstOrNull()?.entry?.answer)
        assertTrue(QuestionRepository.solve("من الفائز بالكره الذهبيه 1996").isEmpty())
        assertTrue(QuestionRepository.solve("من الفائز بالكره الذهبيبه 1996").isEmpty())

        // Unrelated unknown question must return empty instead of false guess (triggers online search)
        val unknown = QuestionRepository.solve("من اللاعب الذي سجل 99 هدفاً في القمر عام 2099")
        assertTrue(unknown.isEmpty())

        // Online search parser checks (Bing, DuckDuckGo Lite, Wikipedia)
        val sampleWikiJson = """
            {"query":{"pages":{"1":{"index":1,"title":"ويليام هارفي","extract":"ويليام هارفي طبيب إنجليزي وصف الدورة الدموية الكبرى."}}}}
        """.trimIndent()
        val parsed = OnlineQuestionSearch.parseWikipediaJson(sampleWikiJson, "من هو مكتشف الدورة الدموية الكبرى؟")
        assertEquals("ويليام هارفي", parsed.firstOrNull()?.answer)

        val eiffelWikiJson = """
            {"query":{"pages":{"1":{"index":1,"title":"برج إيفل","extract":"برج إيفل هو برج حديدي يقع في باريس، ويبلغ ارتفاعه 330 متراً شاملاً الهوائي، وتم بناؤه عام 1889 ليكون مدخلاً للمعرض الدولي."}}}}
        """.trimIndent()
        val eiffelWikiAns = OnlineQuestionSearch.parseWikipediaJson(eiffelWikiJson, "ما هو طول برج ايفيل")
        assertEquals("330 متراً", eiffelWikiAns.firstOrNull()?.answer)
        assertTrue(eiffelWikiAns.none { it.answer == "برج إيفل" })

        val eiffelBingHtml = """
            <ul>
              <li class="b_algo">
                <h2><a href="https://example.com">كم طول برج إيفل - موضوع</a></h2>
                <div class="b_caption"><p>يبلغ ارتفاع برج إيفل 324 متراً شاملاً الهوائيّ الموجود في الأعلى، ومن دون الهوائيّ يصل إلى 300 متر.</p></div>
              </li>
            </ul>
        """.trimIndent()
        val eiffelBing = OnlineQuestionSearch.parseBingHtml(eiffelBingHtml, "ما هو طول برج ايفيل")
        assertEquals("324 متراً", eiffelBing.firstOrNull()?.answer)
        assertTrue(eiffelBing.none { it.answer == "برج إيفل" })

        val suezBingHtml = """
            <ul>
              <li class="b_algo">
                <h2><a href="#">قناة السويس - ويكيبيديا</a></h2>
                <div class="b_caption"><p>يبلغ طول القناة 193.3 كم وتصل بين البحرين.</p></div>
              </li>
              <li class="b_algo">
                <h2><a href="#">تاريخ قناة السويس</a></h2>
                <div class="b_caption"><p>ومنذ افتتاحها في 17 نوفمبر 1869 مرت القناة بمراحل تاريخية.</p></div>
              </li>
            </ul>
        """.trimIndent()
        val suezBing = OnlineQuestionSearch.parseBingHtml(suezBingHtml, "متى تم افتتاح قناة السويس")
        assertEquals("17 نوفمبر 1869", suezBing.firstOrNull()?.answer)

        val edisonBingHtml = """
            <ul>
              <li class="b_algo">
                <h2><a href="#">توماس إديسون - ويكيبيديا</a></h2>
                <div class="b_caption"><p>توماس ألفا إديسون هو مخترع ورجل أعمال أمريكي اخترع المصباح الكهربائي العملي.</p></div>
              </li>
            </ul>
        """.trimIndent()
        val edisonBing = OnlineQuestionSearch.parseBingHtml(edisonBingHtml, "من هو مخترع المصباح الكهربائي")
        assertEquals("توماس إديسون", edisonBing.firstOrNull()?.answer)

        val ddgHtml = """
            <table>
              <tr><td><a class="result-link" href="#">كم عدد أسنان الإنسان - موضوع</a></td></tr>
              <tr><td class="result-snippet">يحتوي فم الإنسان البالغ على 32 سناً دائماً بما فيها أسنان العقل.</td></tr>
            </table>
        """.trimIndent()
        val ddgAns = OnlineQuestionSearch.parseDuckDuckGoLiteHtml(ddgHtml, "كم عدد اسنان الانسان البالغ")
        assertEquals("32 سناً", ddgAns.firstOrNull()?.answer)

        // Spam / forum nav noise & sidebar location fragments must be rejected cleanly
        val noisyBingHtml = """
            <div class="df_c">باريس</div>
            <ul>
              <li class="b_algo">
                <h2><a href="#">Lowyat Forum</a></h2>
                <div class="b_caption"><p>NET -&gt; Kopitiam Bump Topic Add Reply RSS Feed ‹ Page 1 of 3 Bottom Outline</p></div>
              </li>
              <li class="b_algo">
                <h2><a href="#">كم يبلغ ارتفاع برج إيفل؟ - موضوع سؤال وجواب</a></h2>
                <div class="b_caption"><p>يبلغ ارتفاع برج إيفل 324 م مع الهوائي في الأعلى.</p></div>
              </li>
            </ul>
        """.trimIndent()
        val cleanHeight = OnlineQuestionSearch.parseBingHtml(noisyBingHtml, "ما هو ارتفاع برج ايفيل؟")
        assertEquals("324 م", cleanHeight.firstOrNull()?.answer)
        assertTrue(cleanHeight.none { it.answer.contains("Kopitiam") || it.answer == "باريس" })

        val ballon1996WikiJson = """
            {"query":{"pages":{"1":{"index":1,"title":"جائزة الكرة الذهبية 1996","extract":"جائزة الكرة الذهبية 1996، جائزة سنوية تُعطى لأفضل لاعب كرة القدم في العالم من طرف مجلة فرانس فوتبول الفرنسية، وفاز بالجائزة في 1996 اللاعب الألماني ماتياس زامر لاعب بوروسيا دورتموند."}}}}
        """.trimIndent()
        val ballonAns = OnlineQuestionSearch.parseWikipediaJson(ballon1996WikiJson, "من الفائز بالكره الذهبيبه 1996")
        assertEquals("ماتياس زامر", ballonAns.firstOrNull()?.answer)
    }

    @Test
    fun dynamicallyResolvesAnyCountryCapitalFlagsAndMathQuestions() {
        val cap = QuestionRepository.solve("ما هي عاصمة كازاخستان؟").firstOrNull()
        assertEquals("أستانا", cap?.entry?.answer)

        val capAlt = QuestionRepository.solve("برمودا عاصمتها ايه").firstOrNull()
        assertEquals("هاميلتون", capAlt?.entry?.answer)

        val math = QuestionRepository.solve("25 * 4").firstOrNull()
        assertEquals("100", math?.entry?.answer)

        val emojiWrapped = QuestionRepository.solve("🤔 كم عدد سور القرآن؟").firstOrNull()
        assertEquals("114 سورة", emojiWrapped?.entry?.answer)

        assertEquals("أبو بكر الصديق", QuestionRepository.formatAnswer("أبو بكر الصديق", split = false))
        assertEquals("أ ب و ب ك ر ا ل ص د ي ق", QuestionRepository.formatAnswer("أبو بكر الصديق", split = true))
        assertEquals("الفهد", QuestionRepository.formatAnswer("الفهد (الشيتا)", split = false))
        assertEquals("ا ل ف ه د", QuestionRepository.formatAnswer("الفهد (الشيتا)", split = true))

        assertTrue(QuestionRepository.allQuestions.size >= 180)
    }
}
