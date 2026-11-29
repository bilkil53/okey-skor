# Okey Skor

Okey 101 için Android skor tabelası. Bireysel (4 oyuncu) ve eşli (2 takım) mod.

- El başına puan girişi, toplamlar otomatik
- Hazır puanlar: ceza +101, bitiş −101, okeyle bitiş −202
- Geri al, el silme, oyun cihazda saklanır
- En düşük toplam kazanır
- Biten oyunlar geçmişe kaydedilir; oyuncu başına galibiyet ve ortalama puan

## İndir
[Releases](../../releases) sayfasından `okey-skor.apk`.

## Derleme (GitHub Actions)
Sızıntı taraması → lint → birim testleri → imza kontrolü → imzalı APK (R8) → imza doğrulama → Release.

Gerekli repo secret'ları: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
Yayın: `git tag v1.0.0 && git push origin v1.0.0`
