package com.visentastudio.fichat.ui.localization

data class InAppUpdateStrings(
    val bannerTitle: String,
    val bannerSubtitle: (Int) -> String,
    val bannerSubtitleImmediate: (Int) -> String,
    val updateAction: String,
    val laterAction: String,
    val downloadingProgress: (Int) -> String,
    val readyTitle: String,
    val readySubtitle: String,
    val restartAction: String,
    val checkForUpdatesLabel: String,
    val checkingToast: String,
    val upToDateToast: String,
    val unavailableToast: String
)

fun inAppUpdateStringsFor(languageCode: String): InAppUpdateStrings {
    val lang = LanguageManager.resolveEffectiveCode(languageCode)
    return when (lang) {
        "id" -> InAppUpdateStrings(
            bannerTitle = "Update FiChat tersedia",
            bannerSubtitle = { code -> "Versi baru (build $code) siap diunduh dari Play Store." },
            bannerSubtitleImmediate = { code -> "Pembaruan penting (build $code) disarankan sekarang." },
            updateAction = "Update",
            laterAction = "Nanti",
            downloadingProgress = { pct -> "Mengunduh pembaruan… $pct%" },
            readyTitle = "Pembaruan siap dipasang",
            readySubtitle = "Mulai ulang FiChat untuk menyelesaikan instalasi.",
            restartAction = "Restart",
            checkForUpdatesLabel = "Periksa Pembaruan",
            checkingToast = "Memeriksa pembaruan di Play Store…",
            upToDateToast = "FiChat sudah menggunakan versi terbaru.",
            unavailableToast = "Cek pembaruan hanya tersedia saat online via Play Store."
        )
        "ms" -> InAppUpdateStrings(
            bannerTitle = "Kemas kini FiChat tersedia",
            bannerSubtitle = { code -> "Versi baharu (build $code) sedia dimuat turun." },
            bannerSubtitleImmediate = { code -> "Kemas kini penting (build $code) disyorkan sekarang." },
            updateAction = "Kemas kini",
            laterAction = "Nanti",
            downloadingProgress = { pct -> "Memuat turun kemas kini… $pct%" },
            readyTitle = "Kemas kini sedia dipasang",
            readySubtitle = "Mulakan semula FiChat untuk melengkapkan pemasangan.",
            restartAction = "Mula semula",
            checkForUpdatesLabel = "Semak Kemas Kini",
            checkingToast = "Menyemak kemas kini di Play Store…",
            upToDateToast = "FiChat sudah menggunakan versi terkini.",
            unavailableToast = "Semakan kemas kini hanya tersedia dalam talian melalui Play Store."
        )
        "es" -> InAppUpdateStrings(
            bannerTitle = "Actualización de FiChat disponible",
            bannerSubtitle = { code -> "Nueva versión (build $code) lista en Play Store." },
            bannerSubtitleImmediate = { code -> "Se recomienda instalar la versión importante ($code)." },
            updateAction = "Actualizar",
            laterAction = "Luego",
            downloadingProgress = { pct -> "Descargando actualización… $pct%" },
            readyTitle = "Actualización lista",
            readySubtitle = "Reinicia FiChat para finalizar la instalación.",
            restartAction = "Reiniciar",
            checkForUpdatesLabel = "Buscar actualizaciones",
            checkingToast = "Buscando actualizaciones en Play Store…",
            upToDateToast = "FiChat está actualizado.",
            unavailableToast = "La búsqueda solo está disponible online vía Play Store."
        )
        "pt" -> InAppUpdateStrings(
            bannerTitle = "Atualização do FiChat disponível",
            bannerSubtitle = { code -> "Nova versão (build $code) pronta na Play Store." },
            bannerSubtitleImmediate = { code -> "Atualização importante ($code) recomendada agora." },
            updateAction = "Atualizar",
            laterAction = "Depois",
            downloadingProgress = { pct -> "Baixando atualização… $pct%" },
            readyTitle = "Atualização pronta",
            readySubtitle = "Reinicie o FiChat para concluir a instalação.",
            restartAction = "Reiniciar",
            checkForUpdatesLabel = "Verificar atualizações",
            checkingToast = "Verificando atualizações na Play Store…",
            upToDateToast = "O FiChat já está atualizado.",
            unavailableToast = "Verificação disponível apenas online pela Play Store."
        )
        "fr" -> InAppUpdateStrings(
            bannerTitle = "Mise à jour FiChat disponible",
            bannerSubtitle = { code -> "Nouvelle version (build $code) prête sur le Play Store." },
            bannerSubtitleImmediate = { code -> "Mise à jour importante ($code) recommandée." },
            updateAction = "Mettre à jour",
            laterAction = "Plus tard",
            downloadingProgress = { pct -> "Téléchargement… $pct%" },
            readyTitle = "Mise à jour prête",
            readySubtitle = "Redémarrez FiChat pour terminer l'installation.",
            restartAction = "Redémarrer",
            checkForUpdatesLabel = "Vérifier les mises à jour",
            checkingToast = "Vérification sur le Play Store…",
            upToDateToast = "FiChat est déjà à jour.",
            unavailableToast = "Disponible uniquement en ligne via le Play Store."
        )
        "de" -> InAppUpdateStrings(
            bannerTitle = "FiChat-Update verfügbar",
            bannerSubtitle = { code -> "Neue Version (Build $code) im Play Store bereit." },
            bannerSubtitleImmediate = { code -> "Wichtiges Update (Build $code) wird empfohlen." },
            updateAction = "Aktualisieren",
            laterAction = "Später",
            downloadingProgress = { pct -> "Update wird geladen… $pct%" },
            readyTitle = "Update bereit",
            readySubtitle = "Starte FiChat neu, um das Update abzuschließen.",
            restartAction = "Neustart",
            checkForUpdatesLabel = "Nach Updates suchen",
            checkingToast = "Suche im Play Store nach Updates…",
            upToDateToast = "FiChat ist bereits aktuell.",
            unavailableToast = "Update-Prüfung nur online über den Play Store verfügbar."
        )
        "ru" -> InAppUpdateStrings(
            bannerTitle = "Доступно обновление FiChat",
            bannerSubtitle = { code -> "Новая версия (сборка $code) готова в Play Store." },
            bannerSubtitleImmediate = { code -> "Рекомендуется важное обновление ($code)." },
            updateAction = "Обновить",
            laterAction = "Позже",
            downloadingProgress = { pct -> "Загрузка обновления… $pct%" },
            readyTitle = "Обновление готово",
            readySubtitle = "Перезапустите FiChat для завершения установки.",
            restartAction = "Перезапуск",
            checkForUpdatesLabel = "Проверить обновления",
            checkingToast = "Проверка обновлений в Play Store…",
            upToDateToast = "Установлена последняя версия FiChat.",
            unavailableToast = "Проверка доступна только онлайн через Play Store."
        )
        "tr" -> InAppUpdateStrings(
            bannerTitle = "FiChat güncellemesi mevcut",
            bannerSubtitle = { code -> "Yeni sürüm (yapı $code) Play Store'da hazır." },
            bannerSubtitleImmediate = { code -> "Önemli güncelleme ($code) şimdi öneriliyor." },
            updateAction = "Güncelle",
            laterAction = "Sonra",
            downloadingProgress = { pct -> "Güncelleme indiriliyor… %$pct" },
            readyTitle = "Güncelleme hazır",
            readySubtitle = "Kurulumu tamamlamak için FiChat'i yeniden başlatın.",
            restartAction = "Yeniden başlat",
            checkForUpdatesLabel = "Güncellemeleri kontrol et",
            checkingToast = "Play Store'da güncellemeler kontrol ediliyor…",
            upToDateToast = "FiChat güncel.",
            unavailableToast = "Güncelleme kontrolü yalnızca çevrimiçi Play Store üzerinden yapılır."
        )
        "ar" -> InAppUpdateStrings(
            bannerTitle = "يتوفر تحديث لـ FiChat",
            bannerSubtitle = { code -> "إصدار جديد ($code) جاهز للتنزيل من Play Store." },
            bannerSubtitleImmediate = { code -> "يوصى بتثبيت التحديث المهم ($code) الآن." },
            updateAction = "تحديث",
            laterAction = "لاحقاً",
            downloadingProgress = { pct -> "جارٍ تنزيل التحديث… $pct%" },
            readyTitle = "التحديث جاهز للتثبيت",
            readySubtitle = "أعد تشغيل FiChat لإكمال التثبيت.",
            restartAction = "إعادة تشغيل",
            checkForUpdatesLabel = "التحقق من التحديثات",
            checkingToast = "جارٍ التحقق من التحديثات في Play Store…",
            upToDateToast = "لديك أحدث إصدار من FiChat.",
            unavailableToast = "يتوفر التحقق فقط عند الاتصال عبر Play Store."
        )
        "th" -> InAppUpdateStrings(
            bannerTitle = "มีอัปเดต FiChat ใหม่",
            bannerSubtitle = { code -> "เวอร์ชันใหม่ ($code) พร้อมให้ดาวน์โหลดบน Play Store" },
            bannerSubtitleImmediate = { code -> "แนะนำให้อัปเดตเวอร์ชันสำคัญ ($code) ทันที" },
            updateAction = "อัปเดต",
            laterAction = "ภายหลัง",
            downloadingProgress = { pct -> "กำลังดาวน์โหลดอัปเดต… $pct%" },
            readyTitle = "อัปเดตพร้อมติดตั้งแล้ว",
            readySubtitle = "รีสตาร์ท FiChat เพื่อติดตั้งให้เสร็จสมบูรณ์",
            restartAction = "รีสตาร์ท",
            checkForUpdatesLabel = "ตรวจสอบอัปเดต",
            checkingToast = "กำลังตรวจสอบอัปเดตบน Play Store…",
            upToDateToast = "FiChat เป็นเวอร์ชันล่าสุดแล้ว",
            unavailableToast = "ตรวจสอบอัปเดตได้เฉพาะเมื่อออนไลน์ผ่าน Play Store"
        )
        "vi" -> InAppUpdateStrings(
            bannerTitle = "Đã có bản cập nhật FiChat",
            bannerSubtitle = { code -> "Phiên bản mới (build $code) sẵn sàng trên Play Store." },
            bannerSubtitleImmediate = { code -> "Khuyến nghị cập nhật quan trọng ($code) ngay." },
            updateAction = "Cập nhật",
            laterAction = "Để sau",
            downloadingProgress = { pct -> "Đang tải bản cập nhật… $pct%" },
            readyTitle = "Bản cập nhật đã sẵn sàng",
            readySubtitle = "Khởi động lại FiChat để hoàn tất cài đặt.",
            restartAction = "Khởi động lại",
            checkForUpdatesLabel = "Kiểm tra cập nhật",
            checkingToast = "Đang kiểm tra trên Play Store…",
            upToDateToast = "FiChat đã là phiên bản mới nhất.",
            unavailableToast = "Chỉ khả dụng khi trực tuyến qua Play Store."
        )
        "hi" -> InAppUpdateStrings(
            bannerTitle = "FiChat अपडेट उपलब्ध है",
            bannerSubtitle = { code -> "नया संस्करण (बिल्ड $code) Play Store पर तैयार है।" },
            bannerSubtitleImmediate = { code -> "महत्वपूर्ण अपडेट ($code) अभी इंस्टॉल करने की सलाह दी जाती है।" },
            updateAction = "अपडेट",
            laterAction = "बाद में",
            downloadingProgress = { pct -> "अपडेट डाउनलोड हो रहा है… $pct%" },
            readyTitle = "अपडेट इंस्टॉल करने के लिए तैयार",
            readySubtitle = "इंस्टॉलेशन पूरा करने के लिए FiChat रीस्टार्ट करें।",
            restartAction = "रीस्टार्ट",
            checkForUpdatesLabel = "अपडेट जांचें",
            checkingToast = "Play Store पर अपडेट जांचे जा रहे हैं…",
            upToDateToast = "FiChat नवीनतम संस्करण पर है।",
            unavailableToast = "अपडेट जांच केवल Play Store के माध्यम से ऑनलाइन उपलब्ध है।"
        )
        "zh" -> InAppUpdateStrings(
            bannerTitle = "FiChat 有新版本可用",
            bannerSubtitle = { code -> "新版本（构建 $code）已在 Play 商店就绪。" },
            bannerSubtitleImmediate = { code -> "建议立即安装重要更新（$code）。" },
            updateAction = "更新",
            laterAction = "稍后",
            downloadingProgress = { pct -> "正在下载更新… $pct%" },
            readyTitle = "更新已就绪",
            readySubtitle = "重启 FiChat 以完成安装。",
            restartAction = "重启",
            checkForUpdatesLabel = "检查更新",
            checkingToast = "正在 Play 商店检查更新…",
            upToDateToast = "FiChat 已是最新版本。",
            unavailableToast = "仅在联网且通过 Play 商店安装时可检查更新。"
        )
        "ja" -> InAppUpdateStrings(
            bannerTitle = "FiChat のアップデートがあります",
            bannerSubtitle = { code -> "新バージョン（ビルド $code）が Play ストアで入手可能です。" },
            bannerSubtitleImmediate = { code -> "重要なアップデート（$code）を今すぐ推奨します。" },
            updateAction = "更新",
            laterAction = "後で",
            downloadingProgress = { pct -> "アップデートをダウンロード中… $pct%" },
            readyTitle = "アップデートの準備完了",
            readySubtitle = "FiChat を再起動してインストールを完了してください。",
            restartAction = "再起動",
            checkForUpdatesLabel = "アップデートを確認",
            checkingToast = "Play ストアでアップデートを確認中…",
            upToDateToast = "FiChat は最新バージョンです。",
            unavailableToast = "オンラインかつ Play ストア経由でのみ確認できます。"
        )
        "ko" -> InAppUpdateStrings(
            bannerTitle = "FiChat 업데이트 가능",
            bannerSubtitle = { code -> "새 버전(빌드 $code)을 Play 스토어에서 받을 수 있습니다." },
            bannerSubtitleImmediate = { code -> "중요 업데이트($code)를 지금 설치하는 것이 좋습니다." },
            updateAction = "업데이트",
            laterAction = "나중에",
            downloadingProgress = { pct -> "업데이트 다운로드 중… $pct%" },
            readyTitle = "업데이트 설치 준비 완료",
            readySubtitle = "설치를 완료하려면 FiChat을 다시 시작하세요.",
            restartAction = "다시 시작",
            checkForUpdatesLabel = "업데이트 확인",
            checkingToast = "Play 스토어에서 업데이트 확인 중…",
            upToDateToast = "FiChat이 최신 버전입니다.",
            unavailableToast = "Play 스토어를 통해 온라인 상태에서만 확인할 수 있습니다."
        )
        else -> InAppUpdateStrings(
            bannerTitle = "FiChat update available",
            bannerSubtitle = { code -> "New version (build $code) is ready on Google Play." },
            bannerSubtitleImmediate = { code -> "Important update (build $code) is recommended now." },
            updateAction = "Update",
            laterAction = "Later",
            downloadingProgress = { pct -> "Downloading update… $pct%" },
            readyTitle = "Update ready to install",
            readySubtitle = "Restart FiChat to finish installing.",
            restartAction = "Restart",
            checkForUpdatesLabel = "Check for Updates",
            checkingToast = "Checking Google Play for updates…",
            upToDateToast = "FiChat is up to date.",
            unavailableToast = "Update check is only available online via Google Play."
        )
    }
}
