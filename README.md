# TakimSavasi

Paper 1.21.11 icin takim savasi, duello, gunluk gorev ve hesap plugini.
Skript yoktur; tum ozellikler tek bir Java plugini icindedir.

Hazir `.jar` dosyasi: sag taraftaki **Releases** bolumunde `latest` surumu.
Dosyayi sunucunun `plugins` klasorune at ve sunucuyu yeniden baslat.
Gereksinim: Paper 1.21.11 ve Java 21.

## Ozellikler

- **Bos lobi dunyasi:** `lobi` dunyasi yoksa bos (void) dunya olarak olusturulur ve kucuk bir platform yapilir. Oyuncu giris yapinca oraya isinlanir.
- **Kayit / giris:** `/register <sifre> <sifre>` ve `/login <sifre>`. Sifreler PBKDF2 ile saklanir. Giris yapmadan hareket, hasar, sohbet ve blok islemleri kapalidir.
- **Takim secim menusu:** Giris yapinca otomatik acilir. Bir tarafta kirmizi, bir tarafta mavi takim vardir. Bloklarin uzerine gelince uye sayisi, lider, glow ve dost atesi bilgisi gorunur.
- **Takim bolgeleri:** Takim secilince oyuncu kendi bolgesine isinlanir. `/warp mavi` veya `/warp kirmizi` ile gidilir. Bolge spawn noktalari ayridir.
- **Glow:** Takim uyeleri kendi renginde parlar (`/warp` gibi oyun ici ayarlardan bagimsiz, `teams.yml` icinde takim basina acilip kapatilir).
- **Dost atesi:** Ayni takimdakiler birbirine vuramaz. Bu ayar takim basina ayridir.
- **Lider taci:** Lider rutbesindeki oyuncunun nickinin ustunde tac isareti gorunur (`tac-oneki` ile degistirilebilir).
- **Sohbet:** Ornek: `(MAVİ) [LIDER] ♛ oyuncu: sa`. Format takim basina ayridir; oyuncu adi takim rengindedir.
- **Takim icinde rutbe:** `/rutbe <oyuncu> <rutbe>`. Her takimin rutbeleri ayridir; oncelik degeri yuksek olan ust rutbedir. Ust rutbeler sadece kendinden dusuk rutbeleri degistirebilir.
- **Toplama:** `/topla` takimi liderin yanina toplar. Bu yetki takim icindeki rutbe ayarindan gelir.
- **Duello:** `/meydanoku <oyuncu>` ile rakip takimdan biri davet edilir. `/kabul` veya `/reddet` yazilir. Kabul edilince ikisi de ayri duello dunyasindaki arenaya isinlanir. Ikisi de `/hazir` yazinca geri sayim baslar ve PvP acilir.
- **Duello odulu:** Kazanan yapilandirilan odul esyalarini ve komutlarini alir. `kaybeden-esyalari-kazanana: true` ise kaybedenin esyalari da kazana verilir. Kazanan ayarlanan sure sonra kendi bolgesine doner. Kaybeden takim bolgesinde yeniden dogar.
- **Gunluk gorevler:** `/gorev` menusu. Gunluk duello kazanma, oyuncu oldurme ve duello oynama gorevleri; tamamlaninca odul esyasi alinir. Gun degisince sifirlanir.
- **Yardim:** `/yardim` komut listesini gosterir.

## Komutlar

| Komut | Aciklama |
|---|---|
| `/register <sifre> <sifre>` | Hesap olusturur |
| `/login <sifre>` | Giris yapar |
| `/takim` | Takim menusu / takim secim menusu |
| `/warp [isim]` | Warp listesi veya takim bolgesine isinlanma |
| `/topla` | Takimi toplar (rutbe yetkisi gerekir) |
| `/meydanoku <oyuncu>` | Karsi takimdan birini duelloya cagirir |
| `/kabul`, `/reddet` | Duello davetini kabul / red |
| `/hazir` | Duello baslamadan hazir ol |
| `/rutbe [oyuncu] [rutbe]` | Takim icinde rutbe listesi / rutbe verme |
| `/gorev` | Gunluk gorev menusu |
| `/yardim` | Yardim listesi |

