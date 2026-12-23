package com.visentastudio.fichat.ui.localization

import androidx.compose.runtime.staticCompositionLocalOf

data class GuideArticle(
    val title: String,
    val content: String
)

data class GuideCategory(
    val label: String,
    val articles: List<GuideArticle>
)

data class FaqEntry(
    val question: String,
    val answer: String
)

data class TourStepContent(
    val title: String,
    val description: String,
    val targetTab: Int, // 0 = Chats, 1 = Active Users, 2 = Maps, 3 = Tools, 4 = Profile
    val badgeLabel: String
)

data class HelpContentStrings(
    val sectionTitle: String,
    val userGuideTitle: String,
    val userGuideSubtitle: String,
    val replayTourTitle: String,
    val replayTourSubtitle: String,
    val faqTitle: String,
    val faqSubtitle: String,
    val reportBugTitle: String,
    val reportBugSubtitle: String,
    val guideDialogTitle: String,
    val faqDialogTitle: String,
    val closeLabel: String,
    val guideCategories: List<GuideCategory>,
    val faqs: List<FaqEntry>,
    val tourSteps: List<TourStepContent>
)

val LocalHelpContentStrings = staticCompositionLocalOf {
    helpContentStringsFor("en")
}

fun helpContentStringsFor(savedLanguageCode: String): HelpContentStrings {
    return when (LanguageManager.resolveEffectiveCode(savedLanguageCode)) {
        "id" -> indonesianHelpContent()
        "ms" -> malayHelpContent()
        else -> englishHelpContent()
    }
}

