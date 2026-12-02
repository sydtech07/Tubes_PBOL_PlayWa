# Play W.A — World Adventure

Play W.A adalah game RPG desktop dengan antarmuka **Java Swing**. Seluruh UI dan logika game ditulis dalam Java; Spring Data JPA menyimpan akun dan progres ke MySQL.

## Kebutuhan

- JDK 17 atau lebih baru
- MySQL 8 atau kompatibel
- Maven 3.8+ (atau IntelliJ IDEA dengan dukungan Maven)

## Menyiapkan database

1. Jalankan server MySQL.
2. Buka dan jalankan [sql/database.sql](sql/database.sql) di MySQL Workbench atau klien SQL lain. Skrip ini hanya membuat database `playwa`; tabel katalog, akun, inventori, dan jurnal dibuat otomatis oleh JPA.
3. Pengaturan bawaan memakai `localhost:3306`, username `root`, dan password kosong. Untuk konfigurasi lain, atur environment variable berikut sebelum menjalankan aplikasi:

   - `DB_URL` — URL JDBC MySQL
   - `DB_USERNAME` — username MySQL
   - `DB_PASSWORD` — password MySQL

   Nilai yang sama juga dapat diatur di `src/main/resources/application.properties`.

Jika memperbarui database lama dari versi yang sudah memiliki jurnal battle, jalankan [sql/migrate_battle_log.sql](sql/migrate_battle_log.sql) sekali agar transkrip panjang dapat disimpan.

## Menjalankan aplikasi

Di IntelliJ IDEA, buka project Maven, tunggu dependency selesai dimuat, lalu jalankan class `com.playwa.desktop.DesktopLauncher`.

Atau dari terminal pada folder project:

```powershell
mvn spring-boot:run
```

`DesktopLauncher` memulai konteks Spring tanpa web server, kemudian membuka jendela Swing. Jangan jalankan `PlayWaApplication` untuk membuka game desktop.

## Fitur

- Daftar dan masuk akun; password disimpan dalam bentuk hash BCrypt.
- Jelajah untuk mencari material, gold, EXP, atau menghadapi jebakan.
- Perburuan dengan pertarungan giliran: serang, bertahan, gunakan makanan/potion, atau mundur.
- Dungeon bertingkat dengan monster, boss, loot, syarat level, dan biaya stamina.
- Inventori dengan pencarian dan filter; senjata serta armor dapat dipasang.
- Pasar untuk membeli dan menjual item.
- Crafting berbasis resep material, dengan peluang bonus hasil dan EXP.
- Rest bertahap untuk memulihkan HP dan stamina.
- Status karakter, level, EXP, perlengkapan, HP, stamina, dan gold.
- Jurnal menyimpan hingga 30 pertarungan terakhir per akun, termasuk ringkasan dan transkrip.

## Struktur kode

- `activity`, `dungeon`, dan `model` — aturan game, katalog dungeon, serta model pemain, item, dan monster.
- `service` dan `repository` — operasi game dan akses database.
- `ui` — antarmuka Swing.
- `sql/database.sql` — inisialisasi database.

Reset dan hapus akun tersedia dari halaman Akun dan meminta password sebagai konfirmasi. Hapus akun bersifat permanen.
