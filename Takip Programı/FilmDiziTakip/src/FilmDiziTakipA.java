import java.util.Scanner;

/**
 * Film / Dizi Takip Uygulaması - A SÜRÜMÜ (kendi yazdığım sürüm)
 * Veriler yalnızca standart dizilerde (paralel diziler) tutulur. ArrayList kullanılmaz.
 */
public class FilmDiziTakipA {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        final int KAPASITE = 50;                       // en fazla 50 kayıt
        String[] adlar = new String[KAPASITE];         // film/dizi adı (arama alanı)
        String[] turler = new String[KAPASITE];        // tür (Aksiyon, Komedi, Dram...)
        String[] durumlar = new String[KAPASITE];      // izleme durumu (İzlendi, İzleniyor, İzlenecek...)
        int kayitSayisi = 0;                           // dizide kaç kayıt var, sonraki boş indeks de budur

        int secim;

        do {
            // ---- ANA MENÜ ----
            System.out.println();
            System.out.println("===== FİLM / DİZİ TAKİP UYGULAMASI =====");
            System.out.println("1. Film/Dizi Ekle");
            System.out.println("2. Film/Dizileri Listele");
            System.out.println("3. Film/Dizi Ara (ada göre)");
            System.out.println("4. Çıkış");
            System.out.print("Seçiminiz: ");

            // Menü girdisi sayı mı? Değilse çökmeden uyarı ver.
            if (sc.hasNextInt()) {
                secim = sc.nextInt();
                sc.nextLine();          // nextInt() sonrası satır sonu tamponunu temizle
            } else {
                sc.nextLine();          // hatalı girdiyi (harf/sembol) tampondan at
                secim = -1;
            }

            switch (secim) {

                case 1: // ---- EKLE ----
                    if (kayitSayisi >= KAPASITE) {
                        // Dizi doluysa yeni kayıt alınmaz (ArrayIndexOutOfBounds önlenir)
                        System.out.println("UYARI: Kapasite dolu! En fazla " + KAPASITE + " kayıt eklenebilir.");
                    } else {
                        // Ad: boş olamaz, geçerli olana kadar tekrar sor
                        String ad = "";
                        while (ad.isEmpty()) {
                            System.out.print("Film/Dizi adı: ");
                            ad = sc.nextLine().trim();
                            if (ad.isEmpty()) {
                                System.out.println("UYARI: Ad boş bırakılamaz!");
                            }
                        }

                        // Tür: boş olamaz
                        String tur = "";
                        while (tur.isEmpty()) {
                            System.out.print("Tür (Aksiyon, Komedi, Dram...): ");
                            tur = sc.nextLine().trim();
                            if (tur.isEmpty()) {
                                System.out.println("UYARI: Tür boş bırakılamaz!");
                            }
                        }

                        // İzleme durumu: boş olamaz
                        String durum = "";
                        while (durum.isEmpty()) {
                            System.out.print("İzleme durumu (İzlendi / İzleniyor / İzlenecek): ");
                            durum = sc.nextLine().trim();
                            if (durum.isEmpty()) {
                                System.out.println("UYARI: İzleme durumu boş bırakılamaz!");
                            }
                        }

                        // Geçerli kayıt, kayitSayisi indeksine yazılır; sonra sayaç artar
                        adlar[kayitSayisi] = ad;
                        turler[kayitSayisi] = tur;
                        durumlar[kayitSayisi] = durum;
                        kayitSayisi++;
                        System.out.println("Kayıt eklendi. (Toplam kayıt: " + kayitSayisi + "/" + KAPASITE + ")");
                    }
                    break;

                case 2: // ---- LİSTELE ----
                    if (kayitSayisi == 0) {
                        System.out.println("Henüz kayıtlı film/dizi yok.");
                    } else {
                        System.out.println("\n--- FİLM / DİZİ LİSTESİ ---");
                        for (int i = 0; i < kayitSayisi; i++) {
                            System.out.printf("%d. %s | %s | %s%n",
                                    (i + 1), adlar[i], turler[i], durumlar[i]);
                        }
                        System.out.println("TOPLAM KAYIT: " + kayitSayisi);
                    }
                    break;

                case 3: // ---- ARA ----
                    if (kayitSayisi == 0) {
                        System.out.println("Aranacak kayıt yok, önce film/dizi ekleyin.");
                    } else {
                        System.out.print("Aranacak film/dizi adı: ");
                        String aranan = sc.nextLine().trim();
                        boolean bulundu = false;   // bulundu bayrağı: mesaj yalnızca bir kez yazılsın
                        for (int i = 0; i < kayitSayisi; i++) {
                            if (adlar[i].equalsIgnoreCase(aranan)) {
                                System.out.printf("Bulundu -> %d. %s | %s | %s%n",
                                        (i + 1), adlar[i], turler[i], durumlar[i]);
                                bulundu = true;
                            }
                        }
                        // Döngü bittikten sonra tek seferde kontrol edilir
                        if (!bulundu) {
                            System.out.println("\"" + aranan + "\" ile eşleşen film/dizi bulunamadı.");
                        }
                    }
                    break;

                case 4: // ---- ÇIKIŞ ----
                    System.out.println("Güle güle! Programdan çıkılıyor...");
                    break;

                default: // 1-4 dışındaki sayı ya da harf
                    System.out.println("UYARI: Geçersiz seçim! Lütfen 1-4 arasında bir sayı girin.");
            }

        } while (secim != 4);   // çıkış seçilene kadar menü tekrarlanır

        sc.close();
    }
}
