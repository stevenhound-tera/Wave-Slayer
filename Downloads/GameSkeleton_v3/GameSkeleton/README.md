# Knight vs Horror - GameSkeleton v3 (NetBeans)

Game side-scrolling: bertahan melawan gelombang monster dari KIRI dan KANAN.
Ada menu utama, pilih hero (4 hero dengan gaya berbeda), pengaturan tombol yang bisa diganti, dan layar Credit.

## Cara membuka di NetBeans
1. Extract zip ini ke folder BARU (jangan dicampur dengan versi lama).
2. NetBeans -> File -> Open Project -> pilih folder `GameSkeleton` (ikon Maven).
3. Klik kanan project -> Clean and Build, lalu Run (F6). Main class: `game.Main`.
   (Pertama kali, Maven butuh internet untuk mengunduh plugin.)

### Kalau project Ant biasa (Java Application)
1. File -> New Project -> Java with Ant -> Java Application (hapus centang "Create Main Class").
2. Salin folder `src/main/java/game` ke `src/` project barumu (jadi `src/game`).
3. Salin folder `src/main/resources/assets` ke `src/` juga (jadi `src/assets`).
4. Set main class ke `game.Main` (Properties -> Run), lalu Run.

## Menu
- **Main** -> pilih hero -> **Mulai**. (Kiri/Kanan atau klik kartu untuk ganti hero; Enter atau klik MULAI.)
- **Credit** -> daftar aset (teksnya diatur di `GameData.CREDITS`).
- **Pengaturan** -> ganti semua tombol. Tiap aksi punya 2 slot. Pilih slot, tekan Enter / klik, lalu tekan tombol baru.
  Esc = batal, Del = kosongkan slot, "Reset Bawaan" = kembali ke tombol awal.
  Kalau tombol baru sudah dipakai aksi lain, tombol itu otomatis dilepas dari aksi tersebut.
  Pengaturan tersimpan otomatis di `~/.knight_vs_horror/keys.properties` (folder user).
- Navigasi menu: panah / W-S / Enter / Esc, atau mouse.

## Tombol bawaan (semua bisa diganti)
| Aksi | Slot 1 | Slot 2 |
|---|---|---|
| Gerak kiri | A | Panah kiri |
| Gerak kanan | D | Panah kanan |
| Lompat | W | Space |
| Serang | J | Z (klik kiri mouse juga menyerang) |
| Skill | K | X |
| Pause | P | Esc |

## Hero
| Hero | Gaya | HP | Kecepatan | Damage / serangan | Kec. serang | Skill (cooldown) |
|---|---|---|---|---|---|---|
| Knight | Seimbang | 100 | 270 | 14 / 16 / 26 (combo 3) | x1.00 | Guling: berguling kebal ke depan (2.5 dtk) |
| Demon Girl - Fase 1 | Kuat tapi rapuh | 55 | 320 | 38 | x1.25 | Tebasan Melesat: melesat sambil menebas, damage 50 (3 dtk) |
| Demon Girl - Fase 2 | Badak (tank), lambat | 240, armor 25% | 175 | 30 | x0.85 | Perisai Baja: kebal 2 dtk lalu hentakan balasan 40 (6 dtk) |
| Gunner | Sangat kuat, skill lama | 90 | 285 | 24 / 26 / 42 (combo 3) | x1.00 | Tembakan Penghancur: menembus semua musuh di depan, damage 120 (5 dtk) |

Skill dipakai dengan menekan tombol Skill; kotak skill di kiri bawah layar menunjukkan cooldown.
Hanya Knight yang punya serangan menukik di udara (tekan serang saat melompat); hero lain menyerang biasa di udara.
Lompat tinggi menghindari serangan darat musuh.

## Pulih HP saat membunuh musuh
| Ukuran musuh | Contoh | HP MC yang pulih |
|---|---|---|
| Kecil | Catto | 10% HP maks |
| Sedang | Mad Ghost, Mage | 15% HP maks |
| Besar | Abomination, Demon Sword | 45% HP maks |
Diatur per musuh lewat `.healPct(...)` di `GameData.java`.

## Aturan wave
- Wave 1 = 8 musuh, wave 2 = 16, wave 3 = 24, ... (8 x nomor wave), muncul bergantian dari kiri/kanan layar.
- Atribut musuh naik tiap wave (HP, damage, kecepatan, kecepatan serang; critical mulai wave 3, regen mulai wave 4,
  armor mulai wave 5). Wave 1 damage musuh kecil (x0.5). Semua rumus ada di `world/WaveData.java`.
- Setelah wave selesai MC pulih 30% HP dan istirahat 4 detik.

## Mengubah / menambah isi game
- `GameData.java`        : daftar HERO, MOBS, background, effect, dan teks CREDITS. Semua dijelaskan di komentarnya.
  - Hero baru = salin satu blok `HEROES.add(new HeroDef(...))` (status, animasi, combo, skill).
  - Skill ada 3 jenis: `SkillDef.dash(...)`, `SkillDef.guard(...)`, `SkillDef.beam(...)`.
  - `.timed(ms, ms, ...)` pada SpriteDef = durasi tiap frame sendiri-sendiri.
- `world/WaveData.java`  : jumlah musuh & atribut tiap wave.
- `Settings.java`        : ukuran jendela, tinggi tanah, gravitasi, lompat, dll. `DEBUG_HITBOX = true` untuk melihat hitbox.

## Struktur kode
- `Main`, `GamePanel` : jendela, game loop, alur layar, HUD
- `ui/`     : `Menus` (menu utama, pilih hero, pengaturan, credit), `ButtonList`, `UI`
- `world/`  : `World`, `WaveData`, `WaveStats`, `Background`, `BgLayer`
- `entity/` : `Player`, `HeroDef`, `SkillDef`, `Mob`, `MobType`, `MobSkill`, `Entity`
- `effect/` : `Effects` (effect, partikel, teks melayang, sinar tembakan, layar getar)
- `core/`   : `Assets`, `Animation`, `SpriteDef`, `Input`, `Keys`, `Sound`, `Draw`

## Kredit & lisensi aset (PENTING)
Gambar di folder `assets/` adalah aset pihak ketiga dan lisensinya (lihat `assets/_licenses/`) umumnya TIDAK mengizinkan
redistribusi file aslinya: Knight, Horror Enemy Pack (AshDeal), Free Pixel Art Forest, Demon Sword, Demon Girls, Character Pack.
Jadi JANGAN meng-upload project ini lengkap dengan folder `assets/` ke tempat publik (GitHub publik, dll.).
Paket Demon Girls dan Character Pack tidak menyertakan file lisensi/nama pembuat; cek halaman aset aslinya dan isi namanya di
`GameData.CREDITS`. Mengumpulkan tugas ke dosen/pribadi tidak masalah.