private fun indonesianHelpContent() = HelpContentStrings(
    sectionTitle = "PANDUAN & BANTUAN",
    userGuideTitle = "Panduan Pengguna & Tutorial FiChat",
    userGuideSubtitle = "Buka Buku Panduan",
    replayTourTitle = "Ulangi Tur Interaktif",
    replayTourSubtitle = "Mulai Coach Marks",
    faqTitle = "Pertanyaan yang Sering Diajukan (FAQ)",
    faqSubtitle = "Lihat FAQ",
    reportBugTitle = "Laporkan Bug & Hubungi Developer",
    reportBugSubtitle = "Kirim Masukan",
    guideDialogTitle = "Panduan Pengguna FiChat",
    faqDialogTitle = "Pertanyaan Umum (FAQ)",
    closeLabel = "Tutup",
    guideCategories = listOf(
        GuideCategory(
            label = "Mesh & Online Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Tab Offline vs Online di Halaman Chats",
                    content = "Di bagian atas halaman Chats tersedia dua tab yang jelas:\n• Offline — Chat Sekitar (Mesh): Obrolan Bluetooth LE 100% tanpa internet, Wi-Fi, atau sinyal seluler (gratis untuk semua pengguna).\n• Online — Chat Global (Cloud): Ruang obrolan lintas jarak lewat internet untuk pengguna FiChat Pro yang masuk dengan akun Google."
                ),
                GuideArticle(
                    title = "2. Sistem Estafet Multi-Hop",
                    content = "Jika penerima berada di luar jangkauan langsung, perangkat FiChat di antara kalian otomatis menjadi relay terenkripsi yang meneruskan pesan hop demi hop. Perangkat relay tidak dapat membaca isi pesan."
                ),
                GuideArticle(
                    title = "3. Jangkauan & Ekstensi LoRa",
                    content = "• Bluetooth LE standar: 10–100 meter antar HP (lebih jauh lewat multi-hop).\n• Ekstensi perangkat LoRa: 5–15 kilometer (hubungkan melalui tab Alat).\n• Mode Hemat Daya/Stealth: kurangi siaran BLE untuk menghemat baterai."
                ),
                GuideArticle(
                    title = "4. Mode Repeater & Broadcast Terjadwal (Pro)",
                    content = "Pengguna FiChat Pro dapat mengaktifkan Mode Repeater di Alat → FiChat Pro Suite untuk menyiarkan pesan pengumuman/posisi secara berkala (5–60 menit). Loop broadcast tetap berjalan lintas tab selama aplikasi terbuka."
                )
            )
        ),
        GuideCategory(
            label = "Pesan, Foto & File",
            articles = listOf(
                GuideArticle(
                    title = "1. Simpan Gambar Offline ke Galeri",
                    content = "Foto yang diterima lewat mesh offline maupun Cloud sekarang bisa langsung diunduh:\n• Ketuk ikon Unduh di sudut kanan bawah bubble foto, atau\n• Ketuk foto untuk layar penuh, lalu tekan tombol Unduh di pojok kanan atas.\n\nFoto tersimpan otomatis ke Galeri (folder Pictures/FiChat) tanpa memerlukan izin penyimpanan tambahan."
                ),
                GuideArticle(
                    title = "2. Kompresi Otomatis Gambar & File",
                    content = "• Gambar otomatis dikompresi (≤ 45 KB di Cloud) agar pengiriman cepat dan hemat ruang.\n• File dokumen dikompresi GZIP (≤ 64 KB di Cloud).\n• Ketuk lampiran file (FILE:) untuk langsung membuka atau menyimpannya ke folder Unduhan."
                ),
                GuideArticle(
                    title = "3. Bubble Lokasi & SOS Taktis",
                    content = "Pesan Lokasi dan SOS Darurat tampil sebagai kartu taktis lengkap dengan mini-peta grid offline, koordinat monospace, indikator baterai/ketinggian, tombol salin koordinat, dan buka di peta. Jika Kartu Medis Pro aktif, golongan darah, alergi, kontak darurat, dan pesan SOS kustom ikut terlampir otomatis."
                ),
                GuideArticle(
                    title = "4. Indikator Mengetik, Suara & Hancur Otomatis",
                    content = "• Indikator mengetik & centang baca tampil real-time di Chat Global (Cloud) dan Chat Pribadi.\n• Pesan suara terkompresi 16 kHz agar ringan dikirim.\n• Mode Self-Destruct menghapus pesan otomatis 10 detik setelah dibaca penerima."
                )
            )
        ),
        GuideCategory(
            label = "Pendakian & Outdoor",
            articles = listOf(
                GuideArticle(
                    title = "1. Perlengkapan Gratis di Tab Alat",
                    content = "Tersedia langsung tanpa langganan di bagian Pendakian & Ekspedisi:\n• Peluit Darurat (pola SOS & kontinyu).\n• Checklist Perlengkapan mendaki.\n• Timer Check-in Keselamatan (otomatis menyiarkan SOS & sirene saat waktu habis, tetap aktif lintas tab).\n• Perencana Waktu & Kebutuhan Air.\n• Mode Malam (lampu merah Night Vision).\n• Log Pendakian pribadi."
                ),
                GuideArticle(
                    title = "2. Multi-Rute & Ekspor/Impor GPX (Pro)",
                    content = "Buka Alat → FiChat Pro Suite → Rute GPX untuk menyimpan koordinat saat ini, mengimpor file GPX XML dari penyimpanan perangkat, atau membagikan rute sebagai lampiran file .gpx asli lewat Share Sheet."
                ),
                GuideArticle(
                    title = "3. Ekspor Checklist & Log Pendakian (Pro)",
                    content = "Pengguna FiChat Pro dapat mengetuk ikon Bagikan/Ekspor pada Checklist Perlengkapan maupun Log Pendakian untuk mengirim ringkasan ke tim lewat aplikasi pesan lain atau menyimpannya sebagai catatan."
                )
            )
        ),
        GuideCategory(
            label = "FiChat Pro & Tema",
            articles = listOf(
                GuideArticle(
                    title = "1. Fitur FiChat Pro Suite",
                    content = "Fitur bertanda ikon gembok PRO membuka kemampuan lanjutan:\n• Chat Global (Cloud) & semua model AI Offline.\n• Walkie-Talkie 4 saluran, LoRa Radio, & Mode Repeater terjadwal.\n• Rute GPX (.gpx), Kartu Medis & pesan SOS kustom.\n• Ekspor Checklist & Log Pendakian.\n• Brankas Chat biometrik & badge PRO opsional.\n\nFitur darurat dasar (Mesh Offline, SOS, peluit, check-in) tetap gratis untuk semua pengguna."
                ),
                GuideArticle(
                    title = "2. Tema Outdoor Eksklusif",
                    content = "Di tab Profil → Tema Aplikasi:\n• Gratis: Terang (Light), Gelap (Dark), dan Ikuti Sistem.\n• FiChat Pro: AMOLED (hemat baterai layar OLED), Tactical Olive, dan Slate Night."
                ),
                GuideArticle(
                    title = "3. Brankas Chat & Badge PRO",
                    content = "Tahan atau buka menu pada obrolan pribadi di halaman Chats untuk menguncinya dengan sidik jari/biometrik (Chat Vault). Daftar chat terkunci dan pengaturan visibilitas badge PRO di Profil bisa dikelola dari Alat → FiChat Pro Suite → Brankas Chat dan langsung tersinkron otomatis."
                )
            )
        ),
        GuideCategory(
            label = "Teman, QR & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Tambah Teman Online & Offline",
                    content = "Buka tab Pengguna atau halaman Kontak untuk mengirim permintaan pertemanan lewat BLE Mesh (offline) maupun Cloud (online). Lencana merah di navigasi bawah menandakan permintaan atau pesan baru."
                ),
                GuideArticle(
                    title = "2. Berbagi & Pindai Kode QR (+ E2EE Otomatis)",
                    content = "Di halaman Kontak, ketuk ikon QR untuk menampilkan Kode QR kamu atau memindai QR teman. Memindai QR langsung mengirim permintaan pertemanan sekaligus bertukar kunci publik E2EE."
                ),
                GuideArticle(
                    title = "3. Walkie-Talkie & PTT Privat",
                    content = "• Radio Grup: Alat → Walkie-Talkie Off-Grid (CH 1 Mesh Publik, CH 2 SOS Darurat, CH 3 Tim Taktis, CH 4 Kustom).\n• PTT Privat: Buka Chat Pribadi lalu tahan tombol mikrofon untuk suara langsung 1-lawan-1."
                ),
                GuideArticle(
                    title = "4. Foto Profil Akun Google",
                    content = "Setelah masuk dengan Google, foto profilmu otomatis disinkronkan ke Profil, ikon tab Profil, daftar obrolan, Chat Global, Chat Pribadi, Pengguna, Kontak, dan Peta."
                )
            )
        ),
        GuideCategory(
            label = "Keamanan & AI",
            articles = listOf(
                GuideArticle(
                    title = "1. Enkripsi Ujung-ke-Ujung (E2E1:)",
                    content = "Pesan pribadi diamankan dengan pertukaran kunci ECDH dan enkripsi AES-GCM 256-bit berprefiks E2E1:. Kunci bertukar otomatis lewat Kode QR atau Cloud sehingga relay tidak bisa membaca pesanmu."
                ),
                GuideArticle(
                    title = "2. Kunci Aplikasi & Tombol Panik",
                    content = "• Kunci Layar: Lindungi FiChat dengan sidik jari atau PIN perangkat.\n• Tombol Panik (Panic Wipe): Hapus seluruh riwayat chat, kontak, dan kunci kriptografi dalam 1 detik untuk keadaan darurat."
                ),
                GuideArticle(
                    title = "3. Asisten AI Offline",
                    content = "Ketuk tombol ikon AI di halaman Chats untuk mengakses asisten AI lokal tanpa koneksi internet (setelah model diunduh)."
                )
            )
        )
    ),
    faqs = listOf(
        FaqEntry(
            question = "Apakah FiChat benar-benar bisa digunakan tanpa internet atau kartu SIM?",
            answer = "Ya. Tab Offline (Chat Sekitar / Mesh) bekerja 100% tanpa internet, paket data, atau sinyal seluler melalui Bluetooth LE dan relay multi-hop."
        ),
        FaqEntry(
            question = "Apa bedanya tab Offline (Mesh) dengan Online (Cloud Pro)?",
            answer = "Offline (Chat Sekitar / Mesh) menjangkau perangkat di sekitar lewat Bluetooth/multi-hop dan gratis untuk semua pengguna. Online (Chat Global / Cloud) khusus pengguna FiChat Pro yang login Google untuk mengobrol jarak jauh lewat internet."
        ),
        FaqEntry(
            question = "Bagaimana cara mengunduh gambar yang dikirim lewat mesh offline?",
            answer = "Ketuk ikon Unduh di sudut kanan bawah bubble gambar, atau ketuk gambar ke layar penuh lalu tekan tombol Unduh di kanan atas. Gambar otomatis tersimpan ke Galeri (Pictures/FiChat) tanpa izin penyimpanan tambahan."
        ),
        FaqEntry(
            question = "Apakah fitur darurat SOS dan pendakian dasar gratis?",
            answer = "Ya. Tombol SOS, peluit darurat, checklist perlengkapan, timer check-in, perencana pendakian, lampu malam merah, dan log pendakian dasar gratis. Fitur bertanda gembok PRO (ekspor, GPX, Kartu Medis SOS, Repeater, Brankas Chat, dan tema outdoor) memerlukan FiChat Pro."
        ),
        FaqEntry(
            question = "Bagaimana cara kerja Kartu Medis & pesan SOS kustom?",
            answer = "Isi golongan darah, alergi, kontak darurat, dan pesan SOS di Alat → FiChat Pro Suite → Kartu Medis. Saat SOS ditekan atau Timer Check-in habis, data tersebut otomatis dilampirkan dan tampil rapi di bubble SOS penerima."
        ),
        FaqEntry(
            question = "Apakah Mode Repeater & Timer Check-in tetap jalan kalau saya pindah tab?",
            answer = "Ya. Keduanya dijalankan di tingkat utama aplikasi sehingga tetap aktif saat Anda berpindah ke Chats, Pengguna, Peta, atau Profil selama aplikasi masih terbuka."
        ),
        FaqEntry(
            question = "Bagaimana cara mengunci obrolan tertentu dengan sidik jari?",
            answer = "Pada daftar Chat Pribadi di halaman Chats, buka menu obrolan lalu pilih Kunci Chat (fitur Pro). Untuk membuka atau mengelola daftar chat terkunci, gunakan biometrik atau buka Alat → FiChat Pro Suite → Brankas Chat."
        ),
        FaqEntry(
            question = "Bagaimana cara mengekspor atau mengimpor rute GPX?",
            answer = "Buka Alat → FiChat Pro Suite → Rute GPX. Anda bisa menyimpan koordinat saat ini, mengimpor file .gpx dari penyimpanan HP, atau membagikan rute sebagai lampiran file .gpx asli lewat Share Sheet."
        ),
        FaqEntry(
            question = "Bagaimana cara menambah teman dan mengaktifkan enkripsi E2EE otomatis?",
            answer = "Buka tab Pengguna untuk mengetuk Tambah Teman, atau buka Kontak → ikon QR untuk membagikan/memindai Kode QR teman. Scan QR otomatis mengirim permintaan pertemanan sekaligus bertukar kunci E2EE."
        ),
        FaqEntry(
            question = "Kenapa pesan suara atau gambar gagal terkirim di mode offline?",
            answer = "Pastikan izin Bluetooth, Lokasi, dan Mikrofon/Kamera aktif, lalu pastikan jarak kedua HP masih dalam jangkauan atau terdapat node relay di antara kalian."
        )
    ),
    tourSteps = listOf(
        TourStepContent(
            title = "Tab Offline & Online di Chats",
            description = "Beralih cepat antara Offline (Chat Sekitar / Mesh gratis) dan Online (Chat Global / Cloud Pro). Foto yang diterima bisa langsung diunduh ke Galeri dari bubble maupun layar penuh.",
            targetTab = 0,
            badgeLabel = "Chats"
        ),
        TourStepContent(
            title = "Pengguna Aktif & Tambah Teman",
            description = "Temukan pengguna sekitar (BLE Mesh) maupun online (Cloud) dengan foto profil Google tersinkron. Tambah teman langsung atau pindai QR di Kontak untuk tukar kunci E2EE otomatis.",
            targetTab = 1,
            badgeLabel = "Pengguna"
        ),
        TourStepContent(
            title = "Peta Offline & Radar Tim",
            description = "Pantau posisi anggota tim dan sinyal suar darurat SOS langsung di peta. Aktifkan berbagi lokasi di Profil agar posisimu selalu terbarui untuk tim.",
            targetTab = 2,
            badgeLabel = "Peta"
        ),
        TourStepContent(
            title = "Alat Darurat, Pendakian & Pro Suite",
            description = "Akses SOS, Walkie-Talkie, LoRa, alat pendakian (peluit, check-in, checklist, log, lampu malam), hingga FiChat Pro Suite (GPX, Kartu Medis SOS, Repeater, Brankas Chat).",
            targetTab = 3,
            badgeLabel = "Alat"
        ),
        TourStepContent(
            title = "Chat Pribadi E2EE & Brankas Chat",
            description = "Nikmati enkripsi E2E1:, lampiran file/foto yang bisa disimpan, PTT privat tahan-untuk-bicara, serta opsi kunci obrolan biometrik (Pro).",
            targetTab = 0,
            badgeLabel = "Pribadi"
        ),
        TourStepContent(
            title = "Profil, Tema Outdoor & Panduan",
            description = "Tautkan Google, kelola FiChat Pro & badge PRO, pilih tema Terang/Gelap/Sistem atau tema outdoor Pro (AMOLED, Tactical Olive, Slate Night), dan buka Panduan/FAQ kapan saja.",
            targetTab = 4,
            badgeLabel = "Profil"
        )
    )
)

