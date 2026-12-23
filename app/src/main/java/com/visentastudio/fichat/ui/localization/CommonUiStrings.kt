package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class CommonUiStrings(
    val signedInAs: (String) -> String,
    val authFailed: (String) -> String,
    val googleSignInFailed: (String) -> String,
    val openBluetoothSettings: String,
    val openLocationSettings: String,
    val idCopied: (String) -> String,
    val messageCopied: String,
    val uidCopied: (String) -> String,
    val cloudRtdbStatus: (String) -> String,
    val tourRestarted: String,
    val browserOpenError: String,
    val noEmailClient: String,
    val premiumDialogTitle: String,
    val premiumDialogBody: String,
    val premiumDialogUpgrade: String
)

val LocalCommonUiStrings = staticCompositionLocalOf {
    commonUiStringsFor("en")
}

fun commonUiStringsFor(savedLanguageCode: String): CommonUiStrings {
    return when (LanguageManager.resolveEffectiveCode(savedLanguageCode)) {
        "id" -> CommonUiStrings(
            signedInAs = { name -> "Masuk sebagai $name" },
            authFailed = { msg -> "Autentikasi Firebase gagal: $msg" },
            googleSignInFailed = { msg -> "Login Google gagal: $msg" },
            openBluetoothSettings = "Buka Pengaturan > Bluetooth untuk menyalakan Bluetooth",
            openLocationSettings = "Buka Pengaturan > Lokasi untuk menyalakan GPS",
            idCopied = { id -> "ID disalin: $id" },
            messageCopied = "Pesan disalin",
            uidCopied = { uid -> "UID disalin: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Panduan interaktif dimulai ulang!",
            browserOpenError = "Tidak dapat membuka browser",
            noEmailClient = "Aplikasi email tidak ditemukan. Membuka halaman bantuan...",
            premiumDialogTitle = "Fitur Premium FiChat",
            premiumDialogBody = "Pengiriman foto, pesan suara, lokasi, dan dokumen hanya tersedia untuk Obrolan Mesh Offline pada paket FiChat Plus.",
            premiumDialogUpgrade = "Upgrade ke FiChat Plus"
        )
        "ms" -> CommonUiStrings(
            signedInAs = { name -> "Log masuk sebagai $name" },
            authFailed = { msg -> "Pengesahan Firebase gagal: $msg" },
            googleSignInFailed = { msg -> "Log masuk Google gagal: $msg" },
            openBluetoothSettings = "Buka Tetapan > Bluetooth untuk menghidupkan Bluetooth",
            openLocationSettings = "Buka Tetapan > Lokasi untuk menghidupkan GPS",
            idCopied = { id -> "ID disalin: $id" },
            messageCopied = "Mesej disalin",
            uidCopied = { uid -> "UID disalin: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Panduan interaktif dimulakan semula!",
            browserOpenError = "Tidak dapat membuka pelayar",
            noEmailClient = "Aplikasi e-mel tidak ditemui. Membuka halaman sokongan...",
            premiumDialogTitle = "Ciri Premium FiChat",
            premiumDialogBody = "Penghantaran foto, mesej suara, lokasi dan dokumen hanya tersedia untuk Sembang Mesh Luar Talian dalam pelan FiChat Plus.",
            premiumDialogUpgrade = "Naik taraf ke FiChat Plus"
        )
        "es" -> CommonUiStrings(
            signedInAs = { name -> "Sesión iniciada como $name" },
            authFailed = { msg -> "Falló la autenticación de Firebase: $msg" },
            googleSignInFailed = { msg -> "Error al iniciar sesión con Google: $msg" },
            openBluetoothSettings = "Abre Ajustes > Bluetooth para activar el Bluetooth",
            openLocationSettings = "Abre Ajustes > Ubicación para activar el GPS",
            idCopied = { id -> "ID copiado: $id" },
            messageCopied = "Mensaje copiado",
            uidCopied = { uid -> "UID copiado: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "¡Recorrido interactivo reiniciado!",
            browserOpenError = "No se pudo abrir el navegador",
            noEmailClient = "No se encontró cliente de correo. Abriendo soporte web...",
            premiumDialogTitle = "Función Premium de FiChat",
            premiumDialogBody = "Enviar fotos, notas de voz, ubicación y documentos solo está disponible para el Chat Mesh sin conexión en FiChat Plus.",
            premiumDialogUpgrade = "Mejorar a FiChat Plus"
        )
        "pt" -> CommonUiStrings(
            signedInAs = { name -> "Conectado como $name" },
            authFailed = { msg -> "Falha na autenticação Firebase: $msg" },
            googleSignInFailed = { msg -> "Falha no login Google: $msg" },
            openBluetoothSettings = "Abra Configurações > Bluetooth para ativar o Bluetooth",
            openLocationSettings = "Abra Configurações > Localização para ativar o GPS",
            idCopied = { id -> "ID copiado: $id" },
            messageCopied = "Mensagem copiada",
            uidCopied = { uid -> "UID copiado: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Tour interativo reiniciado!",
            browserOpenError = "Não foi possível abrir o navegador",
            noEmailClient = "Nenhum app de e-mail encontrado. Abrindo suporte web...",
            premiumDialogTitle = "Recurso Premium FiChat",
            premiumDialogBody = "Envio de fotos, notas de voz, localização e documentos está disponível apenas no Chat Mesh Offline no FiChat Plus.",
            premiumDialogUpgrade = "Atualizar para FiChat Plus"
        )
        "fr" -> CommonUiStrings(
            signedInAs = { name -> "Connecté en tant que $name" },
            authFailed = { msg -> "Échec de l'authentification Firebase : $msg" },
            googleSignInFailed = { msg -> "Échec de connexion Google : $msg" },
            openBluetoothSettings = "Ouvrez Paramètres > Bluetooth pour activer le Bluetooth",
            openLocationSettings = "Ouvrez Paramètres > Localisation pour activer le GPS",
            idCopied = { id -> "ID copié : $id" },
            messageCopied = "Message copié",
            uidCopied = { uid -> "UID copié : $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB : $status" },
            tourRestarted = "Visite interactive relancée !",
            browserOpenError = "Impossible d'ouvrir le navigateur",
            noEmailClient = "Aucun client e-mail trouvé. Ouverture du support web...",
            premiumDialogTitle = "Fonction Premium FiChat",
            premiumDialogBody = "L'envoi de photos, notes vocales, position et documents est réservé au Chat Mesh hors ligne avec FiChat Plus.",
            premiumDialogUpgrade = "Passer à FiChat Plus"
        )
        "de" -> CommonUiStrings(
            signedInAs = { name -> "Angemeldet als $name" },
            authFailed = { msg -> "Firebase-Authentifizierung fehlgeschlagen: $msg" },
            googleSignInFailed = { msg -> "Google-Anmeldung fehlgeschlagen: $msg" },
            openBluetoothSettings = "Öffne Einstellungen > Bluetooth, um Bluetooth einzuschalten",
            openLocationSettings = "Öffne Einstellungen > Standort, um GPS einzuschalten",
            idCopied = { id -> "ID kopiert: $id" },
            messageCopied = "Nachricht kopiert",
            uidCopied = { uid -> "UID kopiert: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Interaktive Tour neu gestartet!",
            browserOpenError = "Browser konnte nicht geöffnet werden",
            noEmailClient = "Kein E-Mail-Client gefunden. Öffne Web-Support...",
            premiumDialogTitle = "FiChat Premium-Funktion",
            premiumDialogBody = "Das Senden von Fotos, Sprachnachrichten, Standort und Dokumenten ist im Offline-Mesh-Chat mit FiChat Plus verfügbar.",
            premiumDialogUpgrade = "Auf FiChat Plus upgraden"
        )
        "ru" -> CommonUiStrings(
            signedInAs = { name -> "Вход выполнен: $name" },
            authFailed = { msg -> "Ошибка аутентификации Firebase: $msg" },
            googleSignInFailed = { msg -> "Ошибка входа Google: $msg" },
            openBluetoothSettings = "Откройте Настройки > Bluetooth, чтобы включить Bluetooth",
            openLocationSettings = "Откройте Настройки > Геоданные, чтобы включить GPS",
            idCopied = { id -> "ID скопирован: $id" },
            messageCopied = "Сообщение скопировано",
            uidCopied = { uid -> "UID скопирован: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Интерактивный тур перезапущен!",
            browserOpenError = "Не удалось открыть браузер",
            noEmailClient = "Почтовое приложение не найдено. Открываем веб-поддержку...",
            premiumDialogTitle = "Премиум-функция FiChat",
            premiumDialogBody = "Отправка фото, голосовых сообщений, геолокации и документов доступна в офлайн Mesh-чате с подпиской FiChat Plus.",
            premiumDialogUpgrade = "Перейти на FiChat Plus"
        )
        "tr" -> CommonUiStrings(
            signedInAs = { name -> "$name olarak giriş yapıldı" },
            authFailed = { msg -> "Firebase kimlik doğrulaması başarısız: $msg" },
            googleSignInFailed = { msg -> "Google girişi başarısız: $msg" },
            openBluetoothSettings = "Bluetooth'u açmak için Ayarlar > Bluetooth'u açın",
            openLocationSettings = "GPS'i açmak için Ayarlar > Konum'u açın",
            idCopied = { id -> "ID kopyalandı: $id" },
            messageCopied = "Mesaj kopyalandı",
            uidCopied = { uid -> "UID kopyalandı: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Etkileşimli tur yeniden başlatıldı!",
            browserOpenError = "Tarayıcı açılamadı",
            noEmailClient = "E-posta uygulaması bulunamadı. Destek sayfası açılıyor...",
            premiumDialogTitle = "FiChat Premium Özelliği",
            premiumDialogBody = "Fotoğraf, sesli mesaj, konum ve belge gönderimi yalnızca FiChat Plus ile Çevrimdışı Mesh Sohbette kullanılabilir.",
            premiumDialogUpgrade = "FiChat Plus'a Yükselt"
        )
        "zh" -> CommonUiStrings(
            signedInAs = { name -> "已登录：$name" },
            authFailed = { msg -> "Firebase 身份验证失败：$msg" },
            googleSignInFailed = { msg -> "Google 登录失败：$msg" },
            openBluetoothSettings = "请前往设置 > 蓝牙以开启蓝牙",
            openLocationSettings = "请前往设置 > 位置信息以开启 GPS",
            idCopied = { id -> "已复制 ID：$id" },
            messageCopied = "消息已复制",
            uidCopied = { uid -> "已复制 UID：$uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB：$status" },
            tourRestarted = "交互式引导已重新开始！",
            browserOpenError = "无法打开浏览器",
            noEmailClient = "未找到邮件应用，正在打开网页支持...",
            premiumDialogTitle = "FiChat 高级功能",
            premiumDialogBody = "发送照片、语音消息、位置和文档仅在 FiChat Plus 的离线 Mesh 聊天中可用。",
            premiumDialogUpgrade = "升级到 FiChat Plus"
        )
        "ja" -> CommonUiStrings(
            signedInAs = { name -> "${name}としてサインインしました" },
            authFailed = { msg -> "Firebase 認証に失敗しました: $msg" },
            googleSignInFailed = { msg -> "Google サインインに失敗しました: $msg" },
            openBluetoothSettings = "設定 > Bluetooth を開いて Bluetooth をオンにしてください",
            openLocationSettings = "設定 > 位置情報 を開いて GPS をオンにしてください",
            idCopied = { id -> "IDをコピーしました: $id" },
            messageCopied = "メッセージをコピーしました",
            uidCopied = { uid -> "UIDをコピーしました: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "インタラクティブガイドを再開しました！",
            browserOpenError = "ブラウザを開けませんでした",
            noEmailClient = "メールアプリが見つかりません。サポートページを開いています...",
            premiumDialogTitle = "FiChat プレミアム機能",
            premiumDialogBody = "写真、ボイスメッセージ、位置情報、書類の送信は FiChat Plus のオフラインメッシュチャットでのみ利用できます。",
            premiumDialogUpgrade = "FiChat Plus にアップグレード"
        )
        "ko" -> CommonUiStrings(
            signedInAs = { name -> "${name}(으)로 로그인됨" },
            authFailed = { msg -> "Firebase 인증 실패: $msg" },
            googleSignInFailed = { msg -> "Google 로그인 실패: $msg" },
            openBluetoothSettings = "설정 > 블루투스에서 블루투스를 켜세요",
            openLocationSettings = "설정 > 위치에서 GPS를 켜세요",
            idCopied = { id -> "ID 복사됨: $id" },
            messageCopied = "메시지 복사됨",
            uidCopied = { uid -> "UID 복사됨: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "대화형 가이드가 다시 시작되었습니다!",
            browserOpenError = "브라우저를 열 수 없습니다",
            noEmailClient = "이메일 앱을 찾을 수 없습니다. 지원 웹페이지를 엽니다...",
            premiumDialogTitle = "FiChat 프리미엄 기능",
            premiumDialogBody = "사진, 음성 메시지, 위치, 문서 전송은 FiChat Plus의 오프라인 메시 채팅에서만 이용할 수 있습니다.",
            premiumDialogUpgrade = "FiChat Plus로 업그레이드"
        )
        "th" -> CommonUiStrings(
            signedInAs = { name -> "ลงชื่อเข้าใช้ในชื่อ $name" },
            authFailed = { msg -> "การยืนยันตัวตน Firebase ล้มเหลว: $msg" },
            googleSignInFailed = { msg -> "ลงชื่อเข้าใช้ Google ล้มเหลว: $msg" },
            openBluetoothSettings = "เปิด การตั้งค่า > บลูทูธ เพื่อเปิดใช้งานบลูทูธ",
            openLocationSettings = "เปิด การตั้งค่า > ตำแหน่ง เพื่อเปิดใช้งาน GPS",
            idCopied = { id -> "คัดลอก ID แล้ว: $id" },
            messageCopied = "คัดลอกข้อความแล้ว",
            uidCopied = { uid -> "คัดลอก UID แล้ว: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "เริ่มทัวร์แนะนำใหม่แล้ว!",
            browserOpenError = "ไม่สามารถเปิดเบราว์เซอร์ได้",
            noEmailClient = "ไม่พบแอปอีเมล กำลังเปิดหน้าช่วยเหลือ...",
            premiumDialogTitle = "ฟีเจอร์พรีเมียม FiChat",
            premiumDialogBody = "การส่งรูปภาพ ข้อความเสียง ตำแหน่ง และเอกสาร ใช้ได้เฉพาะแชตเมชออฟไลน์ในแพ็กเกจ FiChat Plus เท่านั้น",
            premiumDialogUpgrade = "อัปเกรดเป็น FiChat Plus"
        )
        "vi" -> CommonUiStrings(
            signedInAs = { name -> "Đã đăng nhập với tên $name" },
            authFailed = { msg -> "Xác thực Firebase thất bại: $msg" },
            googleSignInFailed = { msg -> "Đăng nhập Google thất bại: $msg" },
            openBluetoothSettings = "Mở Cài đặt > Bluetooth để bật Bluetooth",
            openLocationSettings = "Mở Cài đặt > Vị trí để bật GPS",
            idCopied = { id -> "Đã sao chép ID: $id" },
            messageCopied = "Đã sao chép tin nhắn",
            uidCopied = { uid -> "Đã sao chép UID: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Đã khởi động lại hướng dẫn tương tác!",
            browserOpenError = "Không thể mở trình duyệt",
            noEmailClient = "Không tìm thấy ứng dụng email. Đang mở trang hỗ trợ...",
            premiumDialogTitle = "Tính năng Cao cấp FiChat",
            premiumDialogBody = "Gửi ảnh, tin nhắn thoại, vị trí và tài liệu chỉ khả dụng cho Chat Mesh Ngoại tuyến trong gói FiChat Plus.",
            premiumDialogUpgrade = "Nâng cấp lên FiChat Plus"
        )
        "hi" -> CommonUiStrings(
            signedInAs = { name -> "$name के रूप में साइन इन किया गया" },
            authFailed = { msg -> "Firebase प्रमाणीकरण विफल: $msg" },
            googleSignInFailed = { msg -> "Google साइन-इन विफल: $msg" },
            openBluetoothSettings = "Bluetooth चालू करने के लिए सेटिंग्स > Bluetooth खोलें",
            openLocationSettings = "GPS चालू करने के लिए सेटिंग्स > स्थान खोलें",
            idCopied = { id -> "ID कॉपी की गई: $id" },
            messageCopied = "संदेश कॉपी किया गया",
            uidCopied = { uid -> "UID कॉपी किया गया: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "इंटरैक्टिव टूर फिर से शुरू हुआ!",
            browserOpenError = "ब्राउज़र नहीं खुल सका",
            noEmailClient = "ईमेल ऐप नहीं मिला। सहायता वेब खोल रहे हैं...",
            premiumDialogTitle = "FiChat प्रीमियम सुविधा",
            premiumDialogBody = "फ़ोटो, वॉइस नोट, स्थान और दस्तावेज़ भेजना केवल FiChat Plus में ऑफ़लाइन मेश चैट के लिए उपलब्ध है।",
            premiumDialogUpgrade = "FiChat Plus में अपग्रेड करें"
        )
        "ar" -> CommonUiStrings(
            signedInAs = { name -> "تم تسجيل الدخول باسم $name" },
            authFailed = { msg -> "فشل التحقق عبر Firebase: $msg" },
            googleSignInFailed = { msg -> "فشل تسجيل الدخول عبر Google: $msg" },
            openBluetoothSettings = "افتح الإعدادات > البلوتوث لتشغيل البلوتوث",
            openLocationSettings = "افتح الإعدادات > الموقع لتشغيل GPS",
            idCopied = { id -> "تم نسخ المعرف: $id" },
            messageCopied = "تم نسخ الرسالة",
            uidCopied = { uid -> "تم نسخ UID: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "تمت إعادة تشغيل الجولة التفاعلية!",
            browserOpenError = "تعذر فتح المتصفح",
            noEmailClient = "لم يتم العثور على تطبيق بريد. جارٍ فتح الدعم عبر الويب...",
            premiumDialogTitle = "ميزة FiChat بريميوم",
            premiumDialogBody = "إرسال الصور والرسائل الصوتية والموقع والمستندات متاح فقط لدردشة Mesh دون اتصال ضمن FiChat Plus.",
            premiumDialogUpgrade = "الترقية إلى FiChat Plus"
        )
        else -> CommonUiStrings(
            signedInAs = { name -> "Signed in as $name" },
            authFailed = { msg -> "Firebase Auth failed: $msg" },
            googleSignInFailed = { msg -> "Google Sign-In failed: $msg" },
            openBluetoothSettings = "Open Settings > Bluetooth to turn on Bluetooth",
            openLocationSettings = "Open Settings > Location to turn on GPS",
            idCopied = { id -> "ID copied: $id" },
            messageCopied = "Message copied",
            uidCopied = { uid -> "UID copied: $uid" },
            cloudRtdbStatus = { status -> "Cloud RTDB: $status" },
            tourRestarted = "Interactive tour restarted!",
            browserOpenError = "Could not open browser",
            noEmailClient = "No email client found. Opening support web...",
            premiumDialogTitle = "FiChat Premium Feature",
            premiumDialogBody = "Sending photos, voice notes, location, and documents is available for Offline Mesh Chat on the FiChat Plus plan.",
            premiumDialogUpgrade = "Upgrade to FiChat Plus"
        )
    }
}
