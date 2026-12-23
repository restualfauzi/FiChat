package com.visentastudio.fichat.ui.localization

fun survivalGuidesFor(languageCode: String): List<SurvivalGuideEntry> {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> listOf(
            SurvivalGuideEntry(
                title = "Hipotermia",
                tag = "P3K",
                steps = listOf(
                    "Pindahkan korban ke tempat kering dan terlindung dari angin.",
                    "Lepas pakaian basah, ganti dengan lapisan kering & selimut darurat.",
                    "Hangatkan area dada, leher, dan ketiak secara perlahan (jangan gosok kulit keras).",
                    "Berikan minuman hangat manis jika korban sadar penuh."
                )
            ),
            SurvivalGuideEntry(
                title = "Luka & Pendarahan",
                tag = "P3K",
                steps = listOf(
                    "Tekan luka langsung memakai kain/kasa bersih selama 5–10 menit.",
                    "Angkat area luka lebih tinggi dari posisi jantung bila memungkinkan.",
                    "Jika darah menembus kain, tambahkan kain baru di atasnya tanpa melepas lapisan pertama.",
                    "Bersihkan luka ringan dengan air mengalir bersih sebelum dibalut."
                )
            ),
            SurvivalGuideEntry(
                title = "Gigitan Ular / Serangga",
                tag = "P3K",
                steps = listOf(
                    "Tenangkan korban dan minimalkan gerakan pada anggota tubuh yang tergigit.",
                    "Posisikan luka sejajar atau lebih rendah dari jantung.",
                    "Jangan menyedot racun, menyayat luka, atau mengikat tourniquet ketat.",
                    "Catat waktu gigitan dan segera cari evakuasi medis."
                )
            ),
            SurvivalGuideEntry(
                title = "Dehidrasi & Heatstroke",
                tag = "P3K",
                steps = listOf(
                    "Pindahkan korban ke tempat teduh dan longgarkan pakaian.",
                    "Kompres leher, ketiak, dan pangkal paha dengan kain lembap.",
                    "Berikan air sedikit demi sedikit jika korban sadar dan tidak muntah."
                )
            ),
            SurvivalGuideEntry(
                title = "Isyarat Darurat Internasional",
                tag = "SOS",
                steps = listOf(
                    "Pola 3x: 3 tiupan peluit, 3 kedipan senter, atau 3 kepulan asap.",
                    "Sandi Morse SOS: ••• ——— ••• (gunakan Alat Sandi Morse di FiChat).",
                    "Tunggu jeda 1 menit lalu ulangi secara konsisten."
                )
            ),
            SurvivalGuideEntry(
                title = "Hemat Baterai Nol Sinyal",
                tag = "SURVIVAL",
                steps = listOf(
                    "Aktifkan Mode Pesawat, lalu nyalakan kembali Bluetooth saja untuk Mesh.",
                    "Turunkan kecerahan layar dan tutup aplikasi latar yang tidak perlu.",
                    "Gunakan pesan teks pendek dibanding foto/suara agar baterai awet lebih lama."
                )
            )
        )
        "ms" -> listOf(
            SurvivalGuideEntry(
                title = "Hipotermia",
                tag = "PERTOLONGAN",
                steps = listOf(
                    "Pindahkan mangsa ke tempat kering dan terlindung daripada angin.",
                    "Tanggalkan pakaian basah dan gantikan dengan lapisan kering serta selimut kecemasan.",
                    "Panaskan bahagian dada, leher dan ketiak perlahan-lahan (jangan gosok kulit dengan kuat).",
                    "Berikan minuman suam manis jika mangsa sedar sepenuhnya."
                )
            ),
            SurvivalGuideEntry(
                title = "Luka & Pendarahan",
                tag = "PERTOLONGAN",
                steps = listOf(
                    "Tekan luka secara langsung dengan kain/kasa bersih selama 5–10 minit.",
                    "Angkat bahagian luka lebih tinggi daripada paras jantung jika boleh.",
                    "Jika darah menembusi kain, tambah kain baru di atasnya tanpa menanggalkan lapisan pertama.",
                    "Basuh luka ringan dengan air bersih mengalir sebelum dibalut."
                )
            ),
            SurvivalGuideEntry(
                title = "Gigitan Ular / Serangga",
                tag = "PERTOLONGAN",
                steps = listOf(
                    "Tenangkan mangsa dan kurangkan pergerakan anggota yang digigit.",
                    "Letakkan luka separas atau lebih rendah daripada jantung.",
                    "Jangan sedut bisa, toreh luka, atau ikat torniket terlalu ketat.",
                    "Catat masa gigitan dan dapatkan bantuan perubatan segera."
                )
            ),
            SurvivalGuideEntry(
                title = "Dehidrasi & Strok Haba",
                tag = "PERTOLONGAN",
                steps = listOf(
                    "Pindahkan mangsa ke tempat teduh dan longgarkan pakaian.",
                    "Tuam leher, ketiak dan pangkal paha dengan kain lembap.",
                    "Berikan air sedikit demi sedikit jika mangsa sedar dan tidak muntah."
                )
            ),
            SurvivalGuideEntry(
                title = "Isyarat Kecemasan Antarabangsa",
                tag = "SOS",
                steps = listOf(
                    "Corak 3x: 3 tiupan wisel, 3 kelipan lampu suluh, atau 3 kepulan asap.",
                    "Kod Morse SOS: ••• ——— ••• (guna Alat Kod Morse dalam FiChat).",
                    "Tunggu 1 minit kemudian ulangi secara konsisten."
                )
            ),
            SurvivalGuideEntry(
                title = "Jimat Bateri Tanpa Isyarat",
                tag = "IKHTIAR HIDUP",
                steps = listOf(
                    "Aktifkan Mod Pesawat, kemudian hidupkan semula Bluetooth sahaja untuk Mesh.",
                    "Kurangkan kecerahan skrin dan tutup aplikasi latar yang tidak perlu.",
                    "Gunakan mesej teks ringkas berbanding foto/suara untuk menjimatkan bateri."
                )
            )
        )
        "es" -> listOf(
            SurvivalGuideEntry(
                title = "Hipotermia",
                tag = "AUXILIOS",
                steps = listOf(
                    "Traslada a la persona a un lugar seco y protegido del viento.",
                    "Quita la ropa mojada y coloca capas secas y una manta térmica.",
                    "Calienta suavemente el pecho, cuello y axilas (no frotes la piel).",
                    "Ofrece bebidas tibias y dulces si está completamente consciente."
                )
            ),
            SurvivalGuideEntry(
                title = "Heridas y Hemorragias",
                tag = "AUXILIOS",
                steps = listOf(
                    "Presiona la herida directamente con tela o gasa limpia por 5–10 min.",
                    "Eleva la zona lesionada por encima del corazón si es posible.",
                    "Si la sangre traspasa, añade otra capa sin quitar la primera.",
                    "Lava heridas leves con agua limpia antes de vendar."
                )
            ),
            SurvivalGuideEntry(
                title = "Mordedura de Serpiente / Insecto",
                tag = "AUXILIOS",
                steps = listOf(
                    "Calma a la víctima y minimiza el movimiento del miembro afectado.",
                    "Mantén la herida al nivel o por debajo del corazón.",
                    "No succiones el veneno, no cortes la herida ni pongas torniquete apretado.",
                    "Anota la hora de la mordedura y busca evacuación médica."
                )
            ),
            SurvivalGuideEntry(
                title = "Deshidratación y Golpe de Calor",
                tag = "AUXILIOS",
                steps = listOf(
                    "Lleva a la persona a la sombra y afloja su ropa.",
                    "Aplica paños húmedos en cuello, axilas e ingles.",
                    "Da agua en sorbos pequeños si está consciente y no vomita."
                )
            ),
            SurvivalGuideEntry(
                title = "Señales de Auxilio Internacionales",
                tag = "SOS",
                steps = listOf(
                    "Patrón de 3: 3 silbidos, 3 destellos de linterna o 3 señales de humo.",
                    "Código Morse SOS: ••• ——— ••• (usa la Herramienta Morse en FiChat).",
                    "Espera 1 minuto y repite de forma constante."
                )
            ),
            SurvivalGuideEntry(
                title = "Ahorro de Batería Sin Señal",
                tag = "SUPERVIVENCIA",
                steps = listOf(
                    "Activa el Modo Avión y luego enciende solo Bluetooth para Mesh.",
                    "Baja el brillo de pantalla y cierra apps en segundo plano.",
                    "Prefiere textos cortos en lugar de fotos o audio para durar más."
                )
            )
        )
        "pt" -> listOf(
            SurvivalGuideEntry(
                title = "Hipotermia",
                tag = "PRIMEIROS SOC.",
                steps = listOf(
                    "Leve a vítima para um local seco e protegido do vento.",
                    "Retire roupas molhadas e use camadas secas e manta térmica.",
                    "Aqueça suavemente peito, pescoço e axilas (não esfregue a pele).",
                    "Ofereça bebidas mornas e doces se estiver totalmente consciente."
                )
            ),
            SurvivalGuideEntry(
                title = "Cortes e Hemorragias",
                tag = "PRIMEIROS SOC.",
                steps = listOf(
                    "Pressione diretamente com pano ou gaze limpa por 5–10 minutos.",
                    "Eleve o membro ferido acima do nível do coração se possível.",
                    "Se o sangue atravessar, adicione outro pano sem remover o primeiro.",
                    "Lave ferimentos leves com água limpa antes de cobrir."
                )
            ),
            SurvivalGuideEntry(
                title = "Picada de Cobra / Inseto",
                tag = "PRIMEIROS SOC.",
                steps = listOf(
                    "Acalme a vítima e evite mover o membro atingido.",
                    "Mantenha a ferida no nível ou abaixo do coração.",
                    "Não sugue o veneno, não corte nem aplique torniquete apertado.",
                    "Anote o horário da picada e procure resgate médico."
                )
            ),
            SurvivalGuideEntry(
                title = "Desidratação e Insolação",
                tag = "PRIMEIROS SOC.",
                steps = listOf(
                    "Leve a pessoa para a sombra e afrouxe as roupas.",
                    "Aplique panos úmidos no pescoço, axilas e virilha.",
                    "Dê água aos poucos se estiver consciente e sem vômitos."
                )
            ),
            SurvivalGuideEntry(
                title = "Sinais de Socorro Internacionais",
                tag = "SOS",
                steps = listOf(
                    "Padrão de 3: 3 apitos, 3 flashes de lanterna ou 3 sinais de fumaça.",
                    "Código Morse SOS: ••• ——— ••• (use a ferramenta Morse do FiChat).",
                    "Aguarde 1 minuto e repita continuamente."
                )
            ),
            SurvivalGuideEntry(
                title = "Economia de Bateria Sem Sinal",
                tag = "SOBREVIVÊNCIA",
                steps = listOf(
                    "Ative o Modo Avião e ligue apenas o Bluetooth para o Mesh.",
                    "Reduza o brilho da tela e feche apps em segundo plano.",
                    "Envie textos curtos em vez de fotos ou áudio para poupar carga."
                )
            )
        )
        "fr" -> listOf(
            SurvivalGuideEntry(
                title = "Hypothermie",
                tag = "SECOURS",
                steps = listOf(
                    "Déplacez la victime à l'abri du vent dans un endroit sec.",
                    "Retirez les vêtements humides et ajoutez des couches sèches et une couverture de survie.",
                    "Réchauffez doucement le torse, le cou et les aisselles sans frotter la peau.",
                    "Donnez une boisson chaude sucrée si la personne est pleinement consciente."
                )
            ),
            SurvivalGuideEntry(
                title = "Plaies & Saignements",
                tag = "SECOURS",
                steps = listOf(
                    "Appuyez directement sur la plaie avec un tissu propre pendant 5 à 10 min.",
                    "Surélevez le membre blessé au-dessus du cœur si possible.",
                    "Si le sang traverse, ajoutez un tissu par-dessus sans retirer le premier.",
                    "Rincez les petites plaies à l'eau claire avant de bander."
                )
            ),
            SurvivalGuideEntry(
                title = "Morsure de Serpent / Insecte",
                tag = "SECOURS",
                steps = listOf(
                    "Calmez la victime et limitez les mouvements du membre touché.",
                    "Maintenez la plaie au niveau ou sous le niveau du cœur.",
                    "Ne sucez pas le venin, n'incisez pas et ne posez pas de garrot serré.",
                    "Notez l'heure de la morsure et appelez les secours."
                )
            ),
            SurvivalGuideEntry(
                title = "Déshydratation & Coup de Chaleur",
                tag = "SECOURS",
                steps = listOf(
                    "Placez la personne à l'ombre et desserrez ses vêtements.",
                    "Rafraîchissez cou, aisselles et aine avec des linges humides.",
                    "Donnez de l'eau par petites gorgées si elle est consciente sans vomir."
                )
            ),
            SurvivalGuideEntry(
                title = "Signaux de Détresse Internationaux",
                tag = "SOS",
                steps = listOf(
                    "Séquence de 3 : 3 coups de sifflet, 3 flashs ou 3 panaches de fumée.",
                    "Morse SOS : ••• ——— ••• (utilisez l'outil Morse FiChat).",
                    "Patientez 1 minute puis répétez régulièrement."
                )
            ),
            SurvivalGuideEntry(
                title = "Économie Batterie Hors Réseau",
                tag = "SURVIE",
                steps = listOf(
                    "Activez le Mode Avion puis réactivez uniquement le Bluetooth pour le Mesh.",
                    "Baissez la luminosité et fermez les apps inutiles.",
                    "Privilégiez les textes courts aux photos ou vocaux."
                )
            )
        )
        "de" -> listOf(
            SurvivalGuideEntry(
                title = "Unterkühlung",
                tag = "ERSTE HILFE",
                steps = listOf(
                    "Person an einen trockenen, windgeschützten Ort bringen.",
                    "Nasse Kleidung entfernen, trockene Schichten und Rettungsdecke anlegen.",
                    "Brust, Nacken und Achseln langsam wärmen (Haut nicht reiben).",
                    "Bei vollem Bewusstsein warme, süße Getränke geben."
                )
            ),
            SurvivalGuideEntry(
                title = "Wunden & Blutungen",
                tag = "ERSTE HILFE",
                steps = listOf(
                    "Mit sauberem Tuch oder Verband 5–10 Minuten direkt auf die Wunde drücken.",
                    "Verletztes Körperteil wenn möglich über Herzhöhe lagern.",
                    "Bei Durchbluten neues Tuch auflegen, ohne das erste zu entfernen.",
                    "Kleine Wunden vor dem Verbinden mit sauberem Wasser spülen."
                )
            ),
            SurvivalGuideEntry(
                title = "Schlangen- / Insektenbiss",
                tag = "ERSTE HILFE",
                steps = listOf(
                    "Opfer beruhigen und betroffenes Glied möglichst ruhig halten.",
                    "Bissstelle auf oder unter Herzhöhe lagern.",
                    "Gift nicht aussaugen, nicht aufschneiden, kein festes Abbinden.",
                    "Uhrzeit notieren und schnell medizinische Hilfe holen."
                )
            ),
            SurvivalGuideEntry(
                title = "Dehydrierung & Hitzschlag",
                tag = "ERSTE HILFE",
                steps = listOf(
                    "In den Schatten bringen und enge Kleidung lockern.",
                    "Nacken, Achseln und Leiste mit feuchten Tüchern kühlen.",
                    "In kleinen Schlucken Wasser geben, wenn bei Bewusstsein und ohne Erbrechen."
                )
            ),
            SurvivalGuideEntry(
                title = "Internationale Notsignale",
                tag = "SOS",
                steps = listOf(
                    "3er-Muster: 3 Pfeiftöne, 3 Lichtblitze oder 3 Rauchsignale.",
                    "SOS-Morsecode: ••• ——— ••• (FiChat Morse-Tool nutzen).",
                    "1 Minute warten und gleichmäßig wiederholen."
                )
            ),
            SurvivalGuideEntry(
                title = "Akku sparen ohne Netz",
                tag = "SURVIVAL",
                steps = listOf(
                    "Flugmodus aktivieren, dann nur Bluetooth für Mesh wieder einschalten.",
                    "Bildschirmhelligkeit senken und Hintergrund-Apps schließen.",
                    "Kurze Textnachrichten statt Fotos oder Sprache senden."
                )
            )
        )
        "ru" -> listOf(
            SurvivalGuideEntry(
                title = "Переохлаждение",
                tag = "ПЕРВАЯ ПОМ.",
                steps = listOf(
                    "Переместите пострадавшего в сухое, защищённое от ветра место.",
                    "Снимите мокрую одежду, наденьте сухое и укройте термоодеялом.",
                    "Медленно согревайте грудь, шею и подмышки (не растирайте кожу).",
                    "Если человек в полном сознании, дайте тёплое сладкое питьё."
                )
            ),
            SurvivalGuideEntry(
                title = "Раны и кровотечение",
                tag = "ПЕРВАЯ ПОМ.",
                steps = listOf(
                    "Прижмите рану чистой тканью или бинтом на 5–10 минут.",
                    "По возможности поднимите повреждённую конечность выше сердца.",
                    "Если кровь проступает, добавьте повязку сверху, не снимая первую.",
                    "Небольшие раны промойте чистой водой перед перевязкой."
                )
            ),
            SurvivalGuideEntry(
                title = "Укус змеи / насекомого",
                tag = "ПЕРВАЯ ПОМ.",
                steps = listOf(
                    "Успокойте пострадавшего и обездвижьте укушенную конечность.",
                    "Держите место укуса на уровне сердца или ниже.",
                    "Не отсасывайте яд, не разрезайте рану и не накладывайте тугой жгут.",
                    "Запишите время укуса и срочно обратитесь за медпомощью."
                )
            ),
            SurvivalGuideEntry(
                title = "Обезвоживание и тепловой удар",
                tag = "ПЕРВАЯ ПОМ.",
                steps = listOf(
                    "Переведите человека в тень и расстегните тесную одежду.",
                    "Приложите влажную ткань к шее, подмышкам и паху.",
                    "Давайте воду маленькими глотками, если он в сознании и нет рвоты."
                )
            ),
            SurvivalGuideEntry(
                title = "Международные сигналы бедствия",
                tag = "SOS",
                steps = listOf(
                    "Правило 3: 3 свистка, 3 вспышки фонаря или 3 дымовых сигнала.",
                    "Азбука Морзе SOS: ••• ——— ••• (используйте Морзе в FiChat).",
                    "Подождите 1 минуту и регулярно повторяйте."
                )
            ),
            SurvivalGuideEntry(
                title = "Экономия батареи без сети",
                tag = "ВЫЖИВАНИЕ",
                steps = listOf(
                    "Включите авиарежим, затем оставьте только Bluetooth для Mesh.",
                    "Снизьте яркость экрана и закройте фоновые приложения.",
                    "Пишите короткие тексты вместо отправки фото и голосовых."
                )
            )
        )
        "en" -> listOf(
            SurvivalGuideEntry(
                title = "Hypothermia",
                tag = "FIRST AID",
                steps = listOf(
                    "Move the person to a dry shelter protected from wind.",
                    "Remove wet clothing and replace with dry layers and an emergency blanket.",
                    "Warm the chest, neck, and armpits gradually (do not rub skin vigorously).",
                    "Give warm sweet drinks only if fully conscious."
                )
            ),
            SurvivalGuideEntry(
                title = "Cuts & Bleeding",
                tag = "FIRST AID",
                steps = listOf(
                    "Apply firm direct pressure with clean cloth or gauze for 5–10 minutes.",
                    "Elevate the injured area above heart level if possible.",
                    "If blood soaks through, add another cloth on top without removing the first.",
                    "Rinse minor wounds with clean running water before dressing."
                )
            ),
            SurvivalGuideEntry(
                title = "Snake / Insect Bite",
                tag = "FIRST AID",
                steps = listOf(
                    "Keep the person calm and minimize movement of the bitten limb.",
                    "Keep the bite at or below heart level.",
                    "Do not suck out venom, cut the wound, or apply a tight tourniquet.",
                    "Note the time of the bite and seek medical evacuation immediately."
                )
            ),
            SurvivalGuideEntry(
                title = "Dehydration & Heatstroke",
                tag = "FIRST AID",
                steps = listOf(
                    "Move the person into shade and loosen tight clothing.",
                    "Cool the neck, armpits, and groin with damp cloths.",
                    "Give small sips of water if conscious and not vomiting."
                )
            ),
            SurvivalGuideEntry(
                title = "International Distress Signals",
                tag = "SOS",
                steps = listOf(
                    "Rule of 3: 3 whistle blasts, 3 flashlight flashes, or 3 smoke puffs.",
                    "Morse SOS: ••• ——— ••• (use FiChat's Morse Code Tool).",
                    "Pause 1 minute and repeat consistently."
                )
            ),
            SurvivalGuideEntry(
                title = "Battery Saving Off-Grid",
                tag = "SURVIVAL",
                steps = listOf(
                    "Turn on Airplane Mode, then re-enable Bluetooth only for Mesh.",
                    "Lower screen brightness and close unused background apps.",
                    "Send short text messages instead of photos or audio notes."
                )
            )
        )
        else -> survivalGuidesIntl(languageCode)
    }
}
