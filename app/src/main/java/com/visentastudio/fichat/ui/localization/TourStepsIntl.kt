package com.visentastudio.fichat.ui.localization

fun tourStepsFor(savedLanguageCode: String): List<TourStepContent> {
    return when (LanguageManager.resolveEffectiveCode(savedLanguageCode)) {
        "id" -> listOf(
            TourStepContent(
                title = "Offline Mesh & Online Pro",
                description = "Beralih cepat antara Offline (Chat Sekitar Mesh gratis tanpa internet) dan Online (Chat Global Cloud Pro). Foto yang diterima bisa disimpan langsung ke Galeri.",
                targetTab = 0,
                badgeLabel = "Chats"
            ),
            TourStepContent(
                title = "Pengguna Sekitar & Pertemanan",
                description = "Temukan pengguna sekitar (BLE Mesh) maupun akun online. Kirim permintaan pertemanan atau pindai QR di Kontak untuk terhubung lebih aman.",
                targetTab = 1,
                badgeLabel = "Pengguna"
            ),
            TourStepContent(
                title = "Peta Offline & Radar Tim",
                description = "Pantau posisi anggota tim dan sinyal darurat SOS langsung di peta. Aktifkan berbagi lokasi di Profil agar posisimu selalu terbarui.",
                targetTab = 2,
                badgeLabel = "Peta"
            ),
            TourStepContent(
                title = "Alat Lapangan & Pro Suite",
                description = "Akses SOS, Walkie-Talkie, LoRa, sensor kompas & ketinggian, alat pendakian, hingga Pro Suite (GPX, Kartu Medis, Repeater, Brankas Chat).",
                targetTab = 3,
                badgeLabel = "Alat"
            ),
            TourStepContent(
                title = "Privasi, Pertemanan & E2EE",
                description = "Chat pribadi online terbuka setelah permintaan teman diterima, sementara koneksi Mesh offline tetap fleksibel. Dilengkapi enkripsi E2EE otomatis dan Brankas Chat biometrik.",
                targetTab = 0,
                badgeLabel = "Privasi"
            ),
            TourStepContent(
                title = "Profil, Tema & Panduan",
                description = "Tautkan akun Google, kelola FiChat Pro, pilih tema Terang/Gelap/Outdoor, dan ulangi tur interaktif atau buka FAQ kapan saja.",
                targetTab = 4,
                badgeLabel = "Profil"
            )
        )
        "ms" -> listOf(
            TourStepContent("Offline Mesh & Online Pro", "Tukar antara Offline (Mesh percuma) dan Online (Cloud Global Pro). Simpan foto terus ke Galeri.", 0, "Chats"),
            TourStepContent("Pengguna & Permintaan Rakan", "Cari pengguna sekitar atau online. Hantar permintaan rakan atau imbas QR di Kenalan.", 1, "Pengguna"),
            TourStepContent("Peta & Radar Pasukan", "Lihat kedudukan rakan dan suar kecemasan SOS terus pada peta.", 2, "Peta"),
            TourStepContent("Alatan & Pro Suite", "Akses SOS, Walkie-Talkie, LoRa, sensor langsung, alatan pendakian, serta Pro Suite (GPX, Kad Perubatan, Repeater, Bilik Kebal).", 3, "Alatan"),
            TourStepContent("Privasi, Rakan & E2EE", "Sembang peribadi dalam talian dibuka selepas permintaan rakan diterima; Mesh luar talian kekal fleksibel dengan E2EE & Bilik Kebal biometrik.", 0, "Privasi"),
            TourStepContent("Profil, Tema & Bantuan", "Pautkan Google, urus FiChat Pro, pilih tema Cerah/Gelap/Outdoor, dan ulangi tur atau buka FAQ bila-bila masa.", 4, "Profil")
        )
        "es" -> listOf(
            TourStepContent("Mesh offline y Online Pro", "Cambia entre Offline (Mesh cercano gratis sin internet) y Online (Cloud global Pro). Guarda fotos recibidas en la Galería.", 0, "Chats"),
            TourStepContent("Usuarios cercanos y amigos", "Descubre usuarios BLE Mesh cercanos y cuentas en línea. Envía solicitudes de amistad o escanea códigos QR en Contactos.", 1, "Usuarios"),
            TourStepContent("Mapa offline y radar", "Sigue la ubicación de tu equipo y las alertas SOS en el mapa. Activa compartir ubicación en Perfil.", 2, "Mapa"),
            TourStepContent("Herramientas y Pro Suite", "Usa SOS, Walkie-Talkie, LoRa, brújula y altímetro en vivo, herramientas de senderismo y Pro Suite (GPX, Ficha médica, Repetidor, Bóveda).", 3, "Herramientas"),
            TourStepContent("Privacidad, amigos y E2EE", "El chat privado online se desbloquea al aceptar la solicitud de amistad; el Mesh offline sigue flexible con E2EE y Bóveda biométrica.", 0, "Privacidad"),
            TourStepContent("Perfil, temas y ayuda", "Vincula Google, gestiona FiChat Pro, elige temas Claro/Oscuro/Exterior y repite este recorrido cuando quieras.", 4, "Perfil")
        )
        "pt" -> listOf(
            TourStepContent("Mesh offline e Online Pro", "Alterne entre Offline (Mesh próximo grátis sem internet) e Online (Cloud global Pro). Salve fotos recebidas na Galeria.", 0, "Chats"),
            TourStepContent("Usuários e amizades", "Encontre pessoas próximas (BLE Mesh) e contas online. Envie pedidos de amizade ou escaneie QR nos Contatos.", 1, "Usuários"),
            TourStepContent("Mapa offline e radar", "Acompanhe membros da equipe e sinais SOS diretamente no mapa. Ative o compartilhamento de local no Perfil.", 2, "Mapa"),
            TourStepContent("Ferramentas e Pro Suite", "Acesse SOS, Walkie-Talkie, LoRa, bússola e altitude ao vivo, trilhas e Pro Suite (GPX, Cartão Médico, Repetidor, Cofre).", 3, "Ferramentas"),
            TourStepContent("Privacidade, amigos e E2EE", "O chat privado online abre após aceitar a amizade; o Mesh offline continua flexível com E2EE e Cofre biométrico.", 0, "Privacidade"),
            TourStepContent("Perfil, temas e ajuda", "Vincule o Google, gerencie o FiChat Pro, escolha temas Claro/Escuro/Outdoor e repita o tour quando quiser.", 4, "Perfil")
        )
        "fr" -> listOf(
            TourStepContent("Mesh hors ligne & Online Pro", "Basculez entre Hors ligne (Mesh gratuit sans internet) et En ligne (Cloud global Pro). Enregistrez les photos dans la Galerie.", 0, "Chats"),
            TourStepContent("Utilisateurs & amis", "Trouvez les appareils BLE Mesh proches et comptes en ligne. Envoyez des demandes d'ami ou scannez un QR dans Contacts.", 1, "Utilisateurs"),
            TourStepContent("Carte & radar d'équipe", "Suivez la position de votre équipe et les balises SOS sur la carte. Activez le partage de position dans Profil.", 2, "Carte"),
            TourStepContent("Outils & Pro Suite", "Accédez à SOS, Talkie-Walkie, LoRa, capteurs en direct, outils rando et Pro Suite (GPX, Fiche médicale, Répéteur, Coffre).", 3, "Outils"),
            TourStepContent("Confidentialité, amis & E2EE", "Le chat privé en ligne s'ouvre après acceptation d'amitié ; le Mesh hors ligne reste flexible avec E2EE et Coffre biométrique.", 0, "Privé"),
            TourStepContent("Profil, thèmes & aide", "Liez Google, gérez FiChat Pro, choisissez vos thèmes Clair/Sombre/Outdoor et relancez la visite quand vous voulez.", 4, "Profil")
        )
        "de" -> listOf(
            TourStepContent("Offline-Mesh & Online Pro", "Wechsle zwischen Offline (kostenloses Mesh ohne Internet) und Online (Pro Global Cloud). Speichere Fotos direkt in der Galerie.", 0, "Chats"),
            TourStepContent("Nutzer & Freundschaften", "Finde BLE-Mesh-Geräte in der Nähe und Online-Konten. Sende Freundschaftsanfragen oder scanne QR-Codes in Kontakten.", 1, "Nutzer"),
            TourStepContent("Offline-Karte & Team-Radar", "Verfolge Teammitglieder und SOS-Signale direkt auf der Karte. Aktiviere die Standortfreigabe im Profil.", 2, "Karte"),
            TourStepContent("Tools & Pro Suite", "Nutze SOS, Walkie-Talkie, LoRa, Live-Kompass & Höhenmesser, Wander-Tools und Pro Suite (GPX, Notfallpass, Repeater, Tresor).", 3, "Tools"),
            TourStepContent("Privatsphäre, Freunde & E2EE", "Online-Privatchats öffnen erst nach angenommener Anfrage; Offline-Mesh bleibt flexibel mit E2EE & biometrischem Tresor.", 0, "Privatsphäre"),
            TourStepContent("Profil, Themes & Hilfe", "Verknüpfe Google, verwalte FiChat Pro, wähle Hell/Dunkel/Outdoor-Themes und starte die Tour jederzeit neu.", 4, "Profil")
        )
        "ru" -> listOf(
            TourStepContent("Офлайн Mesh и Онлайн Pro", "Переключайтесь между Офлайн (бесплатный Mesh без интернета) и Онлайн (Pro Cloud). Сохраняйте фото прямо в Галерею.", 0, "Чаты"),
            TourStepContent("Люди рядом и друзья", "Находите устройства BLE Mesh рядом и онлайн-аккаунты. Отправляйте запросы в друзья или сканируйте QR в Контактах.", 1, "Люди"),
            TourStepContent("Офлайн-карта и радар", "Отслеживайте участников команды и сигналы SOS на карте. Включите передачу геопозиции в Профиле.", 2, "Карта"),
            TourStepContent("Инструменты и Pro Suite", "SOS, рация, LoRa, живые датчики компаса и высоты, походные инструменты и Pro Suite (GPX, мед. карта, ретранслятор, сейф).", 3, "Инструменты"),
            TourStepContent("Приватность, друзья и E2EE", "Онлайн-переписка открывается после принятия заявки в друзья, а офлайн-Mesh остаётся гибким с E2EE и биометрическим сейфом.", 0, "Приватность"),
            TourStepContent("Профиль, темы и помощь", "Привяжите Google, управляйте FiChat Pro, выбирайте темы и повторяйте интерактивный тур в любое время.", 4, "Профиль")
        )
        "tr" -> listOf(
            TourStepContent("Çevrimdışı Mesh ve Online Pro", "Çevrimdışı (ücretsiz Mesh) ve Çevrimiçi (Pro Global Cloud) arasında geçiş yapın. Fotoğrafları Galeriye kaydedin.", 0, "Sohbet"),
            TourStepContent("Yakındaki Kişiler ve Arkadaşlar", "Yakındaki BLE Mesh kullanıcılarını ve çevrimiçi hesapları bulun. Arkadaşlık isteği gönderin veya Kişiler'de QR taratın.", 1, "Kişiler"),
            TourStepContent("Harita ve Ekip Radarı", "Ekip üyelerini ve SOS sinyallerini haritada takip edin. Profil'den konum paylaşımını açın.", 2, "Harita"),
            TourStepContent("Araçlar ve Pro Suite", "SOS, Telsiz, LoRa, canlı pusula ve yükseklik sensörleri, doğa araçları ve Pro Suite (GPX, Tıbbi Kart, Tekrarlayıcı, Kasa).", 3, "Araçlar"),
            TourStepContent("Gizlilik, Arkadaşlık ve E2EE", "Çevrimiçi özel sohbet arkadaşlık onayından sonra açılır; çevrimdışı Mesh E2EE ve biyometrik Kasa ile esnek kalır.", 0, "Gizlilik"),
            TourStepContent("Profil, Temalar ve Yardım", "Google bağlayın, FiChat Pro'yu yönetin, Açık/Koyu/Outdoor temaları seçin ve turu istediğiniz zaman tekrarlayın.", 4, "Profil")
        )
        "zh" -> listOf(
            TourStepContent("离线 Mesh 与在线 Pro", "在离线（免费近场 Mesh，无需联网）与在线（Pro 全球云聊）间快速切换。收到的照片可直接保存到相册。", 0, "聊天"),
            TourStepContent("附近用户与好友", "发现附近的 BLE Mesh 设备和在线账号。发送好友请求或在联系人中扫码安全添加。", 1, "用户"),
            TourStepContent("离线地图与团队雷达", "在地图上查看队友位置和 SOS 求救信标。可在个人资料中开启位置共享。", 2, "地图"),
            TourStepContent("户外工具与 Pro 套件", "使用 SOS、对讲机、LoRa、实时指南针与海拔传感器、徒步工具及 Pro 套件（GPX、医疗卡、中继、聊天保险箱）。", 3, "工具"),
            TourStepContent("隐私、好友与 E2EE", "在线私聊需接受好友请求后开启，离线 Mesh 仍可灵活沟通，并支持自动 E2EE 加密与生物识别保险箱。", 0, "隐私"),
            TourStepContent("个人资料、主题与帮助", "绑定 Google 账号、管理 FiChat Pro、切换浅色/深色/户外主题，随时重温引导或查看 FAQ。", 4, "我的")
        )
        "ja" -> listOf(
            TourStepContent("オフラインMeshとオンラインPro", "オフライン（無料・ネット不要のMesh）とオンライン（Proグローバルクラウド）を切替。受信写真はギャラリーに保存可能。", 0, "チャット"),
            TourStepContent("近くのユーザーと友達", "周辺のBLE Mesh端末やオンラインアカウントを検索。友達申請や連絡先のQRスキャンで安全につながれます。", 1, "ユーザー"),
            TourStepContent("オフラインマップとレーダー", "チームメンバーの位置とSOSビーコンを地図上で確認。プロフィールで位置共有を有効にできます。", 2, "マップ"),
            TourStepContent("ツールとProスイート", "SOS、トランシーバー、LoRa、コンパス/高度計、登山ツール、Proスイート（GPX、医療ID、中継、チャット金庫）を搭載。", 3, "ツール"),
            TourStepContent("プライバシー・友達・E2EE", "オンライン個人チャットは友達承認後に開始。オフラインMeshは柔軟に連絡でき、自動E2EEと生体認証金庫で保護されます。", 0, "プライバシー"),
            TourStepContent("プロフィール・テーマ・ヘルプ", "Google連携、FiChat Pro管理、ライト/ダーク/アウトドアテーマ切替、ガイド再表示がいつでも行えます。", 4, "プロフィール")
        )
        "ko" -> listOf(
            TourStepContent("오프라인 Mesh & 온라인 Pro", "오프라인(무료 근거리 Mesh)과 온라인(Pro 글로벌 클라우드)을 빠르게 전환하세요. 받은 사진은 갤러리에 바로 저장됩니다.", 0, "채팅"),
            TourStepContent("주변 사용자 & 친구", "주변 BLE Mesh 기기와 온라인 계정을 찾아보세요. 친구 요청을 보내거나 연락처에서 QR을 스캔해 연결할 수 있습니다.", 1, "사용자"),
            TourStepContent("오프라인 지도 & 팀 레이더", "지도에서 팀원 위치와 SOS 신호를 확인하세요. 프로필에서 위치 공유를 켤 수 있습니다.", 2, "지도"),
            TourStepContent("도구 & Pro 스위트", "SOS, 무전기, LoRa, 실시간 나침반/고도계, 등산 도구와 Pro 스위트(GPX, 의료 카드, 리피터, 채팅 금고)를 제공합니다.", 3, "도구"),
            TourStepContent("개인정보, 친구 & E2EE", "온라인 개인 채팅은 친구 수락 후 열리며 오프라인 Mesh는 유연하게 사용할 수 있습니다. 자동 E2EE 및 생체인증 금고를 지원합니다.", 0, "보안"),
            TourStepContent("프로필, 테마 & 도움말", "Google 연결, FiChat Pro 관리, 라이트/다크/아웃도어 테마 선택 및 가이드 다시 보기를 언제든 이용할 수 있습니다.", 4, "프로필")
        )
        "th" -> listOf(
            TourStepContent("Mesh ออฟไลน์ และ Online Pro", "สลับระหว่างออฟไลน์ (Mesh ใกล้เคียงฟรีไม่ต้องใช้เน็ต) และออนไลน์ (Cloud Pro) พร้อมบันทึกรูปลงแกลเลอรีได้ทันที", 0, "แชท"),
            TourStepContent("ผู้ใช้ใกล้เคียงและเพื่อน", "ค้นหาผู้ใช้ BLE Mesh รอบตัวและบัญชีออนไลน์ ส่งคำขอเป็นเพื่อนหรือสแกน QR ในรายชื่อติดต่อ", 1, "ผู้ใช้"),
            TourStepContent("แผนที่ออฟไลน์และเรดาร์", "ติดตามตำแหน่งทีมและสัญญาณ SOS บนแผนที่ เปิดการแชร์ตำแหน่งได้ในโปรไฟล์", 2, "แผนที่"),
            TourStepContent("เครื่องมือและ Pro Suite", "ใช้ SOS วิทยุสื่อสาร LoRa เข็มทิศและวัดความสูงแบบเรียลไทม์ เครื่องมือเดินป่า และ Pro Suite (GPX ข้อมูลแพทย์ รีพีทเตอร์ ตู้เซฟแชท)", 3, "เครื่องมือ"),
            TourStepContent("ความเป็นส่วนตัว เพื่อน และ E2EE", "แชทส่วนตัวออนไลน์เปิดเมื่อยอมรับคำขอเพื่อน ส่วน Mesh ออฟไลน์ยังใช้ได้ยืดหยุ่น พร้อม E2EE อัตโนมัติและตู้เซฟไบโอเมตริก", 0, "ส่วนตัว"),
            TourStepContent("โปรไฟล์ ธีม และช่วยเหลือ", "เชื่อมต่อ Google จัดการ FiChat Pro เลือกธีมสว่าง/มืด/กลางแจ้ง และเล่นทัวร์แนะนำซ้ำได้ทุกเมื่อ", 4, "โปรไฟล์")
        )
        "vi" -> listOf(
            TourStepContent("Mesh ngoại tuyến & Online Pro", "Chuyển nhanh giữa Ngoại tuyến (Mesh miễn phí không cần mạng) và Trực tuyến (Cloud Pro). Lưu ảnh trực tiếp vào Thư viện.", 0, "Trò chuyện"),
            TourStepContent("Người dùng quanh đây & bạn bè", "Tìm người dùng BLE Mesh gần bạn và tài khoản trực tuyến. Gửi lời mời kết bạn hoặc quét QR trong Danh bạ.", 1, "Người dùng"),
            TourStepContent("Bản đồ ngoại tuyến & radar", "Theo dõi vị trí đồng đội và tín hiệu SOS trên bản đồ. Bật chia sẻ vị trí trong Hồ sơ.", 2, "Bản đồ"),
            TourStepContent("Công cụ & Pro Suite", "Dùng SOS, Bộ đàm, LoRa, la bàn & đo độ cao trực tiếp, công cụ leo núi và Pro Suite (GPX, Thẻ y tế, Repeater, Két chat).", 3, "Công cụ"),
            TourStepContent("Quyền riêng tư, bạn bè & E2EE", "Chat riêng trực tuyến chỉ mở sau khi đồng ý kết bạn; Mesh ngoại tuyến vẫn linh hoạt cùng mã hóa E2EE và Két sinh trắc học.", 0, "Riêng tư"),
            TourStepContent("Hồ sơ, giao diện & trợ giúp", "Liên kết Google, quản lý FiChat Pro, chọn giao diện Sáng/Tối/Ngoài trời và xem lại hướng dẫn bất cứ lúc nào.", 4, "Hồ sơ")
        )
        "hi" -> listOf(
            TourStepContent("ऑफलाइन Mesh और ऑनलाइन Pro", "ऑफलाइन (मुफ्त बिना इंटरनेट Mesh) और ऑनलाइन (Pro ग्लोबल क्लाउड) के बीच तुरंत बदलें। प्राप्त फ़ोटो गैलरी में सहेजें।", 0, "चैट"),
            TourStepContent("नज़दीकी उपयोगकर्ता और मित्र", "पास के BLE Mesh और ऑनलाइन खातों को खोजें। मित्र अनुरोध भेजें या कॉन्टैक्ट्स में QR स्कैन करें।", 1, "उपयोगकर्ता"),
            TourStepContent("ऑफलाइन मैप और टीम रडार", "मैप पर टीम के सदस्यों और SOS संकेतों को देखें। प्रोफ़ाइल में लोकेशन शेयरिंग चालू करें।", 2, "मैप"),
            TourStepContent("टूल्स और Pro सुइट", "SOS, वॉकी-टॉकी, LoRa, लाइव कंपास और ऊंचाई सेंसर, हाइकिंग टूल्स व Pro सुइट (GPX, मेडिकल कार्ड, रिपीटर, चैट वॉल्ट)।", 3, "टूल्स"),
            TourStepContent("गोपनीयता, मित्र और E2EE", "ऑनलाइन निजी चैट मित्रता स्वीकार होने पर खुलती है; ऑफलाइन Mesh लचीला रहता है। स्वचालित E2EE और बायोमेट्रिक वॉल्ट से सुरक्षित।", 0, "गोपनीयता"),
            TourStepContent("प्रोफ़ाइल, थीम और सहायता", "Google जोड़ें, FiChat Pro प्रबंधित करें, लाइट/डार्क/आउटडोर थीम चुनें और कभी भी टूर दोबारा देखें।", 4, "प्रोफ़ाइल")
        )
        "ar" -> listOf(
            TourStepContent("Mesh دون إنترنت وOnline Pro", "بدّل بين وضع عدم الاتصال (Mesh مجاني دون إنترنت) والاتصال (Cloud Pro العالمي). احفظ الصور مباشرة في المعرض.", 0, "الدردشة"),
            TourStepContent("المستخدمون والأصدقاء", "اكتشف أجهزة BLE Mesh القريبة والحسابات المتصلة. أرسل طلب صداقة أو امسح رمز QR من جهات الاتصال.", 1, "المستخدمون"),
            TourStepContent("خريطة دون إنترنت ورادار", "تتبع مواقع فريقك وإشارات SOS على الخريطة. فعّل مشاركة الموقع من الملف الشخصي.", 2, "الخريطة"),
            TourStepContent("الأدوات وحزمة Pro", "استخدم SOS واللاسلكي وLoRa والبوصلة والارتفاع المباشر وأدوات المشي وحزمة Pro (GPX والبطاقة الطبية والمكرر والخزنة).", 3, "الأدوات"),
            TourStepContent("الخصوصية والأصدقاء وE2EE", "تُفتح الدردشة الخاصة عبر الإنترنت بعد قبول الصداقة، بينما يبقى Mesh المحلي مرنًا مع تشفير E2EE وخزنة بالبصمة.", 0, "الخصوصية"),
            TourStepContent("الملف الشخصي والمظهر والمساعدة", "اربط حساب Google وأدر FiChat Pro واختر مظهر فاتح/داكن/خارجي وأعد الجولة التفاعلية في أي وقت.", 4, "حسابي")
        )
        else -> listOf(
            TourStepContent(
                title = "Offline Mesh & Online Pro",
                description = "Switch between Offline (free Nearby Mesh with no internet) and Online (Pro Global Cloud). Save received photos straight to Gallery.",
                targetTab = 0,
                badgeLabel = "Chats"
            ),
            TourStepContent(
                title = "Nearby Users & Friends",
                description = "Discover nearby BLE Mesh and online accounts. Send friend requests or scan QR codes in Contacts to connect safely.",
                targetTab = 1,
                badgeLabel = "Users"
            ),
            TourStepContent(
                title = "Offline Map & Team Radar",
                description = "Track nearby and cloud-connected team members plus SOS beacons on the map. Enable Auto Share Location in Profile for live updates.",
                targetTab = 2,
                badgeLabel = "Map"
            ),
            TourStepContent(
                title = "Field Tools & Pro Suite",
                description = "Use SOS, Walkie-Talkie, LoRa, live compass & elevation sensors, hiking tools, and Pro Suite (GPX, Medical ID, Repeater, Chat Vault).",
                targetTab = 3,
                badgeLabel = "Tools"
            ),
            TourStepContent(
                title = "Privacy, Friends & E2EE",
                description = "Online private chats unlock once friend requests are accepted, while offline Mesh stays flexible. Protected by automatic E2EE and biometric Chat Vault.",
                targetTab = 0,
                badgeLabel = "Privacy"
            ),
            TourStepContent(
                title = "Profile, Themes & Help",
                description = "Link Google, manage FiChat Pro, pick Light/Dark/Outdoor themes, and replay this interactive tour or check FAQ anytime.",
                targetTab = 4,
                badgeLabel = "Profile"
            )
        )
    }
}
