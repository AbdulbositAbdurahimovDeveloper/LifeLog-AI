# Refresh token: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 17-topilma.

## O'zgarishlar

### 1. Eski refresh token 30 soniya qabul qilinadi

- **Qanday edi:** ishlatilgan refresh token ikkinchi marta kelsa, seans darrov yopilardi. Ikki tab, takroriy so'rov yoki yetib kelmagan javob ham odamni tizimdan chiqarib yuborardi.
- **Qanday bo'ldi:** token ishlatilganidan keyin 30 soniya ichida qayta kelsa, seans yopilmaydi va yana yangi juftlik beriladi. Keyinroq kelsa, oldingidek seansning hamma tokenlari bekor bo'ladi.
- **Qayerda:** `RefreshTokenServiceImpl.rotate`, `RefreshTokenRepository`.

Chiqish (`logout`), hamma qurilmadan chiqish, bloklash yoki parolni almashtirish bilan yopilgan seansga imtiyoz berilmaydi. Muddati o'tgan tokenga ham.

## Frontend nima qilishi kerak

1. Bir vaqtda faqat bitta `POST /auth/refresh` ketsin; qolgan so'rovlar uning natijasini kutsin.
2. Tablar orasida ham bitta bo'lsin (`navigator.locks`); navbati kelgan tab avval saqlangan tokenni qayta o'qisin.
3. Yangi `refreshToken` javob kelishi bilan saqlansin, kutib turgan so'rovlar shundan keyin qaytarilsin.
4. Tarmoq xatosida o'sha token bilan 30 soniya ichida bir marta qayta urinish mumkin.
5. Refresh `401` qaytarsa, tokenlar o'chirilib, kirish sahifasi ochilsin; qayta urinilmasin.

## Cheklovlar

O'g'irlangan token aynan shu 30 soniyada ishlatilsa, sezilmaydi.
