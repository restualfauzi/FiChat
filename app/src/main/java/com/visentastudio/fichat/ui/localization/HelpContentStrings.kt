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
            label = "Mesh & Cloud Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Jaringan BLE Mesh Tanpa Internet",
                    content = "FiChat menggunakan Bluetooth Low Energy (BLE) untuk menghubungkan HP langsung ke perangkat sekitar tanpa kuota data, Wi-Fi, atau sinyal seluler.\n\nCocok untuk pendakian, area terpencil, situasi darurat, konser, atau saat jaringan mati."
                ),
                GuideArticle(
                    title = "2. Sistem Estafet Multi-Hop",
                    content = "Jika penerima berada di luar jangkauan langsung, perangkat FiChat di antara kalian otomatis menjadi relay terenkripsi yang meneruskan pesan hop demi hop. Perangkat relay tidak dapat membaca isi pesan."
                ),
                GuideArticle(
                    title = "3. Chat Cloud Global (Pengguna Pro)",
                    content = "Pengguna FiChat Pro yang masuk dengan akun Google dapat mengakses ruang Chat Cloud Global untuk berkomunikasi jarak jauh lewat internet secara real-time.\n\nPesan, foto terkompresi, dan file Cloud tersinkronisasi instan dengan pembersihan otomatis berkala agar database tetap ringan."
                ),
                GuideArticle(
                    title = "4. Jangkauan & Ekstensi LoRa",
                    content = "• Bluetooth LE standar: 10–100 meter antar HP (lebih jauh lewat multi-hop).\n• Ekstensi perangkat LoRa: 5–15 kilometer (hubungkan melalui tab Peralatan).\n• Mode Hemat Daya/Stealth: kurangi siaran BLE untuk menghemat baterai."
                )
            )
        ),
        GuideCategory(
            label = "Pesan & Lampiran",
            articles = listOf(
                GuideArticle(
                    title = "1. Mesh Publik, Cloud Pro, & Chat Pribadi",
                    content = "• Mesh Publik (Offline): Ruang obrolan terbuka untuk semua pengguna FiChat di sekitar.\n• Cloud Global (Pro): Ruang obrolan lintas jarak via internet.\n• Chat Pribadi: Obrolan 1-lawan-1 terenkripsi E2EE (offline BLE maupun online Cloud Pro)."
                ),
                GuideArticle(
                    title = "2. Kompresi Otomatis Gambar & File",
                    content = "• Gambar otomatis dikompresi (≤ 45 KB di Cloud) agar pengiriman cepat dan hemat ruang database.\n• File dokumen dikompresi GZIP (≤ 64 KB di Cloud).\n• Ketuk lampiran file (FILE:) untuk langsung membuka atau menyimpannya ke folder Unduhan."
                ),
                GuideArticle(
                    title = "3. Indikator Mengetik & Tanda Baca",
                    content = "• Indikator mengetik tampil real-time di Chat Cloud Global dan Chat Pribadi.\n• Tanda centang baca (Read Receipt) otomatis memperbarui saat lawan bicara membaca pesanmu."
                ),
                GuideArticle(
                    title = "4. Pesan Suara, Lokasi & Hancur Otomatis",
                    content = "• Pesan suara terkompresi 16 kHz agar ringan dikirim.\n• Kirim koordinat GPS akurat langsung di dalam obrolan.\n• Mode Self-Destruct menghapus pesan otomatis 10 detik setelah dibaca penerima."
                )
            )
        ),
        GuideCategory(
            label = "Teman, QR & Profil",
            articles = listOf(
                GuideArticle(
                    title = "1. Tambah Teman Online & Offline",
                    content = "Buka tab Pengguna Aktif atau halaman Pesan Pribadi & Kontak untuk mengirim permintaan pertemanan lewat BLE Mesh (offline) maupun Cloud (online).\n\nNotifikasi dan lencana (badge) merah di navigasi bawah akan memberi tahu jika ada permintaan pertemanan atau pesan pribadi baru."
                ),
                GuideArticle(
                    title = "2. Berbagi & Pindai Kode QR (+ E2EE Otomatis)",
                    content = "Di halaman Kontak, ketuk ikon QR untuk menampilkan Kode QR kamu atau memindai QR teman.\n\nMemindai QR langsung mengirim permintaan pertemanan sekaligus bertukar kunci publik E2EE secara otomatis tanpa ribet."
                ),
                GuideArticle(
                    title = "3. Foto Profil Akun Google",
                    content = "Setelah masuk dengan akun Google, foto profilmu otomatis disinkronkan ke seluruh halaman: Profil, ikon tab Profil di navigasi bawah, daftar obrolan, Chat Cloud, Chat Pribadi, Pengguna Aktif, Kontak, dan Peta."
                )
            )
        ),
        GuideCategory(
            label = "Walkie-Talkie & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Radio Walkie-Talkie Off-Grid",
                    content = "Buka Peralatan -> Radio Walkie-Talkie Off-Grid.\n\nTahan tombol merah PUSH TO TALK untuk berbicara langsung secara real-time. Semua perangkat di saluran yang sama akan langsung mendengar suaramu."
                ),
                GuideArticle(
                    title = "2. Push-to-Talk (PTT) Privat di Chat",
                    content = "Di dalam halaman Chat Pribadi dengan teman, kamu juga bisa menahan tombol mikrofon/PTT privat untuk mengirim suara walkie-talkie langsung 1-lawan-1 tanpa keluar dari ruang obrolan."
                ),
                GuideArticle(
                    title = "3. Pilihan Saluran Radio",
                    content = "• CH 1 (Mesh Publik): Saluran suara utama.\n• CH 2 (SOS Darurat): Saluran khusus penyelamatan.\n• CH 3 (Tim Taktis): Koordinasi kelompok.\n• CH 4 (Frekuensi Kustom): Frekuensi privat kelompokmu."
                )
            )
        ),
        GuideCategory(
            label = "SOS & Peta",
            articles = listOf(
                GuideArticle(
                    title = "1. Suar Darurat SOS (Beacon)",
                    content = "Tersedia di bagian atas menu Peralatan.\n\nSaat diaktifkan, FiChat menyiarkan koordinat GPS, level baterai, menyalakan strobo kode Morse SOS, dan membunyikan sirene darurat ke seluruh perangkat mesh di sekitar."
                ),
                GuideArticle(
                    title = "2. Peta Offline & Radar Tim",
                    content = "Tab Peta menampilkan posisi geografis anggota tim di sekitar lengkap dengan foto profil dan status Mesh/Cloud. Aktifkan Berbagi Lokasi Otomatis di Profil untuk pembaruan posisi berkala."
                )
            )
        ),
        GuideCategory(
            label = "Keamanan & AI Offline",
            articles = listOf(
                GuideArticle(
                    title = "1. Enkripsi Ujung-ke-Ujung (E2E1:)",
                    content = "Pesan pribadi diamankan dengan pertukaran kunci ECDH dan enkripsi AES-GCM 256-bit berprefiks E2E1:. Kunci publik teman bertukar otomatis melalui Kode QR atau profil Cloud sehingga perangkat perantara tidak bisa membaca pesanmu."
                ),
                GuideArticle(
                    title = "2. Kunci Aplikasi & Tombol Panik",
                    content = "• Kunci Layar: Lindungi FiChat dengan sidik jari atau PIN perangkat.\n• Tombol Panik (Panic Wipe): Hapus seluruh riwayat chat, kontak, dan kunci kriptografi dalam 1 detik untuk keadaan darurat."
                ),
                GuideArticle(
                    title = "3. Asisten AI Offline",
                    content = "Ketuk tombol ikon AI di halaman Obrolan untuk mengakses asisten AI lokal tanpa koneksi internet (tersedia setelah model diunduh)."
                )
            )
        )
    ),
    faqs = listOf(
        FaqEntry(
            question = "Apakah FiChat benar-benar bisa digunakan tanpa internet atau kartu SIM?",
            answer = "Ya. Mode BLE Mesh bekerja 100% tanpa internet, paket data, atau sinyal seluler. Kamu bisa mengirim pesan, gambar terkompresi, pesan suara, dan memakai Walkie-Talkie di mana saja."
        ),
        FaqEntry(
            question = "Apa bedanya Chat Mesh Offline dengan Chat Cloud Global Pro?",
            answer = "Chat Mesh Offline hanya menjangkau perangkat di sekitar lewat Bluetooth/multi-hop dan gratis untuk semua pengguna. Chat Cloud Global khusus pengguna FiChat Pro yang login Google untuk mengobrol jarak jauh lewat internet secara real-time."
        ),
        FaqEntry(
            question = "Bagaimana cara menambah teman dan mengaktifkan enkripsi E2EE otomatis?",
            answer = "Buka tab Pengguna Aktif untuk mengetuk Tambah Teman, atau buka Kontak -> ikon QR untuk membagikan maupun memindai Kode QR teman. Scan QR otomatis mengirim permintaan pertemanan sekaligus menukar kunci E2EE."
        ),
        FaqEntry(
            question = "Mengapa gambar dan file yang dikirim di Cloud dikompresi?",
            answer = "Supaya database tetap hemat dan pengiriman cepat di jaringan lambat. Gambar otomatis dikompresi (≤ 45 KB) dan file dokumen dikompresi GZIP (≤ 64 KB). Penerima tinggal mengetuk lampiran FILE: untuk membuka atau menyimpannya ke Unduhan."
        ),
        FaqEntry(
            question = "Apakah ada indikator sedang mengetik dan centang sudah dibaca?",
            answer = "Ya. Baik di Chat Cloud Global maupun Chat Pribadi tersedia indikator mengetik real-time serta tanda baca (Read Receipt) agar kamu tahu saat pesan sudah dibaca."
        ),
        FaqEntry(
            question = "Bagaimana cara menggunakan Walkie-Talkie dan PTT Privat?",
            answer = "Untuk radio grup, buka Peralatan -> Radio Walkie-Talkie, pilih saluran yang sama, lalu tahan tombol merah. Untuk suara langsung 1-lawan-1, buka Chat Pribadi dengan teman dan tahan tombol PTT privat."
        ),
        FaqEntry(
            question = "Apakah pesan pribadi saya aman dari sadapan?",
            answer = "Ya. Pesan pribadi dienkripsi ujung-ke-ujung dengan protokol E2E1: (ECDH + AES-GCM 256-bit). Node relay perantara hanya meneruskan paket terenkripsi dan tidak bisa membaca isinya."
        ),
        FaqEntry(
            question = "Mengapa foto profil Google saya perlu login?",
            answer = "Saat akun Google ditautkan, FiChat otomatis menyinkronkan foto profilmu ke Profil, tab Profil navigasi bawah, Chat Cloud, Chat Pribadi, Pengguna Aktif, Kontak, dan Peta agar teman mudah mengenalimu."
        ),
        FaqEntry(
            question = "Apakah pesan lama di Cloud menumpuk selamanya?",
            answer = "Tidak. FiChat menjalankan pembersihan otomatis berkala untuk pesan Cloud lama, media, dan permintaan pertemanan kedaluwarsa agar database tetap cepat dan ringan."
        ),
        FaqEntry(
            question = "Kenapa pesan suara atau gambar gagal terkirim?",
            answer = "Pastikan izin Bluetooth, Lokasi, dan Mikrofon/Kamera aktif. Untuk mode offline BLE, pastikan jarak kedua HP masih dalam jangkauan atau terdapat node relay di antara kalian."
        )
    ),
    tourSteps = listOf(
        TourStepContent(
            title = "Obrolan Mesh & Cloud Pro",
            description = "Beralih antara Chat Mesh publik (offline tanpa internet) dan Chat Cloud Global (khusus Pro via internet). Dilengkapi kompresi gambar/file otomatis, indikator mengetik, tanda baca, dan tombol AI Offline.",
            targetTab = 0,
            badgeLabel = "Obrolan"
        ),
        TourStepContent(
            title = "Pengguna Aktif & Tambah Teman",
            description = "Temukan pengguna sekitar (BLE Mesh) maupun online (Cloud) dengan foto profil Google yang tersinkron. Tambah teman langsung, lihat lencana permintaan baru, atau pindai QR di Kontak untuk tukar kunci E2EE otomatis.",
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
            title = "Walkie-Talkie, SOS & LoRa",
            description = "Gunakan radio Walkie-Talkie 4 saluran, aktifkan Suar Darurat SOS (GPS + sirene + strobo Morse), serta hubungkan perangkat LoRa untuk jangkauan hingga berkilo-kilometer.",
            targetTab = 3,
            badgeLabel = "Peralatan"
        ),
        TourStepContent(
            title = "Chat Pribadi E2EE & PTT Privat",
            description = "Buka obrolan pribadi dengan teman dari daftar Obrolan atau Kontak untuk menikmati enkripsi E2E1:, lampiran file yang bisa langsung dibuka/disimpan, serta suara PTT privat tahan-untuk-bicara.",
            targetTab = 0,
            badgeLabel = "Chat Pribadi"
        ),
        TourStepContent(
            title = "Profil, Keamanan & Panduan",
            description = "Tautkan akun Google untuk foto profil di semua halaman & akses Cloud Pro, atur Kunci Aplikasi, Tombol Panik, atau buka Panduan Pengguna & FAQ kapan saja.",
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
            label = "Mesh & Cloud Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Rangkaian BLE Mesh Tanpa Internet",
                    content = "FiChat menggunakan Bluetooth Low Energy (BLE) untuk menyambung telefon secara terus tanpa data mudah alih, Wi-Fi, atau menara selular."
                ),
                GuideArticle(
                    title = "2. Chat Cloud Global (Pengguna Pro)",
                    content = "Pengguna FiChat Pro yang log masuk dengan Google boleh berhubung jarak jauh melalui internet secara masa nyata dengan pembersihan automatik pangkalan data."
                )
            )
        ),
        GuideCategory(
            label = "Mesej & Lampiran",
            articles = listOf(
                GuideArticle(
                    title = "1. Mampatan Gambar & Fail Automatik",
                    content = "Gambar dimampatkan automatik (≤ 45 KB di Cloud) dan dokumen GZIP (≤ 64 KB). Ketik lampiran FILE: untuk buka atau simpan ke Muat Turun."
                ),
                GuideArticle(
                    title = "2. Penunjuk Menaip & Tanda Baca",
                    content = "Penunjuk menaip masa nyata dan tanda baca (Read Receipt) tersedia di Chat Cloud Global dan Chat Peribadi."
                )
            )
        ),
        GuideCategory(
            label = "Rakan, QR & Profil",
            articles = listOf(
                GuideArticle(
                    title = "1. Tambah Rakan & Imbas Kod QR",
                    content = "Tambah rakan secara offline (BLE) atau online (Cloud). Imbas kod QR rakan untuk tambah kenalan dan tukar kunci E2EE secara automatik."
                ),
                GuideArticle(
                    title = "2. Segerak Foto Profil Google",
                    content = "Foto profil Google disegerakkan ke semua halaman termasuk bar navigasi bawah, Chat Cloud, Chat Peribadi, Pengguna Aktif, Kenalan, dan Peta."
                )
            )
        ),
        GuideCategory(
            label = "Walkie-Talkie & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Radio Kumpulan & PTT Peribadi",
                    content = "Gunakan radio 4 saluran di tab Peralatan atau tahan butang PTT peribadi di dalam Chat Peribadi untuk suara 1-ke-1 secara terus."
                )
            )
        ),
        GuideCategory(
            label = "SOS & Peta",
            articles = listOf(
                GuideArticle(
                    title = "1. Suar Kecemasan SOS & Radar Pasukan",
                    content = "Siarkan koordinat GPS, tahap bateri, strob Morse SOS, dan siren. Pantau lokasi ahli pasukan secara luar talian dan dalam talian pada tab Peta."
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
        FaqEntry("Adakah FiChat berfungsi tanpa internet?", "Ya. Mod BLE Mesh berfungsi 100% luar talian melalui Bluetooth LE dan relay multi-hop."),
        FaqEntry("Apakah beza Mesh Offline dengan Cloud Pro?", "Mesh percuma untuk jarak dekat tanpa internet, manakala Cloud Pro membolehkan sembang global jarak jauh melalui internet."),
        FaqEntry("Bagaimana menambah rakan dan bertukar kunci E2EE?", "Ketik Tambah Rakan di Pengguna Aktif atau imbas kod QR rakan di halaman Kenalan untuk pertukaran kunci E2EE automatik."),
        FaqEntry("Bolehkah saya membuka fail yang dihantar di Cloud?", "Ya. Gambar (≤ 45 KB) dan fail GZIP (≤ 64 KB) dimampatkan automatik. Ketik lampiran FILE: untuk buka atau simpan ke Muat Turun."),
        FaqEntry("Adakah penunjuk menaip & tanda baca disokong?", "Ya, kedua-duanya berfungsi secara masa nyata di Chat Cloud dan Chat Peribadi."),
        FaqEntry("Bagaimana menggunakan PTT Peribadi?", "Buka Chat Peribadi dengan rakan dan tahan butang PTT untuk menghantar suara langsung."),
        FaqEntry("Adakah foto profil Google dipaparkan di semua halaman?", "Ya, foto disegerakkan secara automatik merentasi semua skrin utama dan senarai kenalan.")
    ),
    tourSteps = listOf(
        TourStepContent("Sembang Mesh & Cloud Pro", "Tukar antara Chat Mesh luar talian dan Cloud Global Pro dengan mampatan fail automatik, penunjuk menaip, tanda baca, dan AI Offline.", 0, "Sembang"),
        TourStepContent("Pengguna Aktif & Kod QR", "Cari pengguna sekitar atau online lengkap dengan foto Google. Tambah rakan atau imbas QR di Kenalan untuk kunci E2EE automatik.", 1, "Pengguna"),
        TourStepContent("Peta & Radar Pasukan", "Lihat kedudukan rakan dan suar kecemasan SOS terus pada peta.", 2, "Peta"),
        TourStepContent("Walkie-Talkie, SOS & LoRa", "Akses radio 4 saluran, Suar SOS, dan sambungan LoRa di tab Peralatan.", 3, "Peralatan"),
        TourStepContent("Chat Peribadi E2EE & PTT", "Nikmati penyulitan E2E1:, buka/simpan fail lampiran, dan tahan-untuk-bercakap PTT peribadi.", 0, "Peribadi"),
        TourStepContent("Profil, Keselamatan & Bantuan", "Pautkan akaun Google, urus langganan Pro, Kunci Aplikasi, Butang Panik, serta Panduan & FAQ.", 4, "Profil")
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
            label = "Mesh & Cloud Pro",
            articles = listOf(
                GuideArticle(
                    title = "1. Off-Grid BLE Mesh Networking",
                    content = "FiChat uses Bluetooth Low Energy (BLE) to connect nearby phones directly without cellular data, Wi-Fi, or cell towers.\n\nIdeal for hiking, remote areas, disaster recovery, festivals, or network outages."
                ),
                GuideArticle(
                    title = "2. Multi-Hop Relay System",
                    content = "If your recipient is out of direct range, intermediate FiChat devices act as encrypted relays that automatically forward messages hop-by-hop without being able to read them."
                ),
                GuideArticle(
                    title = "3. Global Cloud Chat (Pro Users)",
                    content = "FiChat Pro subscribers signed in with Google can join the Global Cloud Chat room for real-time long-distance messaging over the internet.\n\nMessages, compressed photos, and files sync instantly with periodic automatic cleanup to keep the database lean."
                ),
                GuideArticle(
                    title = "4. Range & LoRa Extension",
                    content = "• Standard Bluetooth LE: 10–100 meters per hop.\n• LoRa hardware extension: 5–15 kilometers (connect via Tools).\n• Stealth / Power-Saver Mode: reduce BLE advertising to save battery."
                )
            )
        ),
        GuideCategory(
            label = "Messaging & Files",
            articles = listOf(
                GuideArticle(
                    title = "1. Public Mesh, Cloud Pro & Private Chat",
                    content = "• Public Mesh (Offline): Open room visible to all nearby FiChat nodes.\n• Global Cloud (Pro): Long-distance internet chat room.\n• Private Chat: 1-on-1 conversations protected with E2EE (works offline via BLE and online via Cloud Pro)."
                ),
                GuideArticle(
                    title = "2. Auto-Compressed Images & Files",
                    content = "• Images are automatically compressed (≤ 45 KB in Cloud) for fast transfer and small storage footprint.\n• Document files are GZIP-compressed (≤ 64 KB in Cloud).\n• Tap any FILE: attachment to open it directly or save it to Downloads."
                ),
                GuideArticle(
                    title = "3. Typing Indicators & Read Receipts",
                    content = "• Real-time typing indicators appear in both Global Cloud Chat and Private Chat.\n• Read receipts update automatically when your partner opens and reads your messages."
                ),
                GuideArticle(
                    title = "4. Voice Notes, Location & Self-Destruct",
                    content = "• Lightweight 16 kHz compressed voice notes.\n• Share live GPS coordinates in-chat.\n• Self-Destruct mode erases messages permanently 10 seconds after being read."
                )
            )
        ),
        GuideCategory(
            label = "Friends, QR & Profile",
            articles = listOf(
                GuideArticle(
                    title = "1. Add Friends Offline & Online",
                    content = "Use the Active Users tab or Direct Messages & Contacts to send friend requests over BLE Mesh (offline) or Cloud (online).\n\nBottom navigation badges and notifications alert you whenever new private messages or friend requests arrive."
                ),
                GuideArticle(
                    title = "2. Share & Scan QR Code (+ Auto E2EE)",
                    content = "Open Contacts and tap the QR icon to show your personal QR code or scan a friend's code.\n\nScanning instantly sends a friend request and exchanges E2EE public keys automatically."
                ),
                GuideArticle(
                    title = "3. Synced Google Profile Photos",
                    content = "Linking your Google account syncs your profile photo everywhere: Profile, the bottom Profile tab icon, chat list, Cloud Chat, Private Chat header & bubbles, Active Users, Contacts, and Maps."
                )
            )
        ),
        GuideCategory(
            label = "Walkie-Talkie & PTT",
            articles = listOf(
                GuideArticle(
                    title = "1. Off-Grid Walkie-Talkie Radio",
                    content = "Go to Tools -> Off-Grid Walkie-Talkie Radio.\n\nHold the red PUSH TO TALK button to stream live voice audio to all nearby devices tuned to the same channel."
                ),
                GuideArticle(
                    title = "2. Private Push-to-Talk (PTT)",
                    content = "Inside any Private Chat, hold the private PTT button to transmit live 1-on-1 push-to-talk voice directly to your friend without leaving the chat."
                ),
                GuideArticle(
                    title = "3. Radio Channels",
                    content = "• CH 1 (Public Mesh): Main public voice channel.\n• CH 2 (Emergency SOS): Rescue and emergency channel.\n• CH 3 (Tactical Team): Group coordination.\n• CH 4 (Custom Frequency): Private team frequency."
                )
            )
        ),
        GuideCategory(
            label = "SOS & Maps",
            articles = listOf(
                GuideArticle(
                    title = "1. Emergency SOS Beacon",
                    content = "Located at the top of the Tools tab.\n\nBroadcasts your GPS coordinates and battery level, flashes a Morse code SOS strobe, and triggers an emergency siren to surrounding mesh nodes."
                ),
                GuideArticle(
                    title = "2. Offline Map & Team Radar",
                    content = "View nearby and cloud-connected team members directly on the map with synced profile photos. Enable Auto Share Location in Profile for periodic updates."
                )
            )
        ),
        GuideCategory(
            label = "Security & Offline AI",
            articles = listOf(
                GuideArticle(
                    title = "1. End-to-End Encryption (E2E1:)",
                    content = "Private chats use E2E1: ECDH key exchange with AES-GCM 256-bit encryption. Keys exchange automatically via QR code scan or Cloud presence so relay nodes can never decrypt your messages."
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
            answer = "Yes. BLE Mesh mode works 100% off-grid using Bluetooth LE and multi-hop relay. Send messages, compressed photos, voice notes, and use Walkie-Talkie anywhere without data or SIM cards."
        ),
        FaqEntry(
            question = "What is the difference between Offline Mesh and Global Cloud Pro?",
            answer = "Offline Mesh connects nearby devices over Bluetooth/multi-hop and is free for everyone. Global Cloud Chat is a FiChat Pro feature (with Google Sign-In) for real-time long-distance messaging over the internet."
        ),
        FaqEntry(
            question = "How do I add friends and exchange E2EE keys?",
            answer = "Tap Add Friend on Active Users, or open Contacts -> QR icon to share or scan a friend's QR code. Scanning automatically sends the friend request and exchanges E2EE public keys."
        ),
        FaqEntry(
            question = "Why are images and files compressed in Cloud Chat?",
            answer = "Compression keeps transfers fast and database usage lean. Photos compress automatically (≤ 45 KB) and files use GZIP (≤ 64 KB). Tap any FILE: attachment to open it or save it to Downloads."
        ),
        FaqEntry(
            question = "Does FiChat support typing indicators and read receipts?",
            answer = "Yes. Both Global Cloud Chat and Private Chat show real-time typing indicators and read receipts when your message has been seen."
        ),
        FaqEntry(
            question = "How do I use the Walkie-Talkie and Private PTT?",
            answer = "For group radio, open Tools -> Walkie-Talkie, pick a matching channel, and hold the red button. For 1-on-1 live voice, open a Private Chat and hold the Private PTT button."
        ),
        FaqEntry(
            question = "Are my private messages protected?",
            answer = "Yes. Private messages are encrypted end-to-end with E2E1: (ECDH + AES-GCM 256-bit). Relay nodes only forward ciphertext and cannot read your conversations."
        ),
        FaqEntry(
            question = "Why don't I see a Google profile photo until I sign in?",
            answer = "Once signed in with Google, FiChat automatically syncs your profile photo across Profile, the bottom Profile tab, chat list, Cloud Chat, Private Chat, Active Users, Contacts, and Maps."
        ),
        FaqEntry(
            question = "Do old Cloud messages pile up forever?",
            answer = "No. FiChat periodically auto-cleans expired Cloud messages, attachments, and stale friend requests to keep storage lean and responsive."
        ),
        FaqEntry(
            question = "Why isn't my voice note or photo sending?",
            answer = "Make sure Bluetooth, Location, Microphone, and Camera permissions are enabled. In offline BLE mode, keep devices within range or connected via a relay node."
        )
    ),
    tourSteps = listOf(
        TourStepContent(
            title = "Mesh & Cloud Pro Chats",
            description = "Switch between Public Mesh (offline) and Global Cloud Chat (Pro). Includes auto-compressed images/files, typing indicators, read receipts, and the Offline AI button.",
            targetTab = 0,
            badgeLabel = "Chats"
        ),
        TourStepContent(
            title = "Active Users & Friend Requests",
            description = "Discover nearby BLE Mesh and online Cloud users with synced Google profile photos. Add friends directly, check request badges, or scan QR codes in Contacts for instant E2EE key exchange.",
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
            title = "Walkie-Talkie, SOS & LoRa",
            description = "Stream live audio on 4 radio channels, fire the Emergency SOS Beacon (GPS + siren + Morse strobe), or pair LoRa hardware for kilometer-range links.",
            targetTab = 3,
            badgeLabel = "Tools"
        ),
        TourStepContent(
            title = "Private E2EE Chat & Hold-to-Talk PTT",
            description = "Open any 1-on-1 chat from Chats or Contacts for E2E1: encryption, openable/saveable file attachments, read receipts, and live Private Push-to-Talk.",
            targetTab = 0,
            badgeLabel = "Private Chat"
        ),
        TourStepContent(
            title = "Profile, Security & Help",
            description = "Link Google for synced photos & Cloud Pro, configure App Lock or Panic Wipe, and reopen this Tour, User Guide, or FAQ anytime.",
            targetTab = 4,
            badgeLabel = "Profile"
        )
    )
)
