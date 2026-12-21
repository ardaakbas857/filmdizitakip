import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.Locale;
import java.util.Scanner;

/**
 * Film / Dizi Takip Uygulaması - B SÜRÜMÜ (gelişmiş sürüm)
 * Veriler bellekte standart dizilerde tutulur (ArrayList yok).
 * Kayıtlar dosyaya yazılır, program açılınca otomatik geri yüklenir.
 *
 * Özellikler: film/dizi ayrımı, dizilerde bölüm takibi, filtreli listeleme,
 * kısmi arama (ad/tür), düzenleme, sıralama, silme, rastgele öneri, istatistik.
 */
public class FilmDiziTakipB {

    static final int KAPASITE = 100;
    static final String DOSYA = "film_dizi_kayitlar.txt";
    static final String[] DURUMLAR = {"İzlenecek", "İzleniyor", "İzlendi"};
    static final String[] TIPLER = {"Film", "Dizi"};
    static final Locale TR = Locale.forLanguageTag("tr-TR");

    // Paralel diziler
    static String[] adlar = new String[KAPASITE];
    static int[] tipler = new int[KAPASITE];      // 0: Film, 1: Dizi
    static String[] turler = new String[KAPASITE];
    static int[] durumlar = new int[KAPASITE];    // 0: İzlenecek, 1: İzleniyor, 2: İzlendi
    static int[] puanlar = new int[KAPASITE];     // 0: puanlanmadı, 1-10
    static int[] izlenenBolum = new int[KAPASITE]; // sadece diziler için
    static int[] toplamBolum = new int[KAPASITE];  // sadece diziler için
    static int kayitSayisi = 0;

    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        yukle();

        int secim;
        do {
            System.out.println();
            System.out.println("========== FİLM / DİZİ TAKİP UYGULAMASI (B) ==========");
            System.out.println(" 1. Film/Dizi Ekle");
            System.out.println(" 2. Listele (duruma ve türe göre filtreli)");
            System.out.println(" 3. Ara (ada veya türe göre, kısmi eşleşme)");
            System.out.println(" 4. Düzenle (ad, tür, durum/bölüm, puan)");
            System.out.println(" 5. Dizi Bölümü İlerlet");
            System.out.println(" 6. Kayıt Sil");
            System.out.println(" 7. Sırala (ada göre / puana göre)");
            System.out.println(" 8. Bana Bir Şey Öner (izlenecekler arasından)");
            System.out.println(" 9. İstatistikler");
            System.out.println("10. Kaydet ve Çıkış");
            secim = sayiOku("Seçiminiz: ", 1, 10);

            switch (secim) {
                case 1: ekle(); break;
                case 2: listele(); break;
                case 3: ara(); break;
                case 4: duzenle(); break;
                case 5: bolumIlerlet(); break;
                case 6: sil(); break;
                case 7: sirala(); break;
                case 8: oneriVer(); break;
                case 9: istatistik(); break;
                case 10:
                    kaydet();
                    System.out.println("Kayıtlar kaydedildi. Güle güle!");
                    break;
            }
        } while (secim != 10);

