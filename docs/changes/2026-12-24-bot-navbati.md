# Bot navbati va ilovani o'chirish: nima qanday edi, qanday bo'ldi

Sana: 2026-12-24. Auditdagi 19-topilma.

## O'zgarishlar

### 1. Ilova o'chishdan oldin navbatni tugatadi

- **Qanday edi:** yangi versiya chiqqanda xotiradagi navbat yo'qolardi. Telegram "olindi" javobini olgani uchun xabarni qayta yubormasdi, odamda "tahlil qilinyapti" yozuvi qolib ketardi.
- **Qanday bo'ldi:** avval web server yangi so'rov olishni to'xtatadi, keyin bot navbati tugashi 70 soniyagacha kutiladi, shundan so'ng Redis va baza yopiladi. Ulgurmasa, logga yoziladi: `Update queue not drained on shutdown`.
- **Qayerda:** `UpdateDispatcher.stop`.

### 2. Yig'ilayotgan albom ham yo'qolmaydi

- **Qanday edi:** albom rasmlari 2 soniya kutilib yig'iladi, bu kutish alohida rejalashtiruvchida edi va o'chishda bekor bo'lardi.
- **Qanday bo'ldi:** kutish ham bot navbatida, o'chishdan oldin u ham tugaydi.
- **Qayerda:** `MediaGroupBuffer`, `UpdateDispatcher.submitForUser`.

### 3. Navbatlar 8 tadan 64 taga ko'paydi

- **Qanday edi:** bir navbatga tushgan odamlar bir-birining AI tahlilini kutardi.
- **Qanday bo'ldi:** navbatlar 64 ta, bunday to'qnashuv ancha kam. Bitta odamning xabarlari oldingidek yuborilgan tartibda ishlaydi.
- **Qayerda:** `UpdateDispatcher.STRIPES`.

### 4. Docker ko'proq kutadi

- **Qanday edi:** Docker standart 10 soniyadan keyin ilovani majburan o'chirardi.
- **Qanday bo'ldi:** 120 soniyagacha kutadi. Ish tugasa, darrov o'chadi.
- **Qayerda:** `deploy/docker-compose.yml`, `stop_grace_period`.

## Serverda nima qilish kerak

Hech narsa: compose fayli `main` ga chiqarganda o'zi yuboriladi. Birinchi chiqarishda hali eski versiya o'chadi, himoya keyingisidan ishlaydi.

## Cheklovlar

Ilova birdan qulasa, majburan o'chirilsa (`kill -9`) yoki server o'chsa, navbatdagi xabarlar yo'qoladi.
