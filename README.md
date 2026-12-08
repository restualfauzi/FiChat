# FiChat

Aplikasi perpesanan Android yang dirancang untuk bertukar pesan antarperangkat ketika akses internet terbatas.

[![Platform Android](https://img.shields.io/badge/platform-Android-3DDC84)](https://developer.android.com/) [![Bahasa Kotlin](https://img.shields.io/badge/bahasa-Kotlin-7F52FF)](https://kotlinlang.org/)

## Gambaran proyek

FiChat dirancang untuk menemukan perangkat sekitar dan mengirim pesan melalui jaringan lokal. Dalam rancangan mesh, perangkat ketiga dapat menjadi perantara saat pengirim dan penerima berada di luar jangkauan langsung.

```text
Pengirim A → Perangkat perantara B → Penerima C
```

Rancangan awal mencakup pesan teks dan suara, berbagi berkas, penemuan perangkat sekitar, peta offline, dan pesan SOS. Katalog dependensi mencantumkan Jetpack Compose dan Material 3 untuk antarmuka, Nearby dan Play Services Location untuk konektivitas dan lokasi, Room untuk penyimpanan lokal, serta osmdroid untuk peta.

## Meninjau proyek

```sh
git clone https://github.com/restualfauzi/FiChat.git
cd FiChat
```

Checkout publik memuat konfigurasi Gradle dan katalog dependensi. Gradle mendeklarasikan modul `:app`, tetapi konfigurasi build dan manifest modul tersebut belum tersedia di checkout publik ini. Untuk menjalankan aplikasi dari Android Studio, diperlukan checkout yang menyertakan modul tersebut.

| Lokasi | Isi |
| --- | --- |
| [`settings.gradle.kts`](settings.gradle.kts) | Repositori dependensi dan deklarasi modul |
| [`build.gradle.kts`](build.gradle.kts) | Deklarasi plugin Gradle tingkat proyek |
| [`gradle/libs.versions.toml`](gradle/libs.versions.toml) | Versi plugin dan dependensi |
| [`gradle-wrapper.properties`](gradle/wrapper/gradle-wrapper.properties) | Versi Gradle Wrapper |

## Skenario uji mesh

Dengan build aplikasi yang mendukung relay, gunakan tiga perangkat Android fisik. Tempatkan B dalam jangkauan A dan C. Pastikan A dan C berada di luar jangkauan langsung satu sama lain, lalu kirim pesan dari A ke C. Bandingkan hasil pengiriman saat B aktif dan saat B dimatikan untuk memeriksa apakah pesan diteruskan oleh B.

## Kontribusi

Sampaikan bug atau usulan melalui [GitHub Issues](https://github.com/restualfauzi/FiChat/issues). Untuk bug, sertakan versi Android, model perangkat, langkah reproduksi, serta hasil aktual dan yang diharapkan. Untuk perubahan, buka pull request dengan ringkasan dan cara verifikasi.

## Lisensi

Hak cipta © 2026 Circle Mesh Limited / Restu Alfauzi. Ketentuan lisensi belum dicantumkan di repositori ini.
