# KankySTB

Android 11+ (minSdk 30) Android TV uydu alıcısı uygulama iskeleti. Proje Kotlin, Coroutines/StateFlow ve Compose for TV kullanır; Mi Box 4K hedeflenmiştir.

## Çalıştırma

Projeyi Android Studio'da açıp `app` yapılandırmasını Android TV cihazı/emülatöründe çalıştırın. `MainActivity` şu anda örnek kanal listesi ve `MockZenviewAdapter` kullanır.

## Donanım entegrasyonu

Next Kanky Link USB tuner + Zenview modülüne ait resmi SDK/protokol ve üretici entegrasyon belgeleri bu depoda bulunmuyor. Bu nedenle `ZenviewAdapter` bilerek donanım komutu göndermez ve bağlantı çağrısında açıkça desteklenmiyor hatası verir. Gerçek protokolü tahmin etmez. Belgeler sağlandığında `ZenviewBridge` üzerinden bağdaştırıcı uygulanmalı ve uygulama başlangıcında mock yerine seçilmelidir.

## Veri ve kullanım

- Kanal kimliği `(sid, tsid, onid)` bileşimidir.
- TKGS birleştirmesi kullanıcı kilitli kanalların adını/numarasını korur; kullanıcı silmelerini görünmez tombstone olarak tutup TKGS'den geri gelmelerini engeller. JSON yedeği kilit bayrağı ve silme kayıtlarını da içerir.
- `ChannelBackup` sürümlü JSON dışa/içe aktarmayı sağlar.
- D-pad yukarı/aşağı kanal değiştirir, rakamlar zap yapar, Menü kanal düzenlemeyi açar, Back açık paneli kapatır.
- Sistem konuşma tanıma ekranı Türkçe (`tr-TR`) metin üretir; `ChannelVoiceSearch` bu metni normalize ederek kanal adı veya tam kanal numarasıyla eşler. Cihazda konuşma tanıma sağlayıcısı bulunmayabilir.
- Tuner bağlantı hatalarında yeniden deneme 1 saniyeden başlar ve en çok 30 saniyeye kadar üstel artar.

Kanal deposu ve tuner şu an bellek içi/mock durumundadır; kalıcı kanal verisi ve üretici SDK bağlantısı sonraki entegrasyon adımlarıdır.