private fun malayHelpContent() = HelpContentStrings(
    sectionTitle = "PANDUAN & BANTUAN",
    userGuideTitle = "Panduan Pengguna & Tutorial FiChat",
    userGuideSubtitle = "Buka Manual Pengguna",
    replayTourTitle = "Ulangi Lawatan Interaktif",
    replayTourSubtitle = "Mula Coach Marks",
    faqTitle = "Soalan Lazim (FAQ)",
    faqSubtitle = "Lihat FAQ",
    reportBugTitle = "Lapor Pepijat & Hubungi Pembangun",
    reportBugSubtitle = "Hantar Maklum Balas",
    guideDialogTitle = "Panduan Pengguna FiChat",
    faqDialogTitle = "Soalan Lazim (FAQ)",
    closeLabel = "Tutup",
    guideCategories = listOf(
        GuideCategory(
            label = "Mesh & Online Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Tab Offline vs Online di Chats",
                    content = "Gunakan tab Offline (Sembang Sekitar / Mesh Bluetooth percuma tanpa internet) atau tab Online (Sembang Global / Cloud untuk pelanggan FiChat Pro dengan Google Sign-In)."
                ),
                GuideArticle(
                    title = "2. Mod Repeater Berjadual (Pro)",
                    content = "Aktifkan Mod Repeater di Alatan → FiChat Pro Suite untuk menghantar mesej berkala (5–60 minit) secara automatik merentasi tab selagi aplikasi dibuka."
                )
            )
        ),
        GuideCategory(
            label = "Mesej, Foto & Fail",
            articles = listOf(
                GuideArticle(
                    title = "1. Simpan Foto Mesh ke Galeri",
                    content = "Ketik ikon Muat Turun pada sudut bawah gambar atau dalam paparan skrin penuh untuk menyimpan foto terus ke Galeri (Pictures/FiChat) tanpa kebenaran storan tambahan."
                ),
                GuideArticle(
                    title = "2. Mampatan Fail & Buih SOS Taktikal",
                    content = "Gambar (≤ 45 KB di Cloud) dan dokumen GZIP (≤ 64 KB) dimampatkan automatik. Buih Lokasi & SOS memaparkan peta mini grid, koordinat, bateri, serta Kad Perubatan SOS Pro."
                )
            )
        ),
        GuideCategory(
            label = "Pendakian & Pro Suite",
            articles = listOf(
                GuideArticle(
                    title = "1. Alatan Pendakian Percuma",
                    content = "Wisel Kecemasan, Senarai Semak Peralatan, Pemasa Check-in Keselamatan (auto-SOS merentasi tab), Perancang Masa & Air, Mod Malam Merah, dan Log Pendakian."
                ),
                GuideArticle(
                    title = "2. FiChat Pro Suite & Tema Outdoor",
                    content = "Laluan GPX (.gpx), Kad Perubatan & mesej SOS tersuai, eksport senarai semak/log, Bilik Kebal Sembang biometrik, lencana PRO, serta tema AMOLED, Tactical Olive, dan Slate Night."
                )
            )
        ),
        GuideCategory(
            label = "Rakan, QR & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Tambah Rakan & Imbas Kod QR",
                    content = "Tambah rakan secara offline (BLE) atau online (Cloud). Imbas kod QR di Kenalan untuk tambah kenalan dan tukar kunci E2EE secara automatik."
                ),
                GuideArticle(
                    title = "2. Radio Walkie-Talkie & PTT Peribadi",
                    content = "Gunakan radio 4 saluran di tab Alatan atau tahan butang PTT peribadi di dalam Chat Peribadi untuk suara 1-ke-1 secara terus."
                )
            )
        ),
        GuideCategory(
            label = "Keselamatan & AI",
            articles = listOf(
                GuideArticle(
                    title = "1. Penyulitan E2E1:, Kunci Aplikasi & AI Offline",
                    content = "Mesej peribadi dilindungi ECDH + AES-GCM 256-bit (E2E1:). Gunakan Kunci Aplikasi, Butang Panik, dan pembantu AI Offline tanpa internet."
                )
            )
        )
    ),
    faqs = listOf(
        FaqEntry("Adakah FiChat berfungsi tanpa internet?", "Ya. Tab Offline (Sembang Sekitar / Mesh) berfungsi 100% luar talian melalui Bluetooth LE dan relay multi-hop."),
        FaqEntry("Apakah beza tab Offline dengan Online (Cloud Pro)?", "Offline (Mesh) percuma untuk jarak dekat tanpa internet, manakala Online (Cloud Global Pro) membolehkan sembang global jarak jauh melalui internet."),
        FaqEntry("Bagaimana menyimpan gambar dari mesh offline?", "Ketik ikon Muat Turun pada sudut bubble gambar atau dalam paparan skrin penuh untuk menyimpannya ke Galeri (Pictures/FiChat)."),
        FaqEntry("Adakah alatan kecemasan asas percuma?", "Ya. SOS, wisel, senarai semak, check-in, perancang pendakian, lampu malam, dan log asas percuma. Ciri bertanda kunci PRO memerlukan FiChat Pro."),
        FaqEntry("Adakah Mod Repeater & pemasa Check-in kekal aktif apabila tukar tab?", "Ya, kedua-duanya berjalan di peringkat utama aplikasi merentasi semua tab selagi aplikasi terbuka."),
        FaqEntry("Bagaimana mengekspor atau mengimport fail GPX?", "Buka Alatan → FiChat Pro Suite → Laluan GPX untuk simpan koordinat, import XML GPX, atau kongsi fail .gpx asli melalui Share Sheet."),
        FaqEntry("Bagaimana mengunci sembang peribadi?", "Buka menu pada sembang peribadi di Chats dan pilih Kunci Chat (Pro), atau urus di Alatan → FiChat Pro Suite → Bilik Kebal Sembang.")
    ),
    tourSteps = listOf(
        TourStepContent("Tab Offline & Online di Chats", "Tukar antara Offline (Mesh percuma) dan Online (Cloud Global Pro). Muat turun foto terus ke Galeri.", 0, "Chats"),
        TourStepContent("Pengguna Aktif & Kod QR", "Cari pengguna sekitar atau online dengan foto Google. Imbas QR di Kenalan untuk kunci E2EE automatik.", 1, "Pengguna"),
        TourStepContent("Peta & Radar Pasukan", "Lihat kedudukan rakan dan suar kecemasan SOS terus pada peta.", 2, "Peta"),
        TourStepContent("Alatan, Pendakian & Pro Suite", "Akses SOS, Walkie-Talkie, LoRa, alatan pendakian, serta FiChat Pro Suite (GPX, Kad Perubatan, Repeater, Bilik Kebal).", 3, "Alatan"),
        TourStepContent("Chat Peribadi E2EE & Kunci Chat", "Nikmati penyulitan E2E1:, muat turun foto/fail, PTT peribadi, dan kunci sembang biometrik (Pro).", 0, "Peribadi"),
        TourStepContent("Profil, Tema Outdoor & Bantuan", "Pautkan Google, urus FiChat Pro, pilih tema AMOLED/Olive/Slate, serta buka Panduan & FAQ.", 4, "Profil")
    )
)

