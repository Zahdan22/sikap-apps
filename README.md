# SIKAP Mobile

Aplikasi Android **Sistem Informasi Kehadiran & Pengajuan Karyawan** untuk UMKM. Ini versi mobile dari SIKAP web,
dibuat untuk Project Akhir Pengembangan Aplikasi Mobile (PAM).

**Teknologi:** Kotlin · Jetpack Compose (Material 3) · ViewModel + StateFlow · Navigation Compose · Supabase (Auth, Postgres, Storage) · Coil

## Pemenuhan requirement

| Requirement | Implementasi |
| --- | --- |
| Login & Register | `ui/auth` — Supabase Auth email + password, profil dibuat otomatis oleh trigger |
| ViewModel di seluruh aplikasi | `SessionViewModel`, `AuthViewModel`, `ProfileViewModel`, + 1 ViewModel per fitur |
| Upload & tampil gambar dari Cloud Storage | Foto absensi (bucket privat `attendance-photos`, signed URL) dan foto profil (bucket `avatars`) |
| List Compose | `LazyColumn` di semua fitur, `LazyRow` (strip 7 hari jadwal & filter status) |

## Pembagian fitur anggota

| Anggota | Fitur | Tabel | CRUD | File utama |
| --- | --- | --- | --- | --- |
| 1 | Absensi masuk/pulang + foto selfie | `attendance_records` | C, R, D | `ui/attendance`, `AttendanceRepository` |
| 2 | Jadwal kerja (manager membuat jadwal) | `work_schedules` | C, R, U, D | `ui/schedule`, `ScheduleRepository` |
| 3 | Pengajuan izin/sakit/cuti + persetujuan | `leave_requests` | C, R, U, D | `ui/leave`, `LeaveRepository` |
| 4 | Pengajuan lembur + persetujuan | `overtime_requests` | C, R, U, D | `ui/overtime`, `OvertimeRepository` |
| Semua | Login/Register, Edit profil + upload foto | `profiles` | R, U | `ui/auth`, `ui/profile` |

### Peran
- **Karyawan**: absen, melihat jadwal sendiri, mengajukan/membatalkan izin & lembur.
- **Manager**: melihat absensi semua karyawan, membuat/mengubah/menghapus jadwal, menyetujui/menolak izin & lembur.

Semua akun baru adalah karyawan. Hak akses dijaga oleh Row Level Security di database, bukan hanya di aplikasi.

## Struktur kode

```
app/src/main/kotlin/id/ac/ub/sikap/
├── MainActivity.kt
├── data/
│   ├── SupabaseProvider.kt        # client Supabase (Auth, Postgrest, Storage)
│   ├── model/Models.kt            # data class @Serializable
│   └── repository/                # 1 repository per tabel/fitur
├── ui/
│   ├── auth/  attendance/  schedule/  leave/  overtime/  profile/
│   ├── components/                # komponen UI bersama
│   ├── navigation/SikapNavigation.kt
│   └── theme/Theme.kt
└── util/                          # kompres gambar, format tanggal, pesan error
```

## Menyiapkan Supabase

1. Buat project baru di [supabase.com](https://supabase.com).
2. Buat tabel `profiles`, `attendance_records`, `work_schedules`, `leave_requests`, `overtime_requests` beserta RLS-nya, serta bucket Storage `avatars` (publik) dan `attendance-photos` (privat).
3. **Authentication → Sign In / Providers → User Signups**: matikan **Confirm email** supaya akun langsung bisa login setelah register (disarankan untuk demo).
4. **Project Settings → API**: salin **Project URL** dan **anon / publishable key**.
5. Membuat akun manager: register lewat aplikasi, lalu jalankan di SQL Editor:
   ```sql
   update public.profiles set role = 'manager'
   where id = (select id from auth.users where email = 'manager@contoh.com');
   ```

## Menjalankan aplikasi

1. Buka folder `SIKAP Apps` di Android Studio.
2. Salin `local.properties.example` menjadi `local.properties`, lalu isi `SUPABASE_URL` dan `SUPABASE_PUBLISHABLE_KEY`.
3. Sync Gradle, lalu Run ke emulator/perangkat (Android 8.0 / API 26 ke atas).

`local.properties` tidak ikut ke Git. Jangan pernah menaruh `service_role` key di aplikasi Android.
