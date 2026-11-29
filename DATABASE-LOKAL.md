# Menyiapkan database lokal

Proyek ini menyertakan dump database di `src/main/java/mitrasemester1 (1).sql`.
Database teman tidak ikut tersalin saat proyek di-clone; setiap komputer perlu
MySQL sendiri atau terhubung ke server database yang memang bisa diakses bersama.

## Menyiapkan salinan lokal

1. Jalankan MySQL dari Laragon atau XAMPP.
2. Buka phpMyAdmin, buat database bernama `mitrasemester1` (atau atur properti `kasir.db` agar cocok dengan nama database milikmu).
3. Pilih database itu, lalu impor file dump di atas.
4. Setelah dump diimpor, jalankan `database/migrations/007_update_database_for_clone.sql`.
   Skrip ini menyiapkan stok, metode/tabel Midtrans, dan kolom pendukung aplikasi.
5. Jalankan `database/migrations/008_timestamps_audit.sql` untuk menambahkan timestamp
   standar. Kedua skrip memeriksa kolom yang sudah ada sebelum menambahkannya.
6. Jalankan `database/migrations/010_campur_rasa_transaksi.sql` untuk menyimpan pilihan
   beberapa rasa pada satu item transaksi. Aplikasi juga menyiapkan tabel ini saat mulai.
7. Jalankan aplikasi. Saat pertama kali dibuka, aplikasi memindahkan gambar menu lama
   dari kolom BLOB database ke `assets/menu/`, lalu mengubah `menu.gambar` menjadi alamat
   relatif file. Jangan mengubah tipe kolom gambar secara manual sebelum aplikasi pertama
   kali dijalankan. Pengaturan bawaan koneksi adalah `localhost:3306`, user `root`,
   password kosong (konfigurasi Laragon yang terdeteksi).

File gambar menu yang baru disimpan di `assets/menu/`; database hanya menyimpan alamatnya.
Sertakan file gambar di folder tersebut saat commit/push agar gambar ikut tersedia setelah
proyek di-clone oleh anggota tim.

Migrasi 007 sudah menyiapkan struktur database Midtrans. Ikuti `MIDTRANS-SANDBOX.md`
untuk menjalankan backend lokal dan menguji sandbox; jangan jalankan migrasi 004
terpisah jika migrasi 007 berhasil.

Jika MySQL memakai kredensial berbeda, atur properti Java `kasir.db.host`,
`kasir.db.port`, `kasir.db.user`, `kasir.db.password`, dan `kasir.db` saat menjalankan
aplikasi. Jangan simpan password database ke repositori.

## Menyiapkan PIN

Login RFID tetap tersedia untuk akun yang memiliki kartu setelah migrasi. Akun
Yuyut baru adalah PIN-only. Buka `PinUtil.java` di NetBeans lalu pilih **Run File**;
masukkan PIN minimal 4 digit pada dialog. Hash akan disalin ke clipboard. Kolom
database menyimpan hash PBKDF2, bukan PIN asli.

Owner dapat menambahkan akun baru melalui **Setting → Kelola Kasir**. Isi nama dan
peran, lalu atur PIN, UID RFID, atau keduanya. PIN akan di-hash oleh aplikasi dan
akun langsung aktif setelah berhasil disimpan.

Contoh SQL setelah hash dihasilkan:

```sql
UPDATE kasir SET pin_hash = '<hash-yang-dihasilkan>' WHERE nama_kasir = 'Yuyut';
```

Jangan gunakan PIN contoh atau mengirim PIN melalui chat.
