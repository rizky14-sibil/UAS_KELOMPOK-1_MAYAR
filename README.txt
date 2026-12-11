NearMe - aplikasi pencari kuliner terdekat (versi lengkap)

CARA MENJALANKAN
1. Ekstrak zip. Android Studio > File > Open > pilih folder "NearMe".
2. Tunggu Gradle Sync selesai (butuh internet).
3. Run di emulator / HP.
   Emulator: ... > Location > isi lokasi (cari "Jakarta", dsb) > Set Location.
   Pakai lokasi yang ramai tempat makan supaya hasilnya muncul.

FITUR
- Tab Jelajah   : kuliner terdekat dari OpenStreetMap (Overpass API), filter kategori, muat ulang
- Detail tempat : nama, alamat, jarak, buka di peta, simpan favorit
- Tab Favorit   : daftar favorit (disimpan di SharedPreferences)
- Tab Pengaturan: radius pencarian + token FCM
- Notifikasi    : Firebase Cloud Messaging (opsional, lihat bawah)

MENGAKTIFKAN NOTIFIKASI (opsional)
Aplikasi tetap jalan tanpa langkah ini.
1. console.firebase.google.com > Add project.
2. Add app > Android > package name: com.example.nearme
3. Download google-services.json, taruh di folder  app/  (sejajar app/build.gradle.kts).
4. Sync Gradle, Run ulang. Token muncul di tab Pengaturan.
5. Firebase Console > Messaging > New campaign > Notifications > isi judul & teks >
   Send test message > tempel token. Atau kirim ke topic "kuliner".