private fun englishHelpContent() = HelpContentStrings(
    sectionTitle = "USER GUIDE & HELP",
    userGuideTitle = "FiChat User Guide & Tutorial",
    userGuideSubtitle = "Open User Manual",
    replayTourTitle = "Replay Interactive Tour",
    replayTourSubtitle = "Start Coach Marks",
    faqTitle = "Frequently Asked Questions (FAQ)",
    faqSubtitle = "View FAQs",
    reportBugTitle = "Report Bug & Contact Developer",
    reportBugSubtitle = "Send Feedback",
    guideDialogTitle = "FiChat User Guide",
    faqDialogTitle = "Frequently Asked Questions (FAQ)",
    closeLabel = "Close",
    guideCategories = listOf(
        GuideCategory(
            label = "Mesh & Online Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Offline vs Online Tabs in Chats",
                    content = "Chats now offers two clear top tabs:\n• Offline — Nearby Chat (Mesh): 100% off-grid Bluetooth LE messaging with no internet, Wi-Fi, or cellular service (free for everyone).\n• Online — Global Chat (Cloud): Real-time long-distance internet room for FiChat Pro users signed in with Google."
                ),
                GuideArticle(
                    title = "2. Multi-Hop Relay System",
                    content = "If your recipient is out of direct range, intermediate FiChat devices act as encrypted relays that automatically forward messages hop-by-hop without being able to read them."
                ),
                GuideArticle(
                    title = "3. Range & LoRa Extension",
                    content = "• Standard Bluetooth LE: 10–100 meters per hop.\n• LoRa hardware extension: 5–15 kilometers (connect via Tools).\n• Stealth / Power-Saver Mode: reduce BLE advertising to save battery."
                ),
                GuideArticle(
                    title = "4. Repeater Mode & Scheduled Broadcast (Pro)",
                    content = "FiChat Pro subscribers can enable Repeater Mode in Tools → FiChat Pro Suite to broadcast announcements or status updates every 5–60 minutes. The schedule stays active across tabs while the app is open."
                )
            )
        ),
        GuideCategory(
            label = "Messaging, Photos & Files",
            articles = listOf(
                GuideArticle(
                    title = "1. Save Offline Mesh Photos to Gallery",
                    content = "Any photo received over offline Mesh or Cloud can now be saved directly:\n• Tap the Download button in the bottom-right corner of the photo bubble, or\n• Open the photo full-screen and tap Download in the top-right bar.\n\nPhotos save to your Gallery (Pictures/FiChat) with zero extra storage permissions."
                ),
                GuideArticle(
                    title = "2. Auto-Compressed Images & Files",
                    content = "• Images compress automatically (≤ 45 KB in Cloud) for fast transfer.\n• Document files use GZIP compression (≤ 64 KB in Cloud).\n• Tap any FILE: attachment to open it or save it to Downloads."
                ),
                GuideArticle(
                    title = "3. Tactical Location & SOS Bubbles",
                    content = "Shared Location and SOS Emergency messages appear as tactical cards with an offline grid mini-map, monospace coordinates, battery/altitude chips, copy button, and Open Map action. When Pro Medical ID is enabled, blood type, allergies, emergency contact, and custom SOS note attach automatically."
                ),
                GuideArticle(
                    title = "4. Typing, Voice Notes & Self-Destruct",
                    content = "• Real-time typing indicators and read receipts in Global Cloud and Private Chats.\n• Lightweight 16 kHz compressed voice notes.\n• Self-Destruct erases messages permanently 10 seconds after being read."
                )
            )
        ),
        GuideCategory(
            label = "Hiking & Outdoor",
            articles = listOf(
                GuideArticle(
                    title = "1. Free Expedition Tools",
                    content = "Available to everyone under Tools → Hiking & Expedition:\n• Emergency Whistle (SOS & continuous tones).\n• Packing Checklist.\n• Safety Check-In Timer (auto-SOS + siren if expired, active across tabs).\n• Hike Time & Water Planner.\n• Night Vision red light mode.\n• Personal Hike Log."
                ),
                GuideArticle(
                    title = "2. Multi-Route GPX Import & Export (Pro)",
                    content = "Open Tools → FiChat Pro Suite → GPX Routes to pin your current location, import .gpx XML files from your device, or export any saved route as a real .gpx file attachment via the Share Sheet."
                ),
                GuideArticle(
                    title = "3. Export Checklists & Hike Logs (Pro)",
                    content = "Pro users can tap the Share/Export icon inside Packing Checklist and Hike Log to send formatted summaries to teammates or save backups."
                )
            )
        ),
        GuideCategory(
            label = "FiChat Pro & Themes",
            articles = listOf(
                GuideArticle(
                    title = "1. FiChat Pro Suite Overview",
                    content = "Features marked with the PRO lock badge unlock advanced tools:\n• Global Chat (Cloud) & all Offline AI models.\n• 4-channel Walkie-Talkie, LoRa Radio & scheduled Repeater.\n• GPX Routes (.gpx), Medical ID & custom SOS notes.\n• Packing Checklist & Hike Log export.\n• Biometric Chat Vault & optional PRO badge.\n\nCore emergency safety (Offline Mesh, SOS, whistle, check-in) always stays free."
                ),
                GuideArticle(
                    title = "2. Exclusive Outdoor Themes",
                    content = "In Profile → App Theme:\n• Free: Light, Dark, and Follow System.\n• FiChat Pro: AMOLED (OLED battery saver), Tactical Olive, and Slate Night."
                ),
                GuideArticle(
                    title = "3. Chat Vault & PRO Badge",
                    content = "Use the menu on any private chat in Chats to lock it with biometrics (Pro). Manage locked conversations and toggle the PRO badge on your Profile inside Tools → FiChat Pro Suite → Chat Vault; changes sync instantly across tabs."
                )
            )
        ),
        GuideCategory(
            label = "Friends, QR & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Add Friends Offline & Online",
                    content = "Use the Users tab or Contacts to send friend requests over BLE Mesh (offline) or Cloud (online). Navigation badges alert you whenever new messages or requests arrive."
                ),
                GuideArticle(
                    title = "2. Share & Scan QR Code (+ Auto E2EE)",
                    content = "In Contacts, tap the QR icon to display or scan a friend's QR code. Scanning automatically sends the friend request and exchanges E2EE public keys."
                ),
                GuideArticle(
                    title = "3. Walkie-Talkie & Private PTT",
                    content = "• Group Radio: Tools → Off-Grid Walkie-Talkie (CH 1 Public Mesh, CH 2 Emergency SOS, CH 3 Tactical Team, CH 4 Custom).\n• Private PTT: Inside any Private Chat, hold the private PTT button for live 1-on-1 audio."
                ),
                GuideArticle(
                    title = "4. Synced Google Profile Photos",
                    content = "Linking Google syncs your profile photo everywhere: Profile, bottom tab icon, chat list, Global Cloud Chat, Private Chat, Users, Contacts, and Maps."
                )
            )
        ),
        GuideCategory(
            label = "Security & AI",
            articles = listOf(
                GuideArticle(
                    title = "1. End-to-End Encryption (E2E1:)",
                    content = "Private chats use E2E1: ECDH key exchange with AES-GCM 256-bit encryption. Relay nodes only forward ciphertext and cannot read your conversations."
                ),
                GuideArticle(
                    title = "2. App Lock & Panic Wipe",
                    content = "• Screen Lock: Protect FiChat with biometrics or device PIN.\n• Panic Wipe: Permanently clears chats, contacts, and cryptographic keys in 1 second during emergencies."
                ),
                GuideArticle(
                    title = "3. Offline AI Assistant",
                    content = "Tap the AI button on the Chats screen to chat with the local Offline AI assistant without an internet connection (once downloaded)."
                )
            )
        )
    ),
    faqs = listOf(
        FaqEntry(
            question = "Does FiChat really work without internet or cellular service?",
            answer = "Yes. The Offline tab (Nearby Chat / Mesh) works 100% off-grid using Bluetooth LE and multi-hop relay with no data or SIM card."
        ),
        FaqEntry(
            question = "What is the difference between Offline (Mesh) and Online (Cloud Pro)?",
            answer = "Offline (Nearby Chat / Mesh) connects nearby devices via Bluetooth/multi-hop and is free for everyone. Online (Global Chat / Cloud) is a FiChat Pro feature (with Google Sign-In) for real-time long-distance messaging over the internet."
        ),
        FaqEntry(
            question = "How do I save images received over offline mesh?",
            answer = "Tap the Download icon in the bottom-right corner of the photo bubble, or tap the photo full-screen and press Download in the top-right bar. Images save directly to Gallery (Pictures/FiChat) without extra storage permissions."
        ),
        FaqEntry(
            question = "Are basic SOS and hiking safety tools free?",
            answer = "Yes. SOS Beacon, Emergency Whistle, Packing Checklist, Safety Check-In Timer, Hike Planner, Night Vision red light, and basic Hike Log are free. Items with the PRO lock badge require FiChat Pro."
        ),
        FaqEntry(
            question = "How do Medical ID and custom SOS messages work?",
            answer = "Set your blood type, allergies, emergency contact, and custom note under Tools → FiChat Pro Suite → Medical ID. When you trigger SOS or a Check-In timer expires, those details attach automatically and display inside the SOS bubble."
        ),
        FaqEntry(
            question = "Do Repeater Mode and Check-In Timer keep running when I switch tabs?",
            answer = "Yes. Both run at the app shell level so they stay active while you navigate between Chats, Users, Map, and Profile while the app is open."
        ),
        FaqEntry(
            question = "How do I lock specific private chats with biometrics?",
            answer = "Open a private conversation's menu in Chats and select Lock Chat (Pro). Unlock or manage locked threads anytime via Tools → FiChat Pro Suite → Chat Vault."
        ),
        FaqEntry(
            question = "How do I import or export GPX routes?",
            answer = "Open Tools → FiChat Pro Suite → GPX Routes. Pin your current location, import any .gpx XML file from your device, or export routes as real .gpx file attachments through the Share Sheet."
        ),
        FaqEntry(
            question = "How do I add friends and exchange E2EE keys?",
            answer = "Tap Add Friend in Users, or open Contacts → QR icon to share or scan a friend's QR code. Scanning automatically sends the friend request and exchanges E2EE keys."
        ),
        FaqEntry(
            question = "Why isn't my voice note or photo sending offline?",
            answer = "Check that Bluetooth, Location, Microphone, and Camera permissions are granted, and keep devices within BLE range or linked through a relay node."
        )
    ),
    tourSteps = listOf(
        TourStepContent(
            title = "Offline & Online Tabs in Chats",
            description = "Switch between Offline (free Nearby Mesh) and Online (Pro Global Cloud). Save received photos straight to Gallery from the bubble or full-screen viewer.",
            targetTab = 0,
            badgeLabel = "Chats"
        ),
        TourStepContent(
            title = "Active Users & Friend Requests",
            description = "Discover nearby BLE Mesh and online Cloud users with synced Google photos. Add friends directly or scan QR codes in Contacts for instant E2EE key exchange.",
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
            title = "Tools, Hiking & Pro Suite",
            description = "Use SOS, Walkie-Talkie, LoRa, free hiking tools (whistle, check-in, checklist, log, night vision), and FiChat Pro Suite (GPX, Medical ID, Repeater, Chat Vault).",
            targetTab = 3,
            badgeLabel = "Tools"
        ),
        TourStepContent(
            title = "Private E2EE Chat & Chat Vault",
            description = "Enjoy E2E1: encryption, saveable photos/files, hold-to-talk Private PTT, and biometric Chat Vault locking (Pro).",
            targetTab = 0,
            badgeLabel = "Private Chat"
        ),
        TourStepContent(
            title = "Profile, Outdoor Themes & Help",
            description = "Link Google, manage FiChat Pro & PRO badge visibility, pick Light/Dark/System or Pro outdoor themes (AMOLED, Tactical Olive, Slate Night), and reopen User Guide or FAQ anytime.",
            targetTab = 4,
            badgeLabel = "Profile"
        )
    )
)
