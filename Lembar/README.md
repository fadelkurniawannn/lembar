# Lembar — to-do minimalis + widget

Aplikasi to-do native Android (Kotlin, **tanpa dependency apa pun**).

## Kenapa ringan
- Activity framework murni + ListView (tanpa AppCompat/Compose/RecyclerView/Room/coroutines).
- Data: satu berkas JSON kecil, ditulis atomik.
- Widget memakai RemoteViews (digambar proses launcher); `updatePeriodMillis=0`, tanpa service/alarm/worker di latar belakang.
- Release: R8 + shrinkResources.

## Fitur
- Tambah, centang (tap baris), hapus (×), "Bersihkan" tugas selesai.
- Widget 3×2 (bisa di-resize, scroll): tap lingkaran untuk centang langsung dari home screen, tombol + membuka app dengan keyboard siap.
- Tema terang/gelap otomatis mengikuti sistem.

## Build
**Android Studio:** File → Open folder ini → Run (minSdk 26 / Android 8.0+).

**Tanpa komputer (dari HP):** unggah folder ini ke repo GitHub → tab *Actions* → *Build APK* → Run workflow → unduh `Lembar-apk` dari hasil run → pasang APK.

**Command line:** `gradle :app:assembleRelease` (Gradle 8.10+, JDK 17, Android SDK 35).

## Memasang widget
Tekan lama home screen → Widget → Lembar.