Turkce karakterli komutlar da calisir: `/takım`, `/yardım`, `/görev`, `/hazır`, `/rütbe`.

### Yonetici komutlari (`takimsavasi.admin` yetkisi, varsayilan op)

| Komut | Aciklama |
|---|---|
| `/ts reload` | Ayarlari yeniden yukler |
| `/ts setlobi` | Bulundugun yeri lobi spawn yapar |
| `/ts takimspawn <takim>` | Bulundugun yeri o takimin bolgesi yapar |
| `/ts setarena <1|2>` | Bulundugun yeri arena spawn 1 veya 2 yapar |
| `/ts takimat <oyuncu> <takim|yok>` | Oyuncuyu takima alir / takimdan cikarir |
| `/ts rutbe <oyuncu> <takim> <rutbe>` | Oyuncunun KENDI takimindaki rutbesini degistirir |
| `/ts sifirla <oyuncu>` | Oyuncunun sifresini sifirlar (yeniden kayit gerekir) |
| `/ts duellobitir` | Aktif duellolari iptal eder |

## Ayarlar ve takimlarin birbirinden bagimsizligi

- `config.yml`: lobi, giris, duello, oduller ve gunluk gorevler.
- `messages.yml`: butun mesajlar ve yardim satirlari.
- `teams.yml`: **her takim kendi bolumunden okunur.** `kirmizi` bolumundeki bir ayar `mavi` takimini etkilemez.
- `data.yml`: oyuncu sifreleri, takim uyeligi, rutbeler ve gorev ilerlemeleri (otomatik olusur).

Her takim icin ayri ayarlanan alanlar:

- gorunen ad, kisa etiket, renk (`renk`), glow, dost atesi, tac ve tac oneki
- maksimum uye, lider rutbesi, secim menusu slotu, warp adi, spawn noktasi
- bayrak gorunumu: `secim-item` ve `menu-bayrak` (malzeme + desenler + isim)
- secim menusu ve takim menusu aciklamalari
- sohbet formati ve isim formati
- rutbeler: her takim kendi rutbelerini, adlarini, oneklerini, onceliklerini ve yetkilerini tanimlar

Rutbe verirken takimlar karismaz:

1. `/rutbe` sadece oyuncunun kendi takiminin rutbe listesine bakar; baska takimda olan rutbe kabul edilmez.
2. Hedef oyuncu ayni takimda degilse islem reddedilir.
3. Rutbe oncelik sirasina uyar; kimse kendine esit veya daha ust rutbe veremez.
4. `/ts rutbe` da oyuncunun kendi takimindaki bir rutbeyi degistirir. Baska takima gecirmek icin once `/ts takimat` kullanilir.
5. Ilk katilan oyuncu takim lideri olur. Lider ayrilirsa en yuksek oncelikli uye yeni lider olur.

## Varsayilan kurulum notlari

- Varsayilan takim spawn noktalari `world` dunyasindadir. Kendi haritana gore `/ts takimspawn kirmizi` ve `/ts takimspawn mavi` ile ayarla.
- `lobi` ve `duello` dunyalari yoksa otomatik olusturulur. Kendi arenen varsa `duello.arena-olustur: false` yapip spawn noktalarini elle ayarla.
- Sunucuda AuthMe gibi baska bir giris plugini varsa `/register` ve `/login` komutlari cakisabilir; bu plugini kullanirken diger giris pluginini kapat.

## Gelistirme

Proje Maven ile derlenir: `mvn clean package` cikti `target/TakimSavasi.jar`.
`main` dalina her gonderimde GitHub Actions jar dosyasini derler ve `latest` surumune ekler.
