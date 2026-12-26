package com.visentastudio.fichat.ui.localization

data class RewardedAdStrings(
    val watchAdCta: String,
    val watchAdLoading: String,
    val watchAdSubtitle: String,
    val rewardEarnedToast: String,
    val adUnavailableToast: String,
    val adFailedToast: String,
    val rewardedPassActiveLabel: String,
    val extendPassCta: String,
    val dailyLimitReached: String,
    val dailyLimitToast: String,
    val orDivider: String
) {
    fun formatRemaining(remainingMs: Long): String {
        val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    fun quotaLine(remaining: Int, max: Int, languageCode: String): String {
        return when (LanguageManager.resolveEffectiveCode(languageCode)) {
            "id" -> "Sisa hari ini: $remaining/$max • $watchAdSubtitle"
            "ms" -> "Baki hari ini: $remaining/$max • $watchAdSubtitle"
            "es" -> "Restante hoy: $remaining/$max • $watchAdSubtitle"
            "pt" -> "Restante hoje: $remaining/$max • $watchAdSubtitle"
            "fr" -> "Restant aujourd'hui : $remaining/$max • $watchAdSubtitle"
            "de" -> "Heute übrig: $remaining/$max • $watchAdSubtitle"
            "ru" -> "Осталось сегодня: $remaining/$max • $watchAdSubtitle"
            "tr" -> "Bugün kalan: $remaining/$max • $watchAdSubtitle"
            "zh" -> "今日剩余：$remaining/$max • $watchAdSubtitle"
            "ja" -> "本日の残り：$remaining/$max • $watchAdSubtitle"
            "ko" -> "오늘 남은 횟수: $remaining/$max • $watchAdSubtitle"
            "th" -> "เหลือวันนี้: $remaining/$max • $watchAdSubtitle"
            "vi" -> "Còn lại hôm nay: $remaining/$max • $watchAdSubtitle"
            "hi" -> "आज शेष: $remaining/$max • $watchAdSubtitle"
            "ar" -> "المتبقي اليوم: $remaining/$max • $watchAdSubtitle"
            else -> "Left today: $remaining/$max • $watchAdSubtitle"
        }
    }
}

fun rewardedAdStringsFor(languageCode: String): RewardedAdStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> RewardedAdStrings(
            watchAdCta = "Tonton Iklan • Gratis 2 Jam Pro",
            watchAdLoading = "Menyiapkan iklan...",
            watchAdSubtitle = "Opsional. Tidak ada pop-up & SOS/Mesh tetap gratis.",
            rewardEarnedToast = "FiChat Pro Pass aktif selama 2 jam!",
            adUnavailableToast = "Iklan belum tersedia (cek koneksi internet). Coba lagi sebentar.",
            adFailedToast = "Gagal menampilkan iklan. Silakan coba lagi.",
            rewardedPassActiveLabel = "Pro Pass Iklan Aktif",
            extendPassCta = "Tonton Iklan • +2 Jam",
            dailyLimitReached = "Batas harian tercapai (coba lagi besok)",
            dailyLimitToast = "Batas 2x iklan hari ini sudah tercapai. Coba lagi besok atau berlangganan Pro.",
            orDivider = "ATAU"
        )
        "ms" -> RewardedAdStrings(
            watchAdCta = "Tonton Iklan • Percuma 2 Jam Pro",
            watchAdLoading = "Menyediakan iklan...",
            watchAdSubtitle = "Pilihan. Tiada pop-up & SOS/Mesh kekal percuma.",
            rewardEarnedToast = "FiChat Pro Pass aktif selama 2 jam!",
            adUnavailableToast = "Iklan belum tersedia (semak sambungan internet). Cuba sebentar lagi.",
            adFailedToast = "Gagal memaparkan iklan. Sila cuba lagi.",
            rewardedPassActiveLabel = "Pro Pass Iklan Aktif",
            extendPassCta = "Tonton Iklan • +2 Jam",
            dailyLimitReached = "Had harian dicapai (cuba lagi esok)",
            dailyLimitToast = "Had 2x iklan hari ini telah dicapai. Cuba lagi esok atau langgan Pro.",
            orDivider = "ATAU"
        )
        "es" -> RewardedAdStrings(
            watchAdCta = "Ver anuncio • 2h Pro gratis",
            watchAdLoading = "Cargando anuncio...",
            watchAdSubtitle = "Opcional. Sin ventanas emergentes y SOS/Mesh sigue gratis.",
            rewardEarnedToast = "¡Pase FiChat Pro activo por 2 horas!",
            adUnavailableToast = "El anuncio no está listo (revisa tu conexión). Inténtalo en un momento.",
            adFailedToast = "No se pudo mostrar el anuncio. Inténtalo de nuevo.",
            rewardedPassActiveLabel = "Pase Pro por anuncio activo",
            extendPassCta = "Ver anuncio • +2h",
            dailyLimitReached = "Límite diario alcanzado (vuelve mañana)",
            dailyLimitToast = "Alcanzaste el límite de 2 anuncios hoy. Vuelve mañana o suscríbete a Pro.",
            orDivider = "O"
        )
        "pt" -> RewardedAdStrings(
            watchAdCta = "Ver anúncio • 2h Pro grátis",
            watchAdLoading = "Carregando anúncio...",
            watchAdSubtitle = "Opcional. Sem pop-ups e SOS/Mesh continua grátis.",
            rewardEarnedToast = "Passe FiChat Pro ativo por 2 horas!",
            adUnavailableToast = "Anúncio indisponível (verifique a internet). Tente novamente em breve.",
            adFailedToast = "Não foi possível exibir o anúncio. Tente novamente.",
            rewardedPassActiveLabel = "Passe Pro por anúncio ativo",
            extendPassCta = "Ver anúncio • +2h",
            dailyLimitReached = "Limite diário atingido (tente amanhã)",
            dailyLimitToast = "Você atingiu o limite de 2 anúncios hoje. Tente amanhã ou assine o Pro.",
            orDivider = "OU"
        )
        "fr" -> RewardedAdStrings(
            watchAdCta = "Voir une pub • 2h Pro gratuit",
            watchAdLoading = "Chargement de la pub...",
            watchAdSubtitle = "Optionnel. Sans pop-up et SOS/Mesh reste gratuit.",
            rewardEarnedToast = "Pass FiChat Pro activé pour 2 heures !",
            adUnavailableToast = "Publicité indisponible (vérifiez votre connexion). Réessayez bientôt.",
            adFailedToast = "Impossible d'afficher la publicité. Veuillez réessayer.",
            rewardedPassActiveLabel = "Pass Pro pub actif",
            extendPassCta = "Voir une pub • +2h",
            dailyLimitReached = "Limite quotidienne atteinte (réessayez demain)",
            dailyLimitToast = "Limite de 2 pubs aujourd'hui atteinte. Revenez demain ou passez à Pro.",
            orDivider = "OU"
        )
        "de" -> RewardedAdStrings(
            watchAdCta = "Werbung ansehen • 2 Std. Pro gratis",
            watchAdLoading = "Werbung wird geladen...",
            watchAdSubtitle = "Optional. Keine Pop-ups & SOS/Mesh bleibt kostenlos.",
            rewardEarnedToast = "FiChat Pro-Pass für 2 Stunden aktiviert!",
            adUnavailableToast = "Werbung nicht verfügbar (Internet prüfen). Bitte kurz warten.",
            adFailedToast = "Werbung konnte nicht angezeigt werden. Bitte erneut versuchen.",
            rewardedPassActiveLabel = "Werbe-Pro-Pass aktiv",
            extendPassCta = "Werbung ansehen • +2 Std.",
            dailyLimitReached = "Tageslimit erreicht (morgen wieder)",
            dailyLimitToast = "Heutiges Limit von 2 Werbeanzeigen erreicht. Morgen wieder oder Pro abonnieren.",
            orDivider = "ODER"
        )
        "ru" -> RewardedAdStrings(
            watchAdCta = "Смотреть рекламу • 2 ч Pro бесплатно",
            watchAdLoading = "Загрузка рекламы...",
            watchAdSubtitle = "По желанию. Без всплывающих окон; SOS/Mesh всегда бесплатно.",
            rewardEarnedToast = "Pro-пропуск FiChat активирован на 2 часа!",
            adUnavailableToast = "Реклама пока недоступна (проверьте интернет). Повторите позже.",
            adFailedToast = "Не удалось показать рекламу. Попробуйте снова.",
            rewardedPassActiveLabel = "Pro-пропуск за рекламу активен",
            extendPassCta = "Смотреть рекламу • +2 ч",
            dailyLimitReached = "Дневной лимит исчерпан (попробуйте завтра)",
            dailyLimitToast = "Лимит 2 просмотров на сегодня исчерпан. Попробуйте завтра или оформите Pro.",
            orDivider = "ИЛИ"
        )
        "tr" -> RewardedAdStrings(
            watchAdCta = "Reklam İzle • 2 Saat Ücretsiz Pro",
            watchAdLoading = "Reklam yükleniyor...",
            watchAdSubtitle = "İsteğe bağlı. Açılır reklam yok; SOS/Mesh ücretsiz kalır.",
            rewardEarnedToast = "FiChat Pro Pass 2 saatliğine açıldı!",
            adUnavailableToast = "Reklam henüz hazır değil (internetinizi kontrol edin). Birazdan tekrar deneyin.",
            adFailedToast = "Reklam gösterilemedi. Lütfen tekrar deneyin.",
            rewardedPassActiveLabel = "Ödüllü Pro Pass Aktif",
            extendPassCta = "Reklam İzle • +2 Saat",
            dailyLimitReached = "Günlük limite ulaşıldı (yarın tekrar deneyin)",
            dailyLimitToast = "Bugünkü 2 reklam limitine ulaşıldı. Yarın tekrar deneyin veya Pro'ya abone olun.",
            orDivider = "VEYA"
        )
        "zh" -> RewardedAdStrings(
            watchAdCta = "观看广告 • 免费 2 小时 Pro",
            watchAdLoading = "正在加载广告...",
            watchAdSubtitle = "可选功能。无弹窗广告，SOS/Mesh 永久免费。",
            rewardEarnedToast = "FiChat Pro 通行证已激活 2 小时！",
            adUnavailableToast = "广告暂未就绪（请检查网络连接），请稍后重试。",
            adFailedToast = "无法展示广告，请重试。",
            rewardedPassActiveLabel = "广告 Pro 通行证已激活",
            extendPassCta = "观看广告 • +2 小时",
            dailyLimitReached = "已达今日上限（明天再试）",
            dailyLimitToast = "今日 2 次广告上限已用完，请明天再试或订阅 Pro。",
            orDivider = "或"
        )
        "ja" -> RewardedAdStrings(
            watchAdCta = "広告を見る • 2時間Pro無料",
            watchAdLoading = "広告を読み込み中...",
            watchAdSubtitle = "任意。ポップアップなし・SOS/Meshは常に無料です。",
            rewardEarnedToast = "FiChat Proパスが2時間有効になりました！",
            adUnavailableToast = "広告を準備できていません（接続を確認してください）。少ししてからお試しください。",
            adFailedToast = "広告を表示できませんでした。もう一度お試しください。",
            rewardedPassActiveLabel = "リワードProパス有効",
            extendPassCta = "広告を見る • +2時間",
            dailyLimitReached = "本日の上限に達しました（明日お試しください）",
            dailyLimitToast = "本日の2回の上限に達しました。明日お試しいただくかProに登録してください。",
            orDivider = "または"
        )
        "ko" -> RewardedAdStrings(
            watchAdCta = "광고 보기 • 2시간 Pro 무료",
            watchAdLoading = "광고 불러오는 중...",
            watchAdSubtitle = "선택 사항. 팝업 없음 & SOS/Mesh는 계속 무료입니다.",
            rewardEarnedToast = "FiChat Pro 패스가 2시간 동안 활성화되었습니다!",
            adUnavailableToast = "광고가 아직 준비되지 않았습니다 (인터넷 연결 확인). 잠시 후 다시 시도하세요.",
            adFailedToast = "광고를 표시할 수 없습니다. 다시 시도해 주세요.",
            rewardedPassActiveLabel = "보상형 Pro 패스 활성",
            extendPassCta = "광고 보기 • +2시간",
            dailyLimitReached = "일일 한도 도달 (내일 다시 시도)",
            dailyLimitToast = "오늘의 2회 광고 한도를 모두 사용했습니다. 내일 다시 시도하거나 Pro를 구독하세요.",
            orDivider = "또는"
        )
        "th" -> RewardedAdStrings(
            watchAdCta = "ดูโฆษณา • ใช้ Pro ฟรี 2 ชม.",
            watchAdLoading = "กำลังโหลดโฆษณา...",
            watchAdSubtitle = "ไม่บังคับ ไม่มีป๊อปอัป และ SOS/Mesh ยังคงใช้ฟรี",
            rewardEarnedToast = "เปิดใช้งาน FiChat Pro Pass 2 ชั่วโมงแล้ว!",
            adUnavailableToast = "โฆษณายังไม่พร้อม (ตรวจสอบอินเทอร์เน็ต) โปรดลองอีกครั้งในภายหลัง",
            adFailedToast = "ไม่สามารถแสดงโฆษณาได้ โปรดลองอีกครั้ง",
            rewardedPassActiveLabel = "Pro Pass จากโฆษณาทำงานอยู่",
            extendPassCta = "ดูโฆษณา • +2 ชม.",
            dailyLimitReached = "ครบโควตาวันนี้แล้ว (ลองใหม่พรุ่งนี้)",
            dailyLimitToast = "ครบกำหนด 2 ครั้งสำหรับวันนี้แล้ว ลองใหม่พรุ่งนี้หรือสมัคร Pro",
            orDivider = "หรือ"
        )
        "vi" -> RewardedAdStrings(
            watchAdCta = "Xem quảng cáo • 2 giờ Pro miễn phí",
            watchAdLoading = "Đang tải quảng cáo...",
            watchAdSubtitle = "Tùy chọn. Không pop-up & SOS/Mesh luôn miễn phí.",
            rewardEarnedToast = "Đã mở khóa FiChat Pro Pass trong 2 giờ!",
            adUnavailableToast = "Quảng cáo chưa sẵn sàng (kiểm tra mạng). Vui lòng thử lại sau.",
            adFailedToast = "Không thể hiển thị quảng cáo. Vui lòng thử lại.",
            rewardedPassActiveLabel = "Pro Pass thưởng đang bật",
            extendPassCta = "Xem quảng cáo • +2 giờ",
            dailyLimitReached = "Đã đạt giới hạn hôm nay (thử lại ngày mai)",
            dailyLimitToast = "Bạn đã đạt giới hạn 2 quảng cáo hôm nay. Thử lại ngày mai hoặc đăng ký Pro.",
            orDivider = "HOẶC"
        )
        "hi" -> RewardedAdStrings(
            watchAdCta = "विज्ञापन देखें • 2 घंटे Pro मुफ्त",
            watchAdLoading = "विज्ञापन लोड हो रहा है...",
            watchAdSubtitle = "वैकल्पिक। कोई पॉप-अप नहीं और SOS/Mesh हमेशा मुफ्त रहता है।",
            rewardEarnedToast = "FiChat Pro पास 2 घंटे के लिए सक्रिय हो गया!",
            adUnavailableToast = "विज्ञापन अभी तैयार नहीं है (इंटरनेट जांचें)। थोड़ी देर बाद पुनः प्रयास करें।",
            adFailedToast = "विज्ञापन दिखाया नहीं जा सका। कृपया फिर से प्रयास करें।",
            rewardedPassActiveLabel = "रिवार्ड Pro पास सक्रिय",
            extendPassCta = "विज्ञापन देखें • +2 घंटे",
            dailyLimitReached = "दैनिक सीमा पूरी हुई (कल पुनः प्रयास करें)",
            dailyLimitToast = "आज की 2 विज्ञापनों की सीमा पूरी हो गई है। कल प्रयास करें या Pro लें।",
            orDivider = "या"
        )
        "ar" -> RewardedAdStrings(
            watchAdCta = "شاهد إعلانًا • ساعتان Pro مجانًا",
            watchAdLoading = "جارٍ تحميل الإعلان...",
            watchAdSubtitle = "اختياري. لا توجد نوافذ منبثقة ويبقى SOS/Mesh مجانيًا.",
            rewardEarnedToast = "تم تفعيل بطاقة FiChat Pro لمدة ساعتين!",
            adUnavailableToast = "الإعلان غير جاهز بعد (تحقق من الإنترنت). حاول مرة أخرى بعد قليل.",
            adFailedToast = "تعذر عرض الإعلان. يرجى المحاولة مرة أخرى.",
            rewardedPassActiveLabel = "بطاقة Pro بالإعلان نشطة",
            extendPassCta = "شاهد إعلانًا • +ساعتان",
            dailyLimitReached = "تم بلوغ الحد اليومي (حاول غدًا)",
            dailyLimitToast = "لقد بلغت حد إعلانين اليوم. حاول غدًا أو اشترك في Pro.",
            orDivider = "أو"
        )
        else -> RewardedAdStrings(
            watchAdCta = "Watch Ad • Free 2h Pro Pass",
            watchAdLoading = "Loading ad...",
            watchAdSubtitle = "Optional. No pop-up ads & offline SOS/Mesh stays free.",
            rewardEarnedToast = "FiChat Pro Pass unlocked for 2 hours!",
            adUnavailableToast = "Ad isn't ready yet (check internet connection). Please try again shortly.",
            adFailedToast = "Couldn't show ad. Please try again.",
            rewardedPassActiveLabel = "Rewarded Pro Pass Active",
            extendPassCta = "Watch Ad • +2h Pass",
            dailyLimitReached = "Daily limit reached (try again tomorrow)",
            dailyLimitToast = "You've reached today's 2-ad limit. Try again tomorrow or subscribe to Pro.",
            orDivider = "OR"
        )
    }
}