        sc.close();
    }

    // ---------- GİRDİ YARDIMCILARI ----------

    /** Boş olmayan metin ister. ';' karakteri dosya biçimini bozmasın diye ',' yapılır. */
    static String metinOku(String soru, String alanAdi) {
        String metin = "";
        while (metin.isEmpty()) {
            System.out.print(soru);
            metin = sc.nextLine().trim().replace(';', ',');
            if (metin.isEmpty()) {
                System.out.println("UYARI: " + alanAdi + " boş bırakılamaz!");
            }
        }
        return metin;
    }

    /** min-max aralığında tam sayı ister; harf veya aralık dışı girişte tekrar sorar. */
    static int sayiOku(String soru, int min, int max) {
        while (true) {
            System.out.print(soru);
            String giris = sc.nextLine().trim();
            try {
                int sayi = Integer.parseInt(giris);
                if (sayi >= min && sayi <= max) {
                    return sayi;
                }
            } catch (NumberFormatException e) {
                // aşağıdaki uyarı yazdırılır
            }
            System.out.println("UYARI: Lütfen " + min + " ile " + max + " arasında bir sayı girin!");
        }
    }

    static int durumSec() {
        return sayiOku("Durum (1-İzlenecek, 2-İzleniyor, 3-İzlendi): ", 1, 3) - 1;
    }

    static int puanSor(int durum) {
        if (durum == 2) {
            return sayiOku("Puanınız (1-10): ", 1, 10);
        }
        return 0; // izlenmemişse puan yok
    }

    /** Dizide izlenen/toplam bölüme göre durumu otomatik belirler. */
    static int bolumdenDurum(int izlenen, int toplam) {
        if (izlenen == 0) {
            return 0;
        }
        if (izlenen >= toplam) {
            return 2;
        }
        return 1;
    }

    static boolean adVarMi(String ad, int haricIndeks) {
        for (int i = 0; i < kayitSayisi; i++) {
            if (i != haricIndeks && adlar[i].equalsIgnoreCase(ad)) {
                return true;
            }
        }
        return false;
    }

    static String kisalt(String metin, int sinir) {
        if (metin.length() <= sinir) {
            return metin;
        }
        return metin.substring(0, sinir - 2) + "..";
    }

    // ---------- GÖSTERİM ----------

    static String durumMetni(int i) {
        String metin = DURUMLAR[durumlar[i]];
        if (tipler[i] == 1 && durumlar[i] == 1) {
            metin += " (" + izlenenBolum[i] + "/" + toplamBolum[i] + ")";
        }
        return metin;
    }

    static void baslikYaz() {
        System.out.println();
        System.out.printf("%-4s %-26s %-6s %-14s %-20s %-5s%n", "No", "Ad", "Tip", "Tür", "Durum", "Puan");
        System.out.println("------------------------------------------------------------------------------");
    }

    static void satirYaz(int i) {
        String puan = (puanlar[i] == 0) ? "-" : String.valueOf(puanlar[i]);
        System.out.printf("%-4d %-26s %-6s %-14s %-20s %-5s%n",
                (i + 1), kisalt(adlar[i], 26), TIPLER[tipler[i]], kisalt(turler[i], 14), durumMetni(i), puan);
    }

    // ---------- İŞLEMLER ----------

    static void ekle() {
        if (kayitSayisi >= KAPASITE) {
            System.out.println("UYARI: Kapasite dolu! En fazla " + KAPASITE + " kayıt eklenebilir.");
            return;
        }
        String ad = metinOku("Film/Dizi adı: ", "Ad");
        if (adVarMi(ad, -1)) {
            System.out.println("UYARI: \"" + ad + "\" zaten kayıtlı. Değiştirmek için 4. seçeneği kullanın.");
            return;
        }
        int tip = sayiOku("Tip (1-Film, 2-Dizi): ", 1, 2) - 1;
        String tur = metinOku("Tür (Aksiyon, Komedi, Dram...): ", "Tür");

        int izlenen = 0;
        int toplam = 0;
        int durum;
        if (tip == 1) {
            toplam = sayiOku("Toplam bölüm sayısı (1-2000): ", 1, 2000);
            izlenen = sayiOku("İzlediğiniz bölüm sayısı (0-" + toplam + "): ", 0, toplam);
            durum = bolumdenDurum(izlenen, toplam);
            System.out.println("Durum otomatik belirlendi: " + DURUMLAR[durum]);
        } else {
            durum = durumSec();
        }
        int puan = puanSor(durum);

        adlar[kayitSayisi] = ad;
        tipler[kayitSayisi] = tip;
        turler[kayitSayisi] = tur;
        durumlar[kayitSayisi] = durum;
        puanlar[kayitSayisi] = puan;
        izlenenBolum[kayitSayisi] = izlenen;
        toplamBolum[kayitSayisi] = toplam;
        kayitSayisi++;
        kaydet(); // her değişiklikten sonra otomatik kayıt
        System.out.println("Kayıt eklendi. (Toplam: " + kayitSayisi + "/" + KAPASITE + ")");
    }

    static void listele() {
        if (kayitSayisi == 0) {
            System.out.println("Henüz kayıtlı film/dizi yok.");
            return;
        }
        int durumFiltre = sayiOku("Durum filtresi (0-Tümü, 1-İzlenecek, 2-İzleniyor, 3-İzlendi): ", 0, 3) - 1;
        int tipFiltre = sayiOku("Tip filtresi (0-Tümü, 1-Film, 2-Dizi): ", 0, 2) - 1;
        // filtre değeri -1 ise "tümü" demektir

        baslikYaz();
        int gosterilen = 0;
        for (int i = 0; i < kayitSayisi; i++) {
            boolean durumUygun = (durumFiltre == -1 || durumlar[i] == durumFiltre);
            boolean tipUygun = (tipFiltre == -1 || tipler[i] == tipFiltre);
            if (durumUygun && tipUygun) {
                satirYaz(i);
                gosterilen++;
            }
        }
        if (gosterilen == 0) {
            System.out.println("Bu filtreye uyan kayıt bulunamadı.");
        } else {
            System.out.println("Gösterilen kayıt: " + gosterilen);
        }
    }

    static void ara() {
        if (kayitSayisi == 0) {
            System.out.println("Aranacak kayıt yok, önce film/dizi ekleyin.");
            return;
        }
        int alan = sayiOku("Arama alanı (1-Ad, 2-Tür): ", 1, 2);
        System.out.print("Aranacak metin (kısmi yazabilirsiniz): ");
        String aranan = sc.nextLine().trim();
        if (aranan.isEmpty()) {
            System.out.println("UYARI: Arama metni boş bırakılamaz!");
            return;
        }
        String arananKucuk = aranan.toLowerCase(TR);
        boolean bulundu = false;
        for (int i = 0; i < kayitSayisi; i++) {
            String hedef = (alan == 1) ? adlar[i] : turler[i];
            if (hedef.toLowerCase(TR).contains(arananKucuk)) {
                if (!bulundu) {
                    baslikYaz();
                }
                satirYaz(i);
                bulundu = true;
            }
        }
        if (!bulundu) {
            System.out.println("\"" + aranan + "\" ile eşleşen kayıt bulunamadı.");
        }
    }

    static void duzenle() {
        if (kayitSayisi == 0) {
            System.out.println("Düzenlenecek kayıt yok.");
            return;
        }
        int i = sayiOku("Düzenlenecek kaydın sıra numarası (1-" + kayitSayisi + "): ", 1, kayitSayisi) - 1;
        baslikYaz();
        satirYaz(i);

        String ucuncu = (tipler[i] == 1) ? "İzlenen bölüm" : "Durum";
        System.out.println("1-Ad  2-Tür  3-" + ucuncu + "  4-Puan");
        int secenek = sayiOku("Ne düzenlenecek? ", 1, 4);

        if (secenek == 1) {
            String yeniAd = metinOku("Yeni ad: ", "Ad");
            if (adVarMi(yeniAd, i)) {
                System.out.println("UYARI: Bu ada sahip başka bir kayıt var, değişiklik yapılmadı.");
                return;
            }
            adlar[i] = yeniAd;
        } else if (secenek == 2) {
            turler[i] = metinOku("Yeni tür: ", "Tür");
        } else if (secenek == 3) {
            if (tipler[i] == 1) {
                izlenenBolum[i] = sayiOku("İzlenen bölüm (0-" + toplamBolum[i] + "): ", 0, toplamBolum[i]);
                durumlar[i] = bolumdenDurum(izlenenBolum[i], toplamBolum[i]);
            } else {
                durumlar[i] = durumSec();
            }
            if (durumlar[i] != 2) {
                puanlar[i] = 0;
            } else if (puanlar[i] == 0) {
                puanlar[i] = puanSor(2);
            }
        } else {
            if (durumlar[i] != 2) {
                System.out.println("UYARI: Yalnızca izlenmiş (tamamlanmış) kayıtlar puanlanabilir.");
                return;
            }
            puanlar[i] = sayiOku("Yeni puan (1-10): ", 1, 10);
        }
        kaydet();
        System.out.println("Kayıt güncellendi.");
    }

    static void bolumIlerlet() {
        if (kayitSayisi == 0) {
            System.out.println("Kayıt yok.");
            return;
        }
        int i = sayiOku("Dizinin sıra numarası (1-" + kayitSayisi + "): ", 1, kayitSayisi) - 1;
        if (tipler[i] != 1) {
            System.out.println("UYARI: \"" + adlar[i] + "\" bir film, bölüm takibi sadece diziler için.");
            return;
        }
        int kalan = toplamBolum[i] - izlenenBolum[i];
        if (kalan == 0) {
            System.out.println("Bu dizi zaten tamamlanmış.");
            return;
        }
        System.out.println(adlar[i] + ": " + izlenenBolum[i] + "/" + toplamBolum[i] + " bölüm izlendi.");
        int eklenen = sayiOku("Kaç bölüm daha izlediniz? (1-" + kalan + "): ", 1, kalan);
        izlenenBolum[i] += eklenen;
        durumlar[i] = bolumdenDurum(izlenenBolum[i], toplamBolum[i]);
        System.out.println("Güncel ilerleme: " + izlenenBolum[i] + "/" + toplamBolum[i]);
        if (durumlar[i] == 2) {
            System.out.println("Tebrikler, diziyi bitirdiniz!");
            if (puanlar[i] == 0) {
                puanlar[i] = puanSor(2);
            }
        }
        kaydet();
    }

    static void sil() {
        if (kayitSayisi == 0) {
            System.out.println("Silinecek kayıt yok.");
            return;
        }
        int i = sayiOku("Silinecek kaydın sıra numarası (1-" + kayitSayisi + "): ", 1, kayitSayisi) - 1;
        baslikYaz();
        satirYaz(i);

        String onay = "";
        while (!onay.equals("e") && !onay.equals("h")) {
            System.out.print("Emin misiniz? (e/h): ");
            onay = sc.nextLine().trim().toLowerCase(TR);
        }
        if (onay.equals("h")) {
            System.out.println("Silme iptal edildi.");
            return;
        }
        // Sonraki kayıtları bir sola kaydırarak boşluğu kapat
        for (int k = i; k < kayitSayisi - 1; k++) {
            kopyala(k + 1, k);
        }
        kayitSayisi--;
        adlar[kayitSayisi] = null;
        turler[kayitSayisi] = null;
        tipler[kayitSayisi] = 0;
        durumlar[kayitSayisi] = 0;
        puanlar[kayitSayisi] = 0;
        izlenenBolum[kayitSayisi] = 0;
        toplamBolum[kayitSayisi] = 0;
        kaydet();
        System.out.println("Kayıt silindi. (Kalan: " + kayitSayisi + ")");
    }

    /** kaynak indeksindeki kaydı hedef indeksine kopyalar. */
    static void kopyala(int kaynak, int hedef) {
        adlar[hedef] = adlar[kaynak];
        tipler[hedef] = tipler[kaynak];
        turler[hedef] = turler[kaynak];
        durumlar[hedef] = durumlar[kaynak];
        puanlar[hedef] = puanlar[kaynak];
        izlenenBolum[hedef] = izlenenBolum[kaynak];
        toplamBolum[hedef] = toplamBolum[kaynak];
    }

    /** İki kaydın yerini değiştirir (sıralama için). */
    static void takas(int a, int b) {
        String gAd = adlar[a];
        int gTip = tipler[a];
        String gTur = turler[a];
        int gDurum = durumlar[a];
        int gPuan = puanlar[a];
        int gIzl = izlenenBolum[a];
        int gTop = toplamBolum[a];
        kopyala(b, a);
        adlar[b] = gAd;
        tipler[b] = gTip;
        turler[b] = gTur;
        durumlar[b] = gDurum;
        puanlar[b] = gPuan;
        izlenenBolum[b] = gIzl;
        toplamBolum[b] = gTop;
    }

    static void sirala() {
        if (kayitSayisi < 2) {
            System.out.println("Sıralamak için en az 2 kayıt gerekir.");
            return;
        }
        int olcut = sayiOku("Sıralama ölçütü (1-Ada göre A-Z, 2-Puana göre yüksekten düşüğe): ", 1, 2);
        Collator collator = Collator.getInstance(TR);

        // Kabarcık (bubble) sıralaması
        for (int tur = 0; tur < kayitSayisi - 1; tur++) {
            for (int j = 0; j < kayitSayisi - 1 - tur; j++) {
                boolean yerDegistir;
                if (olcut == 1) {
                    yerDegistir = collator.compare(adlar[j], adlar[j + 1]) > 0;
                } else {
                    yerDegistir = puanlar[j] < puanlar[j + 1];
                }
                if (yerDegistir) {
                    takas(j, j + 1);
                }
            }
        }
        kaydet();
        System.out.println("Liste sıralandı. Sonucu görmek için 2. seçeneği kullanabilirsiniz.");
    }

    static void oneriVer() {
        int[] adaylar = new int[KAPASITE];
        int adaySayisi = 0;
        for (int i = 0; i < kayitSayisi; i++) {
            if (durumlar[i] == 0) {
                adaylar[adaySayisi] = i;
                adaySayisi++;
            }
        }
        if (adaySayisi == 0) {
            System.out.println("İzlenecek listenizde kayıt yok. Yeni bir şeyler ekleyin!");
            return;
        }
        int secilen = adaylar[(int) (Math.random() * adaySayisi)];
        System.out.println("Bugünün önerisi:");
        baslikYaz();
        satirYaz(secilen);
    }

    static void istatistik() {
        if (kayitSayisi == 0) {
            System.out.println("İstatistik için önce kayıt ekleyin.");
            return;
        }
        int[] durumSayac = new int[DURUMLAR.length];
        int[] tipSayac = new int[TIPLER.length];
        int puanToplam = 0;
        int puanAdet = 0;
        int enYuksek = -1; // en yüksek puanlı kaydın indeksi
        int izlenenToplamBolum = 0;

        String[] turAdlari = new String[KAPASITE];
        int[] turSayac = new int[KAPASITE];
        int turSayisi = 0;

        for (int i = 0; i < kayitSayisi; i++) {
            durumSayac[durumlar[i]]++;
            tipSayac[tipler[i]]++;
            if (tipler[i] == 1) {
                izlenenToplamBolum += izlenenBolum[i];
            }
            if (puanlar[i] > 0) {
                puanToplam += puanlar[i];
                puanAdet++;
                if (enYuksek == -1 || puanlar[i] > puanlar[enYuksek]) {
                    enYuksek = i;
                }
            }
            // tür dağılımı (büyük/küçük harf duyarsız)
            int bulunan = -1;
            for (int t = 0; t < turSayisi; t++) {
                if (turAdlari[t].equalsIgnoreCase(turler[i])) {
                    bulunan = t;
                }
            }
            if (bulunan == -1) {
                turAdlari[turSayisi] = turler[i];
                turSayac[turSayisi] = 1;
                turSayisi++;
            } else {
                turSayac[bulunan]++;
            }
        }

        System.out.println("\n--------- İSTATİSTİKLER ---------");
        System.out.println("Toplam kayıt   : " + kayitSayisi + "/" + KAPASITE);
        System.out.println("Film / Dizi    : " + tipSayac[0] + " / " + tipSayac[1]);
        for (int d = 0; d < DURUMLAR.length; d++) {
            System.out.printf("%-14s : %d%n", DURUMLAR[d], durumSayac[d]);
        }
        System.out.println("İzlenen dizi bölümü (toplam): " + izlenenToplamBolum);
        if (puanAdet > 0) {
            System.out.printf("Ortalama puan  : %.1f (%d puanlı kayıt)%n", (double) puanToplam / puanAdet, puanAdet);
            System.out.println("En yüksek puan : " + adlar[enYuksek] + " (" + puanlar[enYuksek] + "/10)");
        } else {
            System.out.println("Henüz puanlanmış kayıt yok.");
        }
        System.out.println("Tür dağılımı:");
        for (int t = 0; t < turSayisi; t++) {
            System.out.println("  - " + turAdlari[t] + ": " + turSayac[t]);
        }
    }

    // ---------- DOSYAYA KAYDETME / YÜKLEME ----------

    static void kaydet() {
        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(DOSYA), StandardCharsets.UTF_8))) {
            for (int i = 0; i < kayitSayisi; i++) {
                pw.println(adlar[i] + ";" + tipler[i] + ";" + turler[i] + ";" + durumlar[i] + ";"
                        + puanlar[i] + ";" + izlenenBolum[i] + ";" + toplamBolum[i]);
            }
        } catch (IOException e) {
            System.out.println("UYARI: Kayıtlar dosyaya yazılamadı: " + e.getMessage());
        }
    }

    static void yukle() {
        File dosya = new File(DOSYA);
        if (!dosya.exists()) {
            return; // ilk çalıştırma, yüklenecek kayıt yok
        }
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(dosya), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null && kayitSayisi < KAPASITE) {
                String[] parca = satir.split(";");
                try {
                    String ad;
                    String tur;
                    int tip;
                    int durum;
                    int puan;
                    int izlenen;
                    int toplam;
                    if (parca.length == 7) {
                        ad = parca[0];
                        tip = Integer.parseInt(parca[1]);
                        tur = parca[2];
                        durum = Integer.parseInt(parca[3]);
                        puan = Integer.parseInt(parca[4]);
                        izlenen = Integer.parseInt(parca[5]);
                        toplam = Integer.parseInt(parca[6]);
                    } else if (parca.length == 4) {
                        // eski biçim: ad;tür;durum;puan (hepsi film kabul edilir)
                        ad = parca[0];
                        tur = parca[1];
                        durum = Integer.parseInt(parca[2]);
                        puan = Integer.parseInt(parca[3]);
                        tip = 0;
                        izlenen = 0;
                        toplam = 0;
                    } else {
                        continue; // bozuk satırı atla
                    }
                    boolean gecerli = tip >= 0 && tip <= 1 && durum >= 0 && durum <= 2
                            && puan >= 0 && puan <= 10 && izlenen >= 0 && toplam >= 0 && izlenen <= toplam;
                    if (!gecerli || ad.isEmpty() || tur.isEmpty()) {
                        continue;
                    }
                    adlar[kayitSayisi] = ad;
                    tipler[kayitSayisi] = tip;
                    turler[kayitSayisi] = tur;
                    durumlar[kayitSayisi] = durum;
                    puanlar[kayitSayisi] = puan;
                    izlenenBolum[kayitSayisi] = izlenen;
                    toplamBolum[kayitSayisi] = toplam;
                    kayitSayisi++;
                } catch (NumberFormatException e) {
                    // bozuk satırı atla
                }
            }
            System.out.println(kayitSayisi + " kayıt dosyadan yüklendi.");
        } catch (IOException e) {
            System.out.println("UYARI: Kayıt dosyası okunamadı: " + e.getMessage());
        }
    }
}
