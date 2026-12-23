package com.visentastudio.fichat.ui.localization

internal fun survivalGuidesIntl(languageCode: String): List<SurvivalGuideEntry> {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "tr" -> listOf(
            SurvivalGuideEntry(
                title = "Hipotermi",
                tag = "İLK YARDIM",
                steps = listOf(
                    "Kişiyi kuru ve rüzgârdan korunaklı bir yere alın.",
                    "Islak giysileri çıkarıp kuru katmanlar ve acil durum battaniyesi kullanın.",
                    "Göğüs, boyun ve koltuk altlarını yavaşça ısıtın (cildi ovmayın).",
                    "Bilinci tam açıksa ılık ve şekerli içecek verin."
                )
            ),
            SurvivalGuideEntry(
                title = "Yaralar ve Kanama",
                tag = "İLK YARDIM",
                steps = listOf(
                    "Temiz bez veya gazlı bezle 5–10 dakika doğrudan bastırın.",
                    "Mümkünse yaralı bölgeyi kalp seviyesinin üzerine kaldırın.",
                    "Kan sızarsa ilk bezi çıkarmadan üzerine yenisini ekleyin.",
                    "Küçük yaraları sarmadan önce temiz suyla durulayın."
                )
            ),
            SurvivalGuideEntry(
                title = "Yılan / Böcek Isırığı",
                tag = "İLK YARDIM",
                steps = listOf(
                    "Kişiyi sakinleştirin ve ısırılan uzvu sabit tutun.",
                    "Isırık bölgesini kalp seviyesinde veya altında tutun.",
                    "Zehri emmeyin, yarayı kesmeyin ve sıkı turnike uygulamayın.",
                    "Isırık saatini not edip hemen tıbbi yardım isteyin."
                )
            ),
            SurvivalGuideEntry(
                title = "Susuzluk ve Sıcak Çarpması",
                tag = "İLK YARDIM",
                steps = listOf(
                    "Kişiyi gölgeye alın ve giysilerini gevşetin.",
                    "Boyun, koltuk altı ve kasıklara nemli bez uygulayın.",
                    "Bilinci açıksa ve kusmuyorsa azar azar su verin."
                )
            ),
            SurvivalGuideEntry(
                title = "Uluslararası İmdat İşaretleri",
                tag = "SOS",
                steps = listOf(
                    "3'lü kural: 3 düdük, 3 fener flaşı veya 3 duman işareti.",
                    "Morse SOS: ••• ——— ••• (FiChat Mors Aracını kullanın).",
                    "1 dakika bekleyip düzenli olarak tekrarlayın."
                )
            ),
            SurvivalGuideEntry(
                title = "Sinyalsiz Pil Tasarrufu",
                tag = "HAYATTA KALMA",
                steps = listOf(
                    "Uçak Modunu açın, ardından Mesh için yalnızca Bluetooth'u açın.",
                    "Ekran parlaklığını düşürün ve arka plan uygulamalarını kapatın.",
                    "Pil için fotoğraf/ses yerine kısa metin mesajı kullanın."
                )
            )
        )
        "zh" -> listOf(
            SurvivalGuideEntry(
                title = "失温症",
                tag = "急救",
                steps = listOf(
                    "将伤者移至干燥、避风的地方。",
                    "脱掉湿衣物，换上干燥衣物并裹上急救毯。",
                    "缓慢温暖胸部、颈部和腋下（切勿用力搓揉皮肤）。",
                    "仅在伤者完全清醒时给予温热甜饮。"
                )
            ),
            SurvivalGuideEntry(
                title = "伤口与出血",
                tag = "急救",
                steps = listOf(
                    "用干净布料或纱布直接按压伤口 5–10 分钟。",
                    "如有可能，将受伤部位抬高至心脏以上。",
                    "若血液浸透，不要揭开第一层，直接叠加新敷料。",
                    "轻微伤口在包扎前用干净清水冲洗。"
                )
            ),
            SurvivalGuideEntry(
                title = "蛇虫咬伤",
                tag = "急救",
                steps = listOf(
                    "安抚伤者并尽量减少被咬肢体的活动。",
                    "保持伤口与心脏齐平或略低。",
                    "不要吸吮毒液、切开伤口或绑过紧的止血带。",
                    "记录咬伤时间并立即寻求医疗救助。"
                )
            ),
            SurvivalGuideEntry(
                title = "脱水与中暑",
                tag = "急救",
                steps = listOf(
                    "移至阴凉处并松开紧身衣物。",
                    "用湿布冷敷颈部、腋下和腹股沟。",
                    "若清醒且未呕吐，少量多次补水。"
                )
            ),
            SurvivalGuideEntry(
                title = "国际求救信号",
                tag = "SOS",
                steps = listOf(
                    "三联规律：3 声哨响、3 次手电闪烁或 3 股烟雾。",
                    "摩斯 SOS：••• ——— •••（可使用 FiChat 摩斯工具）。",
                    "间隔 1 分钟后持续重复。"
                )
            ),
            SurvivalGuideEntry(
                title = "无信号省电技巧",
                tag = "生存",
                steps = listOf(
                    "开启飞行模式，再单独打开蓝牙用于 Mesh 通信。",
                    "降低屏幕亮度并关闭不必要的后台应用。",
                    "优先发送简短文字，减少照片和语音传输。"
                )
            )
        )
        "ja" -> listOf(
            SurvivalGuideEntry(
                title = "低体温症",
                tag = "応急処置",
                steps = listOf(
                    "風を避けられる乾いた場所へ移動させます。",
                    "濡れた服を脱がせ、乾いた衣類と非常用ブランケットで保温します。",
                    "胸・首・脇の下をゆっくり温めます（皮膚を強くこすらない）。",
                    "意識がはっきりしている場合のみ温かい甘い飲み物を与えます。"
                )
            ),
            SurvivalGuideEntry(
                title = "切り傷・出血",
                tag = "応急処置",
                steps = listOf(
                    "清潔な布やガーゼで傷口を5〜10分間しっかり圧迫します。",
                    "可能であれば傷口を心臓より高い位置に保ちます。",
                    "血がにじんでも最初の布を外さず、上から新しい布を重ねます。",
                    "軽い傷は清潔な流水で洗ってから包帯を巻きます。"
                )
            ),
            SurvivalGuideEntry(
                title = "ヘビ・虫刺され",
                tag = "応急処置",
                steps = listOf(
                    "落ち着かせて、噛まれた手足を動かさないようにします。",
                    "傷口を心臓と同じか低い位置に保ちます。",
                    "毒を吸う・切り開く・きつい止血帯を巻くことは避けてください。",
                    "時刻を記録し、速やかに医療機関へ連絡します。"
                )
            ),
            SurvivalGuideEntry(
                title = "脱水・熱中症",
                tag = "応急処置",
                steps = listOf(
                    "日陰へ移動し、衣服をゆるめます。",
                    "首・脇の下・股関節まわりを濡れタオルで冷やします。",
                    "意識があり吐き気がなければ、少しずつ水分を取らせます。"
                )
            ),
            SurvivalGuideEntry(
                title = "国際救難信号",
                tag = "SOS",
                steps = listOf(
                    "3回の合図：笛3回、ライト点滅3回、または煙3回。",
                    "モールスSOS：••• ——— •••（FiChatのモールス機能を使用）。",
                    "1分間あけて繰り返し発信します。"
                )
            ),
            SurvivalGuideEntry(
                title = "圏外での節電術",
                tag = "サバイバル",
                steps = listOf(
                    "機内モードをオンにしてから、Mesh用にBluetoothのみオンにします。",
                    "画面輝度を下げ、不要なバックグラウンドアプリを閉じます。",
                    "写真や音声より短いテキストを使って電池を節約します。"
                )
            )
        )
        "ko" -> listOf(
            SurvivalGuideEntry(
                title = "저체온증",
                tag = "응급처치",
                steps = listOf(
                    "바람을 피할 수 있는 건조한 곳으로 이동합니다.",
                    "젖은 옷을 벗기고 마른 옷과 비상 담요로 덮습니다.",
                    "가슴, 목, 겨드랑이를 천천히 데웁니다(피부를 세게 문지르지 마세요).",
                    "의식이 뚜렷할 때만 따뜻한 단 음료를 줍니다."
                )
            ),
            SurvivalGuideEntry(
                title = "상처 및 출혈",
                tag = "응급처치",
                steps = listOf(
                    "깨끗한 천이나 거즈로 5~10분간 직접 압박합니다.",
                    "가능하면 상처 부위를 심장보다 높게 올립니다.",
                    "피가 배어나와도 첫 천을 떼지 말고 위에 덧댑니다.",
                    "가벼운 상처는 깨끗한 흐르는 물로 씻은 뒤 감쌉니다."
                )
            ),
            SurvivalGuideEntry(
                title = "뱀 / 벌레 물림",
                tag = "응급처치",
                steps = listOf(
                    "환자를 안심시키고 물린 부위의 움직임을 최소화합니다.",
                    "상처를 심장 높이 또는 그 아래에 둡니다.",
                    "독을 빨아내거나 절개하거나 지혈대로 세게 묶지 마세요.",
                    "물린 시간을 기록하고 즉시 의료 도움을 요청하세요."
                )
            ),
            SurvivalGuideEntry(
                title = "탈수 및 열사병",
                tag = "응급처치",
                steps = listOf(
                    "그늘로 옮기고 옷을 느슨하게 합니다.",
                    "목, 겨드랑이, 사타구니를 젖은 천으로 식혀 줍니다.",
                    "의식이 있고 구토가 없으면 물을 조금씩 마시게 합니다."
                )
            ),
            SurvivalGuideEntry(
                title = "국제 조난 신호",
                tag = "SOS",
                steps = listOf(
                    "3회 규칙: 호루라기 3회, 손전등 3회 점멸, 또는 연기 3회.",
                    "모스 SOS: ••• ——— ••• (FiChat 모스 도구 활용).",
                    "1분 쉬고 일정하게 반복하세요."
                )
            ),
            SurvivalGuideEntry(
                title = "오프라인 배터리 절약",
                tag = "생존",
                steps = listOf(
                    "비행기 모드를 켠 뒤 Mesh용으로 Bluetooth만 다시 켜세요.",
                    "화면 밝기를 낮추고 불필요한 백그라운드 앱을 닫습니다.",
                    "사진·음성 대신 짧은 텍스트를 사용해 배터리를 아끼세요."
                )
            )
        )
        "th" -> listOf(
            SurvivalGuideEntry(
                title = "ภาวะตัวเย็นเกิน",
                tag = "ปฐมพยาบาล",
                steps = listOf(
                    "เคลื่อนย้ายผู้ป่วยไปยังที่แห้งและบังลม",
                    "ถอดเสื้อผ้าเปียก เปลี่ยนเป็นเสื้อแห้งและผ้าห่มฉุกเฉิน",
                    "ให้ความอบอุ่นที่หน้าอก ลำคอ และรักแร้อย่างช้า ๆ (อย่าถูผิวแรง)",
                    "ให้ดื่มเครื่องดื่มอุ่นหวานเฉพาะเมื่อผู้ป่วยมีสติสมบูรณ์"
                )
            ),
            SurvivalGuideEntry(
                title = "บาดแผลและเลือดออก",
                tag = "ปฐมพยาบาล",
                steps = listOf(
                    "กดแผลโดยตรงด้วยผ้าสะอาดหรือผ้าก๊อซนาน 5–10 นาที",
                    "ยกบริเวณที่มีแผลให้สูงกว่าระดับหัวใจหากทำได้",
                    "หากเลือดซึม ให้วางผ้าทับเพิ่มโดยไม่ดึงชั้นแรกออก",
                    "ล้างแผลเล็กน้อยด้วยน้ำสะอาดไหลผ่านก่อนพันแผล"
                )
            ),
            SurvivalGuideEntry(
                title = "งูหรือแมลงกัดต่อย",
                tag = "ปฐมพยาบาล",
                steps = listOf(
                    "ปลอบให้สงบและลดการเคลื่อนไหวอวัยวะที่ถูกกัด",
                    "วางแผลให้อยู่ระดับเดียวกับหรือต่ำกว่าหัวใจ",
                    "ห้ามดูดพิษ กรีดแผล หรือรัดสายรัดห้ามเลือดแน่นเกินไป",
                    "จดเวลาที่ถูกกัดและรีบขอความช่วยเหลือทางการแพทย์"
                )
            ),
            SurvivalGuideEntry(
                title = "ขาดน้ำและโรคลมแดด",
                tag = "ปฐมพยาบาล",
                steps = listOf(
                    "ย้ายเข้าที่ร่มและคลายเสื้อผ้าให้หลวม",
                    "ประคบเย็นด้วยผ้าชุบน้ำบริเวณลำคอ รักแร้ และขาหนีบ",
                    "จิบน้ำทีละน้อยหากยังมีสติและไม่อาเจียน"
                )
            ),
            SurvivalGuideEntry(
                title = "สัญญาณขอความช่วยเหลือสากล",
                tag = "SOS",
                steps = listOf(
                    "กฎเลข 3: เป่านกหวีด 3 ครั้ง กะพริบไฟฉาย 3 ครั้ง หรือควัน 3 ก้อน",
                    "รหัสมอร์ส SOS: ••• ——— ••• (ใช้เครื่องมือมอร์สใน FiChat)",
                    "เว้น 1 นาทีแล้วส่งซ้ำอย่างสม่ำเสมอ"
                )
            ),
            SurvivalGuideEntry(
                title = "ประหยัดแบตเตอรี่เมื่อไม่มีสัญญาณ",
                tag = "เอาตัวรอด",
                steps = listOf(
                    "เปิดโหมดเครื่องบิน แล้วเปิดเฉพาะ Bluetooth สำหรับ Mesh",
                    "ลดความสว่างหน้าจอและปิดแอปพื้นหลังที่ไม่จำเป็น",
                    "ส่งข้อความสั้นแทนรูปภาพหรือเสียงเพื่อยืดอายุแบตเตอรี่"
                )
            )
        )
        "vi" -> listOf(
            SurvivalGuideEntry(
                title = "Hạ thân nhiệt",
                tag = "SƠ CỨU",
                steps = listOf(
                    "Đưa nạn nhân đến nơi khô ráo và chắn gió.",
                    "Cởi bỏ quần áo ướt, thay lớp đồ khô và đắp chăn cứu hộ.",
                    "Làm ấm ngực, cổ và nách từ từ (không chà xát mạnh lên da).",
                    "Chỉ cho uống nước ấm ngọt khi nạn nhân tỉnh táo hoàn toàn."
                )
            ),
            SurvivalGuideEntry(
                title = "Vết thương & Chảy máu",
                tag = "SƠ CỨU",
                steps = listOf(
                    "Ấn trực tiếp lên vết thương bằng vải/gạc sạch trong 5–10 phút.",
                    "Nâng vùng bị thương cao hơn tim nếu có thể.",
                    "Nếu máu thấm qua, đặt thêm lớp vải mới lên mà không gỡ lớp đầu.",
                    "Rửa sạch vết thương nhẹ bằng nước sạch trước khi băng."
                )
            ),
            SurvivalGuideEntry(
                title = "Rắn / Côn trùng cắn",
                tag = "SƠ CỨU",
                steps = listOf(
                    "Trấn an nạn nhân và hạn chế cử động chi bị cắn.",
                    "Giữ vết cắn ngang hoặc thấp hơn tim.",
                    "Không hút nọc, rạch vết thương hay buộc garô quá chặt.",
                    "Ghi lại thời gian bị cắn và nhanh chóng tìm hỗ trợ y tế."
                )
            ),
            SurvivalGuideEntry(
                title = "Mất nước & Sốc nhiệt",
                tag = "SƠ CỨU",
                steps = listOf(
                    "Đưa nạn nhân vào bóng râm và nới lỏng quần áo.",
                    "Chườm khăn ẩm ở cổ, nách và bẹn.",
                    "Cho uống từng ngụm nhỏ nếu tỉnh táo và không nôn."
                )
            ),
            SurvivalGuideEntry(
                title = "Tín hiệu cầu cứu quốc tế",
                tag = "SOS",
                steps = listOf(
                    "Quy tắc 3: 3 tiếng còi, 3 lần nháy đèn hoặc 3 cụm khói.",
                    "Mã Morse SOS: ••• ——— ••• (dùng công cụ Morse trong FiChat).",
                    "Nghỉ 1 phút rồi lặp lại đều đặn."
                )
            ),
            SurvivalGuideEntry(
                title = "Tiết kiệm pin khi mất sóng",
                tag = "SINH TỒN",
                steps = listOf(
                    "Bật Chế độ máy bay rồi bật lại Bluetooth cho Mesh.",
                    "Giảm độ sáng màn hình và đóng ứng dụng nền không cần thiết.",
                    "Ưu tiên tin nhắn văn bản ngắn thay vì ảnh hoặc ghi âm."
                )
            )
        )
        "hi" -> listOf(
            SurvivalGuideEntry(
                title = "हाइपोथर्मिया",
                tag = "प्राथमिक उपचार",
                steps = listOf(
                    "व्यक्ति को हवा से सुरक्षित सूखे स्थान पर ले जाएँ।",
                    "गीले कपड़े हटाएँ और सूखे कपड़े व इमरजेंसी कंबल ओढ़ाएँ।",
                    "छाती, गर्दन और बगल को धीरे-धीरे गर्म करें (त्वचा को रगड़ें नहीं)।",
                    "पूरी तरह होश में होने पर ही गुनगुना मीठा पेय दें।"
                )
            ),
            SurvivalGuideEntry(
                title = "घाव और रक्तस्राव",
                tag = "प्राथमिक उपचार",
                steps = listOf(
                    "साफ़ कपड़े या गॉज़ से 5–10 मिनट तक घाव पर सीधा दबाव डालें।",
                    "संभव हो तो घायल हिस्से को दिल के स्तर से ऊपर रखें।",
                    "खून रिसने पर पहला कपड़ा हटाए बिना ऊपर दूसरा कपड़ा रखें।",
                    "हल्के घाव को पट्टी करने से पहले साफ़ बहते पानी से धोएँ।"
                )
            ),
            SurvivalGuideEntry(
                title = "साँप / कीड़े का काटना",
                tag = "प्राथमिक उपचार",
                steps = listOf(
                    "व्यक्ति को शांत रखें और काटे गए अंग को स्थिर रखें।",
                    "घाव को दिल के स्तर पर या उससे नीचे रखें।",
                    "ज़हर न चूसें, घाव न काटें और कसा हुआ टूर्निकेट न बाँधें।",
                    "काटने का समय नोट करें और तुरंत चिकित्सा सहायता लें।"
                )
            ),
            SurvivalGuideEntry(
                title = "निर्जलीकरण और लू लगना",
                tag = "प्राथमिक उपचार",
                steps = listOf(
                    "छाया में ले जाएँ और तंग कपड़े ढीले करें।",
                    "गर्दन, बगल और कमर के पास गीले कपड़े रखें।",
                    "होश में हो और उल्टी न हो तो थोड़ा-थोड़ा पानी पिलाएँ।"
                )
            ),
            SurvivalGuideEntry(
                title = "अंतर्राष्ट्रीय संकट संकेत",
                tag = "SOS",
                steps = listOf(
                    "3 का नियम: 3 सीटी, 3 टॉर्च फ़्लैश या 3 धुएँ के संकेत।",
                    "मोर्स SOS: ••• ——— ••• (FiChat मोर्स टूल का उपयोग करें)।",
                    "1 मिनट रुककर लगातार दोहराएँ।"
                )
            ),
            SurvivalGuideEntry(
                title = "बिना सिग्नल बैटरी बचत",
                tag = "सर्वाइवल",
                steps = listOf(
                    "एयरप्लेन मोड चालू करें, फिर Mesh के लिए केवल Bluetooth चालू करें।",
                    "स्क्रीन की चमक कम करें और बैकग्राउंड ऐप्स बंद करें।",
                    "फ़ोटो या ऑडियो के बजाय छोटे टेक्स्ट संदेश भेजें।"
                )
            )
        )
        "ar" -> listOf(
            SurvivalGuideEntry(
                title = "انخفاض حرارة الجسم",
                tag = "إسعافات",
                steps = listOf(
                    "انقل المصاب إلى مكان جاف ومحمٍ من الرياح.",
                    "انزع الملابس المبللة وضع طبقات جافة وبطانية طوارئ.",
                    "دفئ الصدر والرقبة والإبطين ببطء (لا تفرك الجلد بقوة).",
                    "قدّم مشروبًا دافئًا محلى فقط إذا كان واعيًا تمامًا."
                )
            ),
            SurvivalGuideEntry(
                title = "الجروح والنزيف",
                tag = "إسعافات",
                steps = listOf(
                    "اضغط مباشرة بقطعة قماش أو شاش نظيف لمدة 5–10 دقائق.",
                    "ارفع المنطقة المصابة فوق مستوى القلب إن أمكن.",
                    "إذا تشرب الدم القماش، أضف طبقة أخرى دون إزالة الأولى.",
                    "اغسل الجروح البسيطة بماء نظيف جارٍ قبل التضميد."
                )
            ),
            SurvivalGuideEntry(
                title = "لدغة أفعى / حشرة",
                tag = "إسعافات",
                steps = listOf(
                    "هدئ المصاب وقلّل حركة الطرف المصاب.",
                    "أبقِ الجرح بمستوى القلب أو أدنى منه.",
                    "لا تمتص السم ولا تجرح المكان ولا تربط عاصبة مشدودة.",
                    "سجّل وقت اللدغة واطلب الإخلاء الطبي فورًا."
                )
            ),
            SurvivalGuideEntry(
                title = "الجفاف وضربة الشمس",
                tag = "إسعافات",
                steps = listOf(
                    "انقل المصاب إلى الظل وفك الملابس الضيقة.",
                    "برّد الرقبة والإبطين وأصل الفخذ بقماش رطب.",
                    "أعطِ رشفات صغيرة من الماء إن كان واعيًا ولا يتقيأ."
                )
            ),
            SurvivalGuideEntry(
                title = "إشارات الاستغاثة الدولية",
                tag = "SOS",
                steps = listOf(
                    "قاعدة 3: 3 صفارات أو 3 ومضات مصباح أو 3 دفعات دخان.",
                    "شفرة مورس SOS: ••• ——— ••• (استخدم أداة مورس في FiChat).",
                    "انتظر دقيقة واحدة ثم كرر بانتظام."
                )
            ),
            SurvivalGuideEntry(
                title = "توفير البطارية دون إشارة",
                tag = "نجاة",
                steps = listOf(
                    "فعّل وضع الطيران ثم أعد تشغيل Bluetooth فقط لشبكة Mesh.",
                    "خفّض سطوع الشاشة وأغلق التطبيقات غير الضرورية.",
                    "استخدم رسائل نصية قصيرة بدل الصور والصوتيات."
                )
            )
        )
        else -> emptyList()
    }
}
