package com.visentastudio.fichat.data.repository

import com.visentastudio.fichat.domain.model.Article
import com.visentastudio.fichat.domain.model.ArticleSection

object OfflineArticleProvider {

    val articles: List<Article> = listOf(
        Article(
            id = "arsitektur_bluetooth_mesh",
            title = "Arsitektur & Cara Kerja Jaringan Bluetooth Mesh",
            category = "Teknologi Mesh",
            readTimeMinutes = 5,
            summary = "Penjelasan mendalam arsitektur Peer-to-Peer, Multi-Hop Relay, dan jangkauan sinyal Bluetooth LE tanpa internet.",
            isEmergency = false,
            iconName = "Mesh",
            sections = listOf(
                ArticleSection(
                    title = "1. Konsep Dasar Peer-to-Peer (P2P) LE",
                    body = "Aplikasi FiChat bekerja menggunakan teknologi Bluetooth Low Energy (BLE) Advertisements dan GATT Services. Berbeda dari chat konvensional yang membutuhkan server cloud, FiChat mengubah setiap smartphone menjadi node transceiver mandiri.",
                    bulletPoints = listOf(
                        "Tanpa Server & Tanpa Seluler: Komunikasi berlangsung murni antar-HP (Device-to-Device).",
                        "Fitur Pindaian Otomatis (Background Scan): HP akan memindai sinyal radio node sekitar secara terus-menerus.",
                        "Identifikasi Node Beriklan (Ad-Packet): Setiap node memancarkan UUID identitas terenkripsi dalam paket iklan BLE."
                    )
                ),
                ArticleSection(
                    title = "2. Mekanisme Rantai Multi-Hop (Flooding Relay)",
                    body = "Bagaimana pesan terkirim melebihi jangkauan fisik satu sinyal Bluetooth (30–100 meter)?",
                    bulletPoints = listOf(
                        "Melompati Perangkat (Multi-Hop): Pesan dari HP A yang ditujukan ke HP C akan melewati HP B yang berada di tengah-tengah jalur.",
                        "Grup Broadcast (Flooding Mesh): Pesan publik menyebar ke seluruh node aktif di sekitar hingga membentuk jaring komunikasi radio rapat.",
                        "Pengendalian Duplikasi (Message Hash Deduplication): Setiap node mengingat ID unik pesan agar tidak memancarkan ulang pesan yang sama berkali-kali."
                    )
                ),
                ArticleSection(
                    title = "3. Faktor Yang Mempengaruhi Jangkauan Sinyal",
                    body = "Di alam bebas, jangkauan sinyal radio dipengaruhi oleh kondisi lingkungan:",
                    bulletPoints = listOf(
                        "Kepadatan Pohon & Dedaunan Basah: Kandungan air di dedaunan menyerap sinyal radio 2.4 GHz, menekan jarak pindaian menjadi 30–50 meter.",
                        "Garis Pandang Terbuka (Line of Sight - LOS): Di area padang savana atau antar puncak gunung, sinyal melompat hingga 300–500+ meter.",
                        "Integrasi Hardware LoRa Radio: Dengan menyambungkan modul radio LoRa (seperti Meshtastic T-Beam) via Bluetooth ke FiChat, jangkauan melompat hingga 5–15 kilometer."
                    )
                )
            )
        ),
        Article(
            id = "enkripsi_keamanan_mesh",
            title = "Keamanan, Enkripsi E2EE & Privasi Pesan Offline",
            category = "Teknologi Mesh",
            readTimeMinutes = 5,
            summary = "Sistem perlindungan privasi, Kunci Kriptografi Curve25519/AES-256, dan Penghapusan Pesan Otomatis.",
            isEmergency = false,
            iconName = "Mesh",
            sections = listOf(
                ArticleSection(
                    title = "1. Enkripsi Ujung-ke-Ujung (End-to-End Encryption)",
                    body = "Meskipun pesan privat Anda melompati HP pendaki asing saat relay mesh, kerahasiaan isi pesan tetap terlindungi 100%.",
                    bulletPoints = listOf(
                        "Pertukaran Kunci Asimetris (Elliptic-Curve Diffie-Hellman): Setiap pengguna memiliki pasangan Kunci Publik dan Kunci Privat unik.",
                        "Penyegelan AES-256 Bit: Hanya HP penerima yang memiliki kunci privat pasangan yang dapat membongkar isi pesan.",
                        "Node Penerus Tidak Bisa Membaca: HP perantara yang meneruskan (relay) pesan hanya melihat paket ciphertext acak tanpa tahu siapa pengirim sebenarnya."
                    )
                ),
                ArticleSection(
                    title = "2. Fitur Ketahanan & Pembersihan Memori Lokal",
                    body = "Mencegah peretasan fisik pada perangkat yang hilang di gunung:",
                    bulletPoints = listOf(
                        "Pembersihan Pesan Kedaluwarsa (Auto-Delete): Pesan dapat diatur terhapus otomatis dari memori internal HP dalam 1, 7, atau 30 hari.",
                        "Pembersihan Cache Sekali Klik: Tombol 'Bersihkan Data Lokal' di tab Profil untuk menghapus riwayat obrolan secara permanen.",
                        "Kunci Biometrik / App Lock: Mengunci akses aplikasi saat HP tertinggal di tenda."
                    )
                )
            )
        ),
        Article(
            id = "p3k_hipotermia",
            title = "Pertolongan Pertama Hipotermia di Gunung",
            category = "P3K & Darurat",
            readTimeMinutes = 5,
            summary = "Prosedur penanganan cepat penurunan suhu tubuh ekstrem saat pendakian di cuaca dingin.",
            isEmergency = true,
            iconName = "Medical",
            sections = listOf(
                ArticleSection(
                    title = "1. Mengenali Tahapan Hipotermia",
                    body = "Hipotermia adalah kondisi darurat medis saat suhu inti tubuh turun di bawah 35°C akibat paparan udara dingin, angin kencang (windchill), atau pakaian wet-out.",
                    bulletPoints = listOf(
                        "Tahap Ringan (32°C–35°C): Menggigil hebat, ujung jari pucat/kebiruan, respons agak lambat.",
                        "Tahap Sedang (28°C–32°C): Menggigil berhenti, kesadaran menurun, bicara tidak jelas (slurred speech), jalan sempoyongan.",
                        "Tahap Berat (<28°C): Tidak sadarkan diri, otot kaku, napas sangat lambat, hingga hilang denyut nadi."
                    )
                ),
                ArticleSection(
                    title = "2. Langkah Pertolongan Utama",
                    body = "Lakukan tindakan berikut secara runtut dan perlahan untuk mengembalikan suhu tubuh korban:",
                    bulletPoints = listOf(
                        "Pindahkan Korban: Segera bawa ke tempat terlindung dari angin dan hujan (masukkan ke dalam tenda).",
                        "Ganti Pakaian Basah: Lepaskan seluruh pakaian basah dengan lembut. Ganti dengan pakaian kering bertumpuk.",
                        "Isolasi dari Tanah Cold Surface: Alasi tubuh korban dengan matras tebal agar suhu dingin tanah tidak menyerap panas tubuh.",
                        "Gunakan Thermal Blanket & Sleeping Bag: Bungkus tubuh korban dengan emergency foil blanket lalu masukkan ke sleeping bag hangat.",
                        "Asupan Kalori Warm Sweet Drink: Jika korban sadar penuh, beri air hangat manis atau teh gula hangat secara perlahan."
                    ),
                    warningNote = "DILARANG menggosok/memijat kulit korban secara kasar atau memberikan alkohol! Menggosok dapat memicu trauma pembuluh darah dan syok cardiac arrest."
                ),
                ArticleSection(
                    title = "3. Metode Skin-to-Skin (Kondisi Kritis)",
                    body = "Jika kondisi korban memburuk dan tidak ada sumber panas luar, gunakan metode kontak langsung:",
                    bulletPoints = listOf(
                        "Masuklah pendaki sehat yang sama-sama tanpa pakaian basah ke dalam sleeping bag bersama korban.",
                        "Salurkan panas tubuh secara langsung dada-ke-dada (skin-to-skin contact).",
                        "Semburkan sinyal SOS FiChat ke tim medis / ranger pos terdekat untuk evakuasi darurat."
                    )
                )
            )
        ),
        Article(
            id = "p3k_gigitan_ular_serangga",
            title = "P3K Gigitan Ular & Serangga Berbisa",
            category = "P3K & Darurat",
            readTimeMinutes = 5,
            summary = "Prosedur pertolongan pertama pada gigitan ular berbisa, kelabang, dan sengatan tawon di hutan.",
            isEmergency = true,
            iconName = "Medical",
            sections = listOf(
                ArticleSection(
                    title = "1. Prinsip Utama Imobilisasi",
                    body = "Bisa/racun ular menyebar melalui pembuluh getah bening (limfatik), BUKAN pembuluh darah langsung. Kunci pertolongan adalah MENENANGKAN korban dan MENJAGA BAGIAN TERGIGIT TIDAK BERGERAK.",
                    bulletPoints = listOf(
                        "Tenangkan Korban: Detak jantung yang tinggi mempercepat pompa racun ke seluruh tubuh.",
                        "Lepas Aksesori: Lepaskan jam tangan, cincin, gelang, atau celana ketat di dekat lokasi gigitan sebelum terjadi pembengkakan.",
                        "Pasang Bidai (Spinting): Pasang papan/papan kayu tebal di kedua sisi anggota tubuh yang tergigit lalu balut dengan perban longgar agar sendi tidak menekuk."
                    )
                ),
                ArticleSection(
                    title = "2. Larangan Mematikan (Mitos P3K Ular)",
                    body = "Jangan pernah melakukan tindakan berikut karena berakibat fatal atau amputasi:",
                    bulletPoints = listOf(
                        "JANGAN mengikat kencang (tourniquet): Menahan aliran darah secara total dapat menyebabkan kematian jaringan (gangren) dan amputasi.",
                        "JANGAN menyayat/menghisap luka: Menghisap dengan mulut menyebarkan racun ke mulut penolong dan memicu infeksi sekunder.",
                        "JANGAN mengompres es: Suhu dingin ekstrem merusak jaringan saraf sekitar luka gigitan."
                    ),
                    warningNote = "Segera panggil bantuan evakuasi medis dan aktifkan SOS Beacon FiChat untuk menandai koordinat lokasi Anda!"
                )
            )
        ),
        Article(
            id = "altitude_sickness_ams",
            title = "Penanganan AMS (Acute Mountain Sickness)",
            category = "P3K & Darurat",
            readTimeMinutes = 4,
            summary = "Gejala, pencegahan, dan aturan emas penanganan penyakit ketinggian di gunung tinggi.",
            isEmergency = true,
            iconName = "Medical",
            sections = listOf(
                ArticleSection(
                    title = "1. Memahami Penyebab & Gejala AMS",
                    body = "AMS terjadi saat tubuh gagal beraklimatisasi terhadap penurunan tekanan udara dan tipisnya kadar oksigen di atas ketinggian 2.500 mdpl.",
                    bulletPoints = listOf(
                        "Sakit Kepala Berdenyut: Terutama di area dahi atau belakang kepala saat bangun tidur.",
                        "Mual & Muntah: Disertai kehilangan nafsu makan secara drastis.",
                        "Pusing & Lemas Khas Ketinggian: Nafas pendek saat beraktivitas ringan.",
                        "Insomnia & Gangguan Tidur: Sering terbangun dengan rasa sesak."
                    )
                ),
                ArticleSection(
                    title = "2. Aturan Emas Keselamatan AMS",
                    body = "Patuhi 3 Aturan Emas Keselamatan Ketinggian Internasional:",
                    bulletPoints = listOf(
                        "Aturan 1: Jika Anda merasa sakit di ketinggian, anggap itu AMS sampai terbukti sebaliknya.",
                        "Aturan 2: JANGAN naik ke posisi lebih tinggi jika Anda mengalami gejala AMS.",
                        "Aturan 3: Jika gejala memburuk, SEGERA TURUN (Descend) minimal 500 – 1.000 meter ke posisi camp lebih rendah."
                    ),
                    warningNote = "Jangan pernah meninggalkan penderita AMS sendirian di tenda tanpa pengawasan!"
                )
            )
        ),
        Article(
            id = "navigasi_offgrid",
            title = "Prosedur S.T.O.P Saat Tersesat di Jalur",
            category = "Navigasi",
            readTimeMinutes = 5,
            summary = "Langkah standar internasional untuk menyelamatkan diri saat terpisah dari rombongan.",
            isEmergency = false,
            iconName = "Compass",
            sections = listOf(
                ArticleSection(
                    title = "1. Protokol Keselamatan S.T.O.P",
                    body = "Saat Anda menyadari telah kehilangan jejak patokan atau terpisah dari tim, lakukan prosedur berikut:",
                    bulletPoints = listOf(
                        "S - Stop (Berhenti): Segera berhenti berjalan. Bergerak tanpa arah hanya akan memperjauh jarak Anda dari tim pencari (SAR).",
                        "T - Think (Berpikir): Tetap tenang. Tarik napas dalam. Ingat kembali lokasi patokan terakhir yang jelas (persimpangan, sungai, pos camp).",
                        "O - Observe (Amati): Amati sisa perbekalan air, makanan, kondisi cuaca, serta daya baterai smartphone Anda.",
                        "P - Plan (Rencanakan): Susun rencana. Jika ragu dengan arah kembali, tetap diam di lokasi aman terbuka dan buat tanda keberadaan."
                    )
                ),
                ArticleSection(
                    title = "2. Memanfaatkan Peta Offline & SOS FiChat",
                    body = "Gunakan teknologi mesh offline di HP Anda tanpa tergantung seluler:",
                    bulletPoints = listOf(
                        "Buka tab 'Peta' FiChat untuk melihat titik trek offline dan posisi GPS terakhir Anda.",
                        "Aktifkan 'SOS Panic Beacon' pada tab Panduan & Tools agar sinyal bahaya memancar ke semua perangkat terdekat.",
                        "Pesan SOS membawa koordinat presisi dan sisa baterai Anda secara otomatis."
                    ),
                    warningNote = "Nyalakan GPS HP agar koordinat posisi dapat terus dikirim secara akurat ke peta tim!"
                )
            )
        ),
        Article(
            id = "prediksi_cuaca_tanda_alam",
            title = "Membaca Tanda Alam & Prediksi Cuaca Gunung",
            category = "Navigasi",
            readTimeMinutes = 5,
            summary = "Mengenali perubahan cuaca ekstrem di gunung melalui tanda awan, angin, dan perilaku satwa.",
            isEmergency = false,
            iconName = "Compass",
            sections = listOf(
                ArticleSection(
                    title = "1. Tanda-Tanda Kedatangan Badai",
                    body = "Mengamati fenomena alam memberikan peringatan dini 1–2 jam sebelum badai hujan lebat menimpa:",
                    bulletPoints = listOf(
                        "Awan Cumulonimbus (CB): Tumpukan awan gelap tebal membumbung seperti menara di atas puncak gunung.",
                        "Perubahan Angin & Suhu: Penurunan suhu mendadak disertai hembusan angin kencang berhembus turun dari puncak.",
                        "Perilaku Satwa Hutan: Burung dan serangga mendadak hening tidak bersuara dan terbang rendah mencari celah batu."
                    )
                ),
                ArticleSection(
                    title = "2. Tindakan Keselamatan Badai Petir",
                    body = "Jika terjebak petir di jalur terbuka atau puncak:",
                    bulletPoints = listOf(
                        "Segera Turun dari Terbuka: Tinggalkan punggungan gunung (ridge) atau puncak terbuka.",
                        "Jauhi Konduktor: Jauhi pohon tinggi tunggal, tiang besi, dan tiang tenda aluminium.",
                        "Posisi Jongkok Petir: Jongkok di atas matras isolator kering, tempatkan kedua kaki rapat, dan tutup telinga."
                    )
                )
            )
        ),
        Article(
            id = "mesh_communication_tips",
            title = "Tips Mengoptimalkan Pesan Mesh Bluetooth",
            category = "Teknologi Mesh",
            readTimeMinutes = 4,
            summary = "Trik memperluas jangkauan dan kestabilan komunikasi radio antar HP saat off-grid.",
            isEmergency = false,
            iconName = "Mesh",
            sections = listOf(
                ArticleSection(
                    title = "1. Prinsip Kerja Rantai Mesh (Relay)",
                    body = "FiChat menghubungkan smartphone antar pendaki menjadi rantai pemancar mandiri tanpa bergantung pada menara seluler.",
                    bulletPoints = listOf(
                        "Setiap HP pendaki bertindak sebagai node penerus (repeater) aman yang terenkripsi.",
                        "Pesan melompati (hop) antar HP hingga mencapai tujuan meskipun penerima berada beberapa kilometer di balik bukit.",
                        "Jangkauan per lompatan berkisar 30–100 meter di hutan tebal dan hingga 500+ meter di area terbuka."
                    )
                ),
                ArticleSection(
                    title = "2. Trik Penempatan Smartphone",
                    body = "Maksimalkan jangkauan pancaran sinyal Bluetooth Mesh Anda:",
                    bulletPoints = listOf(
                        "Posisikan HP di Kantong Luar Carrier: Hindari menyimpan HP di dalam tas tertutup bahan tebal atau dekat botol aluminium.",
                        "Jaga Jarak Rombongan: Jaga jarak antar pendaki tidak lebih dari 50 meter saat melewati vegetasi hutan lebat.",
                        "Aktifkan Bluetooth & GPS: Pastikan kedua sensor tetap aktif agar pindaian node otomatis berjalan."
                    )
                )
            )
        ),
        Article(
            id = "manajemen_baterai_offgrid",
            title = "Panduan Manajemen Baterai HP Off-Grid",
            category = "Teknologi Mesh",
            readTimeMinutes = 4,
            summary = "Trik hemat daya smartphone agar bertahan hingga 3–5 hari pendakian tanpa listrik.",
            isEmergency = false,
            iconName = "Mesh",
            sections = listOf(
                ArticleSection(
                    title = "1. Pengaturan Hemat Daya Aplikasi",
                    body = "Gunakan fitur manajemen daya yang terintegrasi di FiChat:",
                    bulletPoints = listOf(
                        "Mode Hemat Baterai Mesh: Aktifkan pada tab Profil untuk memperpanjang interval pindaian sinyal.",
                        "Aktifkan Mode Pesawat (Airplane Mode): Matikan sinyal seluler 4G/5G yang terus menguras daya saat mencari jaringan yang hilang.",
                        "Tetap Hidupkan Bluetooth & GPS: Sinyal Bluetooth LE sangat efisien dan membutuhkan daya minimal."
                    )
                ),
                ArticleSection(
                    title = "2. Perlindungan Suhu Dingin",
                    body = "Baterai Lithium-ion kehilangan daya hingga 40% lebih cepat pada suhu dingin ekstrem:",
                    bulletPoints = listOf(
                        "Simpan HP di Saku Dalam Jaket: Panas tubuh Anda menjaga suhu baterai tetap stabil.",
                        "Jangan Mengisi Daya Saat Baterai Beku: Hangatkan HP terlebih dahulu sebelum menghubungkan ke powerbank."
                    )
                )
            )
        ),
        Article(
            id = "persiapan_10_essentials",
            title = "10 Perlengkapan Wajib Pendakian (10 Essentials)",
            category = "Survival",
            readTimeMinutes = 5,
            summary = "Daftar standar perlengkapan wajib keselamatan di alam bebas menurut standar internasional.",
            isEmergency = false,
            iconName = "Backpack",
            sections = listOf(
                ArticleSection(
                    title = "Daftar Perlengkapan Wajib",
                    body = "Pastikan sepuluh barang standar keselamatan ini selalu ada di dalam tas carrier Anda:",
                    bulletPoints = listOf(
                        "1. Navigasi: Peta offline (FiChat Maps) & Kompas magnetik.",
                        "2. Penerangan: Headlamp senter kepala + Baterai cadangan.",
                        "3. Perlindungan Cuaca: Jas hujan ponco tebal & Jaket windproof.",
                        "4. Pertolongan Pertama: Kotak P3K mini & obat-obatan pribadi.",
                        "5. Pisau & Alat Lipat: Multitool pisau lipat & tali paracord.",
                        "6. Pembakar Api: Korek api kedap air / Ferro rod pemantik api.",
                        "7. Shelter Darurat: Emergency foil blanket / flysheet.",
                        "8. Makanan Ekstra: Ransum darurat tinggi kalori (energy bar/cokelat).",
                        "9. Air Ekstra & Filter: Botol air cadangan & tablet pemurni air.",
                        "10. Alat Komunikasi Darurat: Peluit gunung & aplikasi FiChat Mesh."
                    )
                )
            )
        ),
        Article(
            id = "pertolongan_pertama_patah_tulang",
            title = "P3K Patah Tulang & Terkilir di Jalur",
            category = "P3K & Darurat",
            readTimeMinutes = 5,
            summary = "Teknik pertolongan pertama pada cedera pergelangan kaki dan balut bidai patah tulang.",
            isEmergency = true,
            iconName = "Medical",
            sections = listOf(
                ArticleSection(
                    title = "1. Penanganan Terkilir (Metode R.I.C.E)",
                    body = "Cedera pergelangan kaki (keseleo) sering terjadi saat turun gunung. Segera terapkan protokol R.I.C.E:",
                    bulletPoints = listOf(
                        "R - Rest (Istirahat): Hentikan perjalanan. Jangan memaksakan menapak kaki yang cedera.",
                        "I - Ice/Cold (Dingin): Kompres bagian terkilir menggunakan air sungai dingin selama 15 menit.",
                        "C - Compression (Bebat): Balut dengan perban elastis secara merata (tidak terlalu kencang).",
                        "E - Elevate (Tinggikan): Posisikan kaki yang terkilir lebih tinggi dari posisi dada saat beristirahat."
                    )
                ),
                ArticleSection(
                    title = "2. Pembuatan Bidai Darurat (Patah Tulang)",
                    body = "Jika terdapat gejala patah tulang (nyeri hebat, bentuk abnormal, bengkak parah):",
                    bulletPoints = listOf(
                        "Gunakan Bahan Sekitar: Gunakan dua batang kayu lurus/kuat atau matras tergulung padat.",
                        "Cakup Dua Sendi: Pasang kayu bidai menutupi sendi di atas dan di bawah area patah tulang.",
                        "Ikat dengan Kain/Tali: Ikat kayu bidai dengan ikatan erat tapi tidak menghentikan denyut nadi."
                    ),
                    warningNote = "Jangan pernah mencoba meluruskan kembali posisi tulang yang bengkok secara paksa!"
                )
            )
        ),
        Article(
            id = "etika_leave_no_trace",
            title = "7 Prinsip Etika Pendakian (Leave No Trace)",
            category = "Survival",
            readTimeMinutes = 4,
            summary = "Etika menjaga kelestarian lingkungan dan norma saling menghormati sesama pendaki.",
            isEmergency = false,
            iconName = "Backpack",
            sections = listOf(
                ArticleSection(
                    title = "7 Prinsip Utama Konservasi",
                    body = "Jaga keaslian alam gunung dengan mematuhi prinsip etika Leave No Trace:",
                    bulletPoints = listOf(
                        "1. Perencanakan & Persiapkan Perjalanan dengan Matang.",
                        "2. Mendaki & Berkemah di Atas Permukaan yang Tahan (Area Camp Resmi).",
                        "3. Kelola Sampah dengan Benar (Bawa Pulang Seluruh Sampah Anda).",
                        "4. Biarkan Apa yang Anda Temukan (Jangan Mengambil Bunga Edelweiss/Batuan).",
                        "5. Minimalkan Dampak Api Unggun (Gunakan Kompor Lapangan).",
                        "6. Hormati Satwa Liar (Jangan Memberi Makan Hewan Hutan).",
                        "7. Hargai Pendaki Lain (Jaga Ketenangan, Hindari Musik Keras)."
                    )
                )
            )
        )
    )

    fun getArticleById(id: String): Article? {
        return articles.find { it.id == id }
    }
}
