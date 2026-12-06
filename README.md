# Sinema Film ve Rezervasyon Sistemi

Java 21, JavaFX, Maven ve PostgreSQL kullanılarak geliştirilen masaüstü sinema uygulaması.

## Proje ekibi

- [Ege Ertekin](https://github.com/Egertekin1016)
- [Melda (@meldakahraman)](https://github.com/meldakahraman)

## Özellikler

- ADMIN, STAFF ve CUSTOMER rolleriyle giriş ve rol bazlı ekranlar
- Film, tür ve sinema yönetimi; ekleme, listeleme, güncelleme, silme ve arama
- Film afişleri, favoriler, film ayrıntıları ve yaklaşan seanslar
- Sinema/tarih/seans seçimi, görsel koltuk haritası ve rezervasyon
- Aynı seansta aynı koltuğun tekrar alınmasını engelleyen veritabanı kısıtı
- Çarşamba günleri Halk Günü indirimi
- Rezervasyon e-postası ve yönetim raporları
- PostgreSQL trigger ve stored procedure kullanımı

## Gereksinimler

- JDK 21
- PostgreSQL
- IntelliJ IDEA veya Maven

## İlk kurulum

1. PostgreSQL'de `cinema_reservation` adlı bir veritabanı oluşturun.
2. pgAdmin Query Tool ile sırasıyla `src/main/resources/db/schema.sql` ve `src/main/resources/db/seed.sql` dosyalarını çalıştırın.
3. Her zaman güncel yaklaşan seansların üretilmesi için `src/main/resources/db/migration_rolling_screenings.sql` dosyasını bir kez çalıştırın.
4. `DB_URL`, `DB_USER` ve `DB_PASSWORD` ortam değişkenlerini yerel çalıştırma yapılandırmanızda tanımlayın. Örnek bağlantı adresi: `jdbc:postgresql://localhost:5432/cinema_reservation`.
5. IntelliJ Maven penceresinden `javafx:run` hedefini çalıştırın.

Örnek değişken adlarını `.env.example` dosyasında görebilirsiniz. Gerçek parolaları bu dosyaya veya GitHub'a koymayın. `.idea` ve yerel `.env` dosyaları depoya eklenmez.

## Mevcut veritabanını güncelleme

Mevcut veritabanında yeni özellikleri etkinleştirmek için ilgili migration dosyalarını pgAdmin Query Tool'da bir kez çalıştırın:

- `migration_halk_gunu.sql`: rezervasyon fiyatı/indirim alanları ve çarşamba indirimi
- `migration_rolling_screenings.sql`: bugünden sonraki 10 gün için eksik seansları tamamlama
- `migration_customer_favorites.sql`: kullanıcı-film favori tablosu

Bunlar yeni veritabanında `schema.sql` zaten uygulanmışsa tekrarlanabilir; yine de betik açıklamalarını izleyin ve mevcut veritabanınızı yedekleyin.

## E-posta gönderimi

Rezervasyon e-postası göndermek için IntelliJ çalıştırma yapılandırmasının **Environment variables** alanında şu değişkenleri tanımlayın:

- `CINEMA_MAIL_USER`: gönderici Gmail adresi
- `CINEMA_MAIL_APP_PASSWORD`: bu hesap için Google uygulama şifresi

E-posta ayarları yoksa rezervasyon yine tamamlanır; uygulama gönderim durumunu bildirir. Uygulama şifresini Java koduna, `.env.example` dosyasına veya depoya eklemeyin.

## Diyagramlar

Güncel Mermaid diyagramları `docs/` klasöründedir:

- `ER_Diagram.mmd`: ilişkisel veritabanı ER diyagramı
- `UML_Class_Diagram.mmd`: uygulama sınıfları ve katman ilişkileri
- `Database_UML_Diagram.mmd`: veritabanı tablolarını UML sınıflarıyla gösteren diyagram
- `Reservation_Sequence_Diagram.mmd`: koltuk seçimi ve rezervasyon akışı
- `Role_Navigation_Diagram.mmd`: kullanıcı rollerine göre ekran ve işlem akışı

Dosyalar Mermaid destekleyen bir önizleyicide açılabilir; rapora konulurken ER/UML diyagramlarının görsel çıktısını kullanın.
