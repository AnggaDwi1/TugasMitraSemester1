package com.mycompany.mavenproject1;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.sql.*;

/**
 * Pusat pengaturan: info toko & struk, KELOLA MENU (tambah/ubah/hapus, gambar, stok), dan varian rasa.
 * Halaman Menu hanya menampilkan hasilnya.
 */
public class SettingPanel extends JPanel {

    static class Kat {
        int id; String nama;
        Kat(int id, String nama) { this.id = id; this.nama = nama; }
        @Override public String toString() { return nama; }
    }

    // ----- toko & struk -----
    JTextField txtToko = new JTextField();
    JTextField txtAlamat = new JTextField();
    JTextField txtFooter = new JTextField();
    // data toko (terpisah dari struk)
    JTextField txtInfoNama = new JTextField();
    JTextField txtInfoAlamat = new JTextField();
    JTextField txtInfoTelp = new JTextField();
    JComboBox<String> cmbKertas = new JComboBox<>(new String[]{"80 mm", "58 mm"});
    JComboBox<String> cmbUkuran = new JComboBox<>(new String[]{"Kecil", "Sedang", "Besar"});
    JComboBox<String> cmbPrinter = new JComboBox<>();
    JCheckBox chkOtomatis = new JCheckBox("Cetak otomatis setelah Konfirmasi");

    // ----- varian rasa -----
    JTable tblRasa = new JTable();
    JTextField txtRasa = new JTextField();
    JTextField txtKet = new JTextField();

    // ----- kelola akun kasir (Owner) -----
    JTable tblKasir = new JTable();
    JTextField txtNamaKasir = new JTextField();
    JTextField txtUidKartu = new JTextField();
    JPasswordField txtPinKasir = new JPasswordField();
    JPasswordField txtKonfirmasiPinKasir = new JPasswordField();
    JComboBox<String> cmbRoleKasir = new JComboBox<>(new String[]{"Karyawan", "Owner"});

    // ----- kelola menu -----
    JTable tblMenu = new JTable();
    JTextField txtNamaMenu = new JTextField();
    JTextField txtHarga = new JTextField();
    JTextField txtStokBiji = new JTextField();
    JTextField txtStokMenu = new JTextField("0");
    JTextField txtIsiPerPorsi = new JTextField("1");
    JComboBox<String> cmbJenisStok = new JComboBox<>(new String[]{"Stok per porsi (menu lain)", "Tahu walik (biji)"});
    JPanel panelStokTahuWalik;
    JPanel barisStokMenu;
    JPanel barisIsiPerPorsi;
    JPanel formMenuPanel;
    JTextArea txtDesk = new JTextArea(3, 15);
    JComboBox<String> cmbStatus = new JComboBox<>(new String[]{"tersedia", "habis"});
    JComboBox<Kat> cmbKat = new JComboBox<>();
    JLabel lblGambar = new JLabel("Belum ada gambar", SwingConstants.CENTER);
    byte[] gambarTerpilih;
    String pathGambarTerpilih;
    JLabel lblLogo = new JLabel("", SwingConstants.CENTER);
    byte[] logoBaru; // logo yang dipilih tapi belum disimpan
    int idMenu = 0;

    public SettingPanel() {
        this(false);
    }

    /** Gunakan mode khusus untuk mengelompokkan daftar menu dan varian rasa di sidebar. */
    public SettingPanel(boolean hanyaKelolaMenu) {
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        add(Tema.judul(hanyaKelolaMenu ? "Kelola Menu" : "Setting"), BorderLayout.NORTH);

        JTabbedPane tab = new JTabbedPane();
        tab.setFont(new Font("SansSerif", Font.BOLD, 13));
        tab.setOpaque(false);
        if (hanyaKelolaMenu) {
            tab.addTab("Daftar Menu & Stok", buatTabMenu());
            tab.addTab("Varian Rasa", sisiKiri(buatKartuRasa(), 640));
        } else {
            tab.addTab("Toko", sisiKiri(buatKartuToko(), 520));
            tab.addTab("Struk", buatTabStruk());
            tab.addTab("Kelola Kasir", buatTabKasir());
            tab.addTab("Logo Aplikasi", sisiKiri(buatKartuLogo(), 520));
        }
        add(tab, BorderLayout.CENTER);

        segarkan();
    }

    /** Kartu dengan lebar tetap di kiri, sisa ruang dibiarkan kosong. */
    private JPanel sisiKiri(Tema.Kartu kartu, int lebar) {
        kartu.setPreferredSize(new Dimension(lebar, 0));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        p.add(kartu, BorderLayout.WEST);
        return p;
    }

    // =====================================================
    //  TAB 1: INFO TOKO (tidak terkait struk)
    // =====================================================
    Tema.Kartu buatKartuToko() {
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.setOpaque(false);
        form.add(new JLabel("Nama toko"));  form.add(txtInfoNama);
        form.add(new JLabel("Alamat"));     form.add(txtInfoAlamat);
        form.add(new JLabel("No. telepon")); form.add(txtInfoTelp);

        JButton btnSimpan = Tema.tombol("Simpan Info Toko", Tema.BIRU);
        btnSimpan.addActionListener(e -> simpanInfoToko());

        JLabel info = new JLabel(infoDatabase());
        info.setForeground(Tema.ABU);

        Tema.Kartu k = new Tema.Kartu();
        k.setLayout(new BorderLayout(0, 10));
        k.add(new JLabel("<html><b>Info Toko</b></html>"), BorderLayout.NORTH);
        JPanel tengah = new JPanel(new BorderLayout());
        tengah.setOpaque(false);
        tengah.add(form, BorderLayout.NORTH);
        k.add(tengah, BorderLayout.CENTER);
        JPanel bawah = new JPanel(new GridLayout(0, 1, 0, 8));
        bawah.setOpaque(false);
        bawah.add(btnSimpan);
        bawah.add(info);
        k.add(bawah, BorderLayout.SOUTH);
        return k;
    }

    // =====================================================
    //  TAB 2: STRUK (nama/alamat/pesan struk, pengaturan + pratinjau langsung)
    // =====================================================
    private final Struk.PreviewArea areaStruk = new Struk.PreviewArea();
    private final JPanel kertasStruk = new JPanel(new BorderLayout());

    JPanel buatTabStruk() {
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.setOpaque(false);
        form.add(new JLabel("Nama toko"));           form.add(txtToko);
        form.add(new JLabel("Alamat"));              form.add(txtAlamat);
        form.add(new JLabel("Pesan bawah struk"));   form.add(txtFooter);
        form.add(new JLabel("Lebar kertas"));        form.add(cmbKertas);
        form.add(new JLabel("Ukuran huruf struk"));  form.add(cmbUkuran);
        form.add(new JLabel("Printer struk"));       form.add(cmbPrinter);
        form.add(chkOtomatis);

        JLabel petunjuk = new JLabel("<html>Pratinjau di kanan berubah langsung saat pengaturan diubah, "
                + "tanpa mencetak.</html>");
        petunjuk.setForeground(Tema.ABU);

        JButton btnSimpan = Tema.tombol("Simpan Pengaturan", Tema.BIRU);
        btnSimpan.addActionListener(e -> simpanToko());

        Tema.Kartu kiri = new Tema.Kartu();
        kiri.setLayout(new BorderLayout(0, 10));
        kiri.setPreferredSize(new Dimension(380, 0));
        kiri.add(new JLabel("<html><b>Pengaturan Struk</b></html>"), BorderLayout.NORTH);
        JPanel tengah = new JPanel(new BorderLayout(0, 10));
        tengah.setOpaque(false);
        tengah.add(form, BorderLayout.NORTH);
        tengah.add(petunjuk, BorderLayout.CENTER);
        kiri.add(tengah, BorderLayout.CENTER);
        kiri.add(btnSimpan, BorderLayout.SOUTH);

        // ----- pratinjau: kertas putih di atas latar abu muda -----
        areaStruk.setEditable(false);
        areaStruk.setOpaque(false);
        areaStruk.setForeground(Color.BLACK);
        areaStruk.setMargin(new Insets(0, 0, 0, 0));
        kertasStruk.setBackground(Color.WHITE);
        kertasStruk.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.GARIS),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));
        kertasStruk.add(areaStruk, BorderLayout.CENTER);

        JPanel meja = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        meja.setBackground(new Color(0xF3EBDD));
        meja.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        meja.add(kertasStruk);
        JScrollPane scroll = new JScrollPane(meja);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        Tema.Kartu kanan = new Tema.Kartu();
        kanan.setLayout(new BorderLayout(0, 10));
        kanan.add(new JLabel("<html><b>Pratinjau Struk</b></html>"), BorderLayout.NORTH);
        kanan.add(scroll, BorderLayout.CENTER);

        // pratinjau ikut berubah saat nama/alamat/footer/kertas/ukuran diubah
        javax.swing.event.DocumentListener dl = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { perbaruiPratinjau(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { perbaruiPratinjau(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { perbaruiPratinjau(); }
        };
        txtToko.getDocument().addDocumentListener(dl);
        txtAlamat.getDocument().addDocumentListener(dl);
        txtFooter.getDocument().addDocumentListener(dl);
        cmbKertas.addActionListener(e -> perbaruiPratinjau());
        cmbUkuran.addActionListener(e -> perbaruiPratinjau());

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        p.add(kiri, BorderLayout.WEST);
        p.add(kanan, BorderLayout.CENTER);
        return p;
    }

    /** Menyusun ulang teks struk contoh dari isi form saat ini (belum perlu disimpan). */
    void perbaruiPratinjau() {
        int mm = cmbKertas.getSelectedIndex() == 1 ? 58 : 80;
        int lebar = Pengaturan.lebar(mm, cmbUkuran.getSelectedIndex());
        areaStruk.setIsiStruk(Struk.contoh(txtToko.getText().trim(), txtAlamat.getText().trim(),
                txtFooter.getText().trim(), lebar));

        // lebar kertas di layar mengikuti 80 mm / 58 mm; huruf dikecilkan sampai 1 baris penuh muat
        int kertasPx = mm == 58 ? 250 : 340;
        int tersedia = kertasPx - 2 * 14 - 2;
        int ukuran = 16;
        Font f = new Font(Font.MONOSPACED, Font.PLAIN, ukuran);
        while (ukuran > 6) {
            f = new Font(Font.MONOSPACED, Font.PLAIN, ukuran);
            if (areaStruk.getFontMetrics(f).charWidth('0') * lebar <= tersedia) break;
            ukuran--;
        }
        areaStruk.setFont(f);
        int tinggi = areaStruk.getPreferredSize().height + 2 * 14 + 2;
        kertasStruk.setPreferredSize(new Dimension(kertasPx, tinggi));
        kertasStruk.revalidate();
        kertasStruk.repaint();
    }

    String infoDatabase() {
        try (Connection c = Koneksi.get()) {
            return "Database terhubung: " + c.getCatalog();
        } catch (SQLException e) {
            return "Database TIDAK terhubung";
        }
    }

    void simpanInfoToko() {
        Pengaturan.put("tokoNama", txtInfoNama.getText().trim());
        Pengaturan.put("tokoAlamat", txtInfoAlamat.getText().trim());
        Pengaturan.put("tokoTelp", txtInfoTelp.getText().trim());
        JOptionPane.showMessageDialog(this, "Info toko tersimpan");
    }

    void simpanToko() {
        Pengaturan.put("namaToko", txtToko.getText().trim());
        Pengaturan.put("alamat", txtAlamat.getText().trim());
        Pengaturan.put("footer", txtFooter.getText().trim());
        Pengaturan.put("kertas", cmbKertas.getSelectedIndex() == 0 ? "80" : "58");
        Pengaturan.put("ukuran", String.valueOf(cmbUkuran.getSelectedIndex()));
        Pengaturan.put("printer", cmbPrinter.getSelectedIndex() <= 0 ? "" : (String) cmbPrinter.getSelectedItem());
        Pengaturan.put("otomatis", chkOtomatis.isSelected() ? "1" : "0");
        JOptionPane.showMessageDialog(this, "Pengaturan tersimpan");
    }

    // =====================================================
    //  TAB 2: KELOLA MENU
    // =====================================================
    JPanel buatTabMenu() {
        // ----- tabel menu -----
        Tema.gayaTabel(tblMenu);
        tblMenu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblMenu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) isiFormMenu();
        });
        Tema.Kartu kartuTabel = new Tema.Kartu();
        kartuTabel.setLayout(new BorderLayout(0, 8));
        JLabel petunjuk = new JLabel("Semua varian tahu walik memakai satu stok bersama; isi per porsi diatur per menu.");
        petunjuk.setForeground(Tema.ABU);
        kartuTabel.add(petunjuk, BorderLayout.NORTH);
        kartuTabel.add(new JScrollPane(tblMenu), BorderLayout.CENTER);

        // ----- form -----
        txtDesk.setLineWrap(true);
        txtDesk.setWrapStyleWord(true);

        JPanel form = new JPanel();
        formMenuPanel = form;
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        lblGambar.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
        lblGambar.setForeground(Tema.ABU);
        JButton btnPilihGambar = new JButton("Pilih Gambar...");
        JButton btnHapusGambar = new JButton("Hapus Gambar");
        gayaTombolRingan(btnPilihGambar);
        gayaTombolRingan(btnHapusGambar);
        btnPilihGambar.addActionListener(e -> pilihGambar());
        btnHapusGambar.addActionListener(e -> setGambar(null));
        JPanel aksiGambar = new JPanel(new GridLayout(1, 2, 6, 0));
        aksiGambar.setOpaque(false);
        aksiGambar.add(btnPilihGambar);
        aksiGambar.add(btnHapusGambar);
        aksiGambar.setPreferredSize(new Dimension(300, 34));
        aksiGambar.setMaximumSize(new Dimension(300, 34));

        tambahKolom(form, "Gambar menu", lblGambar);
        form.add(Box.createVerticalStrut(6));
        aksiGambar.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.add(aksiGambar);
        panelStokTahuWalik = new JPanel();
        panelStokTahuWalik.setLayout(new BoxLayout(panelStokTahuWalik, BoxLayout.Y_AXIS));
        panelStokTahuWalik.setOpaque(false);
        panelStokTahuWalik.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.GARIS, 1, true),
                BorderFactory.createEmptyBorder(9, 10, 9, 10)));
        panelStokTahuWalik.setAlignmentX(Component.CENTER_ALIGNMENT);
        panelStokTahuWalik.setMaximumSize(new Dimension(300, 145));
        JLabel judulStokBersama = new JLabel("Persediaan tahu walik bersama");
        judulStokBersama.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel petunjukStokBersama = new JLabel("Total biji tersedia untuk semua varian.");
        petunjukStokBersama.setFont(new Font("SansSerif", Font.PLAIN, 10));
        petunjukStokBersama.setForeground(Tema.ABU);
        txtStokBiji.setMaximumSize(new Dimension(280, 34));
        txtStokBiji.setPreferredSize(new Dimension(280, 34));
        panelStokTahuWalik.add(judulStokBersama);
        panelStokTahuWalik.add(Box.createVerticalStrut(3));
        panelStokTahuWalik.add(petunjukStokBersama);
        panelStokTahuWalik.add(Box.createVerticalStrut(5));
        panelStokTahuWalik.add(txtStokBiji);
        JButton btnSimpanStok = Tema.tombol("Simpan Stok Tahu Walik", Tema.HIJAU);
        btnSimpanStok.addActionListener(e -> simpanStokBiji());
        btnSimpanStok.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnSimpanStok.setMaximumSize(new Dimension(280, 32));
        panelStokTahuWalik.add(Box.createVerticalStrut(5));
        panelStokTahuWalik.add(btnSimpanStok);
        tambahKolom(form, "Nama menu", txtNamaMenu);
        tambahKolom(form, "Harga", txtHarga);
        tambahKolom(form, "Jenis menu", cmbJenisStok);
        form.add(Box.createVerticalStrut(8));
        form.add(panelStokTahuWalik);
        barisStokMenu = tambahKolom(form, "Stok menu lain (porsi)", txtStokMenu);
        barisIsiPerPorsi = tambahKolom(form, "Isi tahu walik per porsi (biji)", txtIsiPerPorsi);
        cmbJenisStok.addActionListener(e -> sesuaikanFormJenisStok());
        tambahKolom(form, "Kategori", cmbKat);
        tambahKolom(form, "Status", cmbStatus);
        JScrollPane scrollDesk = new JScrollPane(txtDesk);
        scrollDesk.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
        scrollDesk.getViewport().setBackground(Color.WHITE);
        tambahKolom(form, "Deskripsi", scrollDesk);

        JButton btnSimpan = Tema.tombol("Simpan", Tema.BIRU);
        JButton btnHapus = Tema.tombol("Hapus", Tema.MERAH);
        JButton btnBaru = new JButton("Baru / Kosongkan");
        btnSimpan.addActionListener(e -> simpanMenu());
        btnHapus.addActionListener(e -> hapusMenu());
        btnBaru.addActionListener(e -> kosongkanMenu());

        JPanel tombol = new JPanel(new GridLayout(0, 2, 6, 6));
        tombol.setOpaque(false);
        tombol.add(btnSimpan);
        tombol.add(btnHapus);
        tombol.add(btnBaru);

        Tema.Kartu kartuForm = new Tema.Kartu();
        kartuForm.setLayout(new BorderLayout(0, 8));
        kartuForm.setPreferredSize(new Dimension(350, 0));
        JScrollPane scrollForm = new JScrollPane(form);
        scrollForm.setBorder(null);
        scrollForm.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollForm.setOpaque(false);
        scrollForm.getViewport().setOpaque(false);
        scrollForm.getVerticalScrollBar().setUnitIncrement(18);
        kartuForm.add(new JLabel("<html><b>Form Menu</b></html>"), BorderLayout.NORTH);
        kartuForm.add(scrollForm, BorderLayout.CENTER);
        kartuForm.add(tombol, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        p.add(kartuTabel, BorderLayout.CENTER);
        p.add(kartuForm, BorderLayout.EAST);
        return p;
    }

    private JPanel tambahKolom(JPanel panel, String judul, JComponent isi) {
        JLabel label = new JLabel(judul);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        label.setHorizontalAlignment(SwingConstants.LEFT);
        isi.setAlignmentX(Component.CENTER_ALIGNMENT);
        int tinggi = isi == lblGambar ? 140 : isi instanceof JScrollPane ? 84 : 36;
        isi.setPreferredSize(new Dimension(300, tinggi));
        isi.setMaximumSize(new Dimension(300, tinggi));
        JPanel kolom = new JPanel();
        kolom.setLayout(new BoxLayout(kolom, BoxLayout.Y_AXIS));
        kolom.setOpaque(false);
        kolom.setMaximumSize(new Dimension(300, tinggi + 35));
        kolom.setAlignmentX(Component.CENTER_ALIGNMENT);
        kolom.add(Box.createVerticalStrut(10));
        // label dibungkus agar rata kiri sejajar dengan kolom 300px
        JPanel baris = new JPanel(new BorderLayout());
        baris.setOpaque(false);
        baris.setMaximumSize(new Dimension(300, 20));
        baris.setAlignmentX(Component.CENTER_ALIGNMENT);
        baris.add(label, BorderLayout.WEST);
        kolom.add(baris);
        kolom.add(Box.createVerticalStrut(5));
        kolom.add(isi);
        panel.add(kolom);
        return kolom;
    }

    private void gayaTombolRingan(JButton tombol) {
        tombol.setFocusPainted(false);
        tombol.setBackground(Tema.BG);
        tombol.setForeground(Tema.COKELAT);
        tombol.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
    }

    void muatMenu() {
        cmbKat.removeAllItems();
        try (Connection c = Koneksi.get();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT id_kategori, nama_kategori FROM kategori_menu ORDER BY nama_kategori")) {
            while (rs.next()) cmbKat.addItem(new Kat(rs.getInt(1), rs.getString(2)));
        } catch (SQLException e) {
            Db.error(e);
        }
        tblMenu.setModel(Db.kueri(
                "SELECT m.id_menu, m.nama_menu, COALESCE(k.nama_kategori,'-'), CAST(m.harga AS UNSIGNED), "
              + "m.status, COALESCE(m.deskripsi,''), m.jenis_stok, "
              + "CASE WHEN m.jenis_stok='TAHU_WALIK' THEN COALESCE(s.jumlah_biji,0) ELSE m.stok END, m.isi_per_porsi "
              + "FROM menu m LEFT JOIN kategori_menu k ON k.id_kategori=m.id_kategori "
              + "LEFT JOIN stok_tahu_walik s ON s.id=1 WHERE m.dihapus=0 ORDER BY m.id_menu",
                new String[]{"No", "Menu", "Kategori", "Harga", "Status", "Deskripsi", "Jenis stok", "Stok tersedia*", "Isi/porsi (biji)"}));
        Tema.kolomNomorUrut(tblMenu, 0);
        muatStokBiji();
        kosongkanMenu();
    }

    void isiFormMenu() {
        int row = tblMenu.getSelectedRow();
        if (row < 0) return;
        DefaultTableModel m = (DefaultTableModel) tblMenu.getModel();
        idMenu = Integer.parseInt(m.getValueAt(row, 0).toString());
        txtNamaMenu.setText(m.getValueAt(row, 1).toString());
        txtHarga.setText(m.getValueAt(row, 3).toString());
        cmbStatus.setSelectedItem(m.getValueAt(row, 4).toString());
        txtDesk.setText(m.getValueAt(row, 5).toString());
        cmbJenisStok.setSelectedIndex("TAHU_WALIK".equalsIgnoreCase(m.getValueAt(row, 6).toString()) ? 1 : 0);
        txtStokMenu.setText("PORSI".equalsIgnoreCase(m.getValueAt(row, 6).toString())
                ? m.getValueAt(row, 7).toString() : "0");
        txtIsiPerPorsi.setText(m.getValueAt(row, 8).toString());
        sesuaikanFormJenisStok();
        muatGambar(idMenu);
        String namaKat = m.getValueAt(row, 2).toString();
        for (int i = 0; i < cmbKat.getItemCount(); i++) {
            if (cmbKat.getItemAt(i).nama.equals(namaKat)) { cmbKat.setSelectedIndex(i); break; }
        }
    }

    void kosongkanMenu() {
        idMenu = 0;
        tblMenu.clearSelection();
        txtNamaMenu.setText("");
        txtHarga.setText("");
        cmbJenisStok.setSelectedIndex(0);
        txtStokMenu.setText("0");
        txtIsiPerPorsi.setText("1");
        sesuaikanFormJenisStok();
        txtDesk.setText("");
        setGambar(null);
        cmbStatus.setSelectedIndex(0);
        if (cmbKat.getItemCount() > 0) cmbKat.setSelectedIndex(0);
    }

    /** Pilih ulang baris menu di tabel setelah data dimuat ulang. */
    private void pilihBaris(int id) {
        for (int i = 0; i < tblMenu.getRowCount(); i++) {
            if (Integer.parseInt(tblMenu.getValueAt(i, 0).toString()) == id) {
                tblMenu.setRowSelectionInterval(i, i);
                tblMenu.scrollRectToVisible(tblMenu.getCellRect(i, 0, true));
                return;
            }
        }
    }

    void simpanMenu() {
        String nama = txtNamaMenu.getText().trim();
        if (nama.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama menu belum diisi");
            return;
        }
        double harga;
        try {
            harga = Double.parseDouble(txtHarga.getText().trim());
            if (harga <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Harga harus berupa angka lebih dari 0");
            return;
        }
        int stokMenu;
        try {
            stokMenu = Integer.parseInt(txtStokMenu.getText().trim());
            if (stokMenu < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Stok porsi harus berupa angka bulat 0 atau lebih");
            return;
        }
        int isiPerPorsi;
        try {
            isiPerPorsi = Integer.parseInt(txtIsiPerPorsi.getText().trim());
            if (isiPerPorsi <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Isi tahu walik per porsi harus minimal 1 biji");
            return;
        }
        String jenisStok = cmbJenisStok.getSelectedIndex() == 1 ? "TAHU_WALIK" : "PORSI";
        Kat kat = (Kat) cmbKat.getSelectedItem();
        String desk = txtDesk.getText().trim();
        final boolean baru = idMenu == 0;
        final int idLama = idMenu;
        final int jenisSebelumSimpan = cmbJenisStok.getSelectedIndex();
        String pathLama = pathGambarTerpilih;
        String pathSimpan = pathGambarTerpilih;
        boolean assetBaru = false;

        try {
            if (gambarTerpilih != null && pathSimpan == null) {
                pathSimpan = GambarMenu.simpanAsset(gambarTerpilih);
                assetBaru = true;
            }
            try (Connection c = Koneksi.get()) {
                c.setAutoCommit(false);
                try {
                    if (baru) {
                        int idBaru;
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO menu (id_kategori, nama_menu, harga, deskripsi, status, gambar, stok, jenis_stok, isi_per_porsi) VALUES (?,?,?,?,?,?, ?,?,?)",
                                Statement.RETURN_GENERATED_KEYS)) {
                            if (kat == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, kat.id);
                            ps.setString(2, nama);
                            ps.setDouble(3, harga);
                            ps.setString(4, desk.isEmpty() ? null : desk);
                            ps.setString(5, (String) cmbStatus.getSelectedItem());
                            ps.setString(6, pathSimpan);
                            ps.setInt(7, "PORSI".equals(jenisStok) ? stokMenu : 0);
                            ps.setString(8, jenisStok);
                            ps.setInt(9, isiPerPorsi);
                            ps.executeUpdate();
                            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); idBaru = k.getInt(1); }
                        }
                        // menu baru otomatis boleh pakai semua rasa
                        try (PreparedStatement ps = c.prepareStatement(
                                "INSERT INTO menu_varian (id_menu, id_rasa) SELECT ?, id_rasa FROM varian_rasa")) {
                            ps.setInt(1, idBaru);
                            ps.executeUpdate();
                        }
                    } else {
                        try (PreparedStatement ps = c.prepareStatement(
                                "UPDATE menu SET id_kategori=?, nama_menu=?, harga=?, deskripsi=?, status=?, gambar=?, stok=?, jenis_stok=?, isi_per_porsi=? WHERE id_menu=?")) {
                            if (kat == null) ps.setNull(1, Types.INTEGER); else ps.setInt(1, kat.id);
                            ps.setString(2, nama);
                            ps.setDouble(3, harga);
                            ps.setString(4, desk.isEmpty() ? null : desk);
                            ps.setString(5, (String) cmbStatus.getSelectedItem());
                            ps.setString(6, pathSimpan);
                            ps.setInt(7, "PORSI".equals(jenisStok) ? stokMenu : 0);
                            ps.setString(8, jenisStok);
                            ps.setInt(9, isiPerPorsi);
                            ps.setInt(10, idLama);
                            ps.executeUpdate();
                        }
                    }
                    c.commit();
                } catch (SQLException e) {
                    c.rollback();
                    throw e;
                }
            }
            pathGambarTerpilih = pathSimpan;
            if (pathLama != null && !pathLama.equals(pathSimpan)) GambarMenu.hapusAsset(pathLama);
            muatMenu();
            if (baru) cmbJenisStok.setSelectedIndex(jenisSebelumSimpan);
            if (!baru) pilihBaris(idLama);
            JOptionPane.showMessageDialog(this, baru ? "Menu baru ditambahkan" : "Perubahan menu tersimpan");
        } catch (SQLException | IOException e) {
            if (assetBaru) GambarMenu.hapusAsset(pathSimpan);
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + e.getMessage());
        }
    }

    private void muatStokBiji() {
        try (Connection c = Koneksi.get();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT jumlah_biji FROM stok_tahu_walik WHERE id=1")) {
            txtStokBiji.setText(rs.next() ? String.valueOf(rs.getInt(1)) : "0");
        } catch (SQLException e) {
            txtStokBiji.setText("0");
        }
    }

    private void sesuaikanFormJenisStok() {
        boolean tahuWalik = cmbJenisStok.getSelectedIndex() == 1;
        txtStokMenu.setEnabled(!tahuWalik);
        txtIsiPerPorsi.setEnabled(tahuWalik);
        if (barisStokMenu != null) barisStokMenu.setVisible(!tahuWalik);
        if (barisIsiPerPorsi != null) barisIsiPerPorsi.setVisible(tahuWalik);
        if (panelStokTahuWalik != null) panelStokTahuWalik.setVisible(tahuWalik);
        if (formMenuPanel != null) {
            formMenuPanel.revalidate();
            formMenuPanel.repaint();
        }
    }

    private void simpanStokBiji() {
        int jumlah;
        try {
            jumlah = Integer.parseInt(txtStokBiji.getText().trim());
            if (jumlah < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Stok harus berupa angka bulat 0 atau lebih.");
            return;
        }
        try (Connection c = Koneksi.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO stok_tahu_walik (id, jumlah_biji) VALUES (1, ?) "
                   + "ON DUPLICATE KEY UPDATE jumlah_biji=VALUES(jumlah_biji)")) {
            ps.setInt(1, jumlah);
            ps.executeUpdate();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan stok: " + e.getMessage());
            return;
        }
        int jenisSebelumSimpan = cmbJenisStok.getSelectedIndex();
        muatMenu();
        cmbJenisStok.setSelectedIndex(jenisSebelumSimpan);
        JOptionPane.showMessageDialog(this, "Stok persediaan tersimpan: " + jumlah + " biji.");
    }

    void hapusMenu() {
        if (idMenu == 0) {
            JOptionPane.showMessageDialog(this, "Pilih menu di tabel dulu");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this, "Hapus menu \"" + txtNamaMenu.getText() + "\"?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        final int id = idMenu;
        String info = null;
        try (Connection c = Koneksi.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM menu_varian WHERE id_menu=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM menu WHERE id_menu=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                // 1451 = masih dipakai tabel lain (menu sudah pernah terjual)
                if (e.getErrorCode() != 1451 && !(e instanceof java.sql.SQLIntegrityConstraintViolationException)) throw e;
                // Riwayat penjualan harus tetap utuh, jadi menu disembunyikan dari semua daftar.
                try (PreparedStatement ps = c.prepareStatement("UPDATE menu SET dihapus=1 WHERE id_menu=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
                info = "Menu ini sudah pernah terjual, jadi dihapus dari daftar menu.\n"
                     + "Riwayat transaksi dan laporan penjualan tetap tersimpan.";
            }
        } catch (SQLException e) {
            Db.error(e);
            return;
        }
        muatMenu();
        if (info != null) JOptionPane.showMessageDialog(this, info);
    }

    // ----- gambar menu -----
    private void pilihGambar() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih gambar menu");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Gambar (JPG, PNG, GIF, WebP)", "jpg", "jpeg", "png", "gif", "webp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            BufferedImage image = ImageIO.read(chooser.getSelectedFile());
            if (image == null) throw new IOException("File bukan gambar yang didukung.");
            setGambar(GambarMenu.keWebp(image));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal membaca gambar: " + ex.getMessage());
        }
    }

    private void muatGambar(int id) {
        try (Connection c = Koneksi.get(); PreparedStatement ps = c.prepareStatement("SELECT gambar FROM menu WHERE id_menu=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { setGambar(null); return; }
                String path = rs.getString(1);
                byte[] bytes = GambarMenu.bacaAsset(path);
                setGambar(bytes);
                pathGambarTerpilih = path;
            }
        } catch (SQLException | IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat gambar: " + ex.getMessage());
        }
    }

    private void setGambar(byte[] bytes) {
        gambarTerpilih = bytes;
        pathGambarTerpilih = null;
        if (bytes == null || bytes.length == 0) {
            lblGambar.setIcon(null);
            lblGambar.setText("Belum ada gambar");
            return;
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) throw new IOException("Data gambar tidak valid.");
            // muat dalam kotak 296x136 tanpa merusak proporsi
            double s = Math.min(296.0 / image.getWidth(), 136.0 / image.getHeight());
            int w = Math.max(1, (int) Math.round(image.getWidth() * s));
            int h = Math.max(1, (int) Math.round(image.getHeight() * s));
            lblGambar.setText("");
            lblGambar.setIcon(new ImageIcon(image.getScaledInstance(w, h, Image.SCALE_SMOOTH)));
        } catch (IOException ex) {
            lblGambar.setIcon(null);
            lblGambar.setText("Gambar tidak valid");
        }
    }

    // =====================================================
    //  TAB 3: VARIAN RASA
    // =====================================================
    Tema.Kartu buatKartuRasa() {
        Tema.gayaTabel(tblRasa);
        tblRasa.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton btnTambah = Tema.tombol("Tambah Rasa", Tema.BIRU);
        JButton btnHapus = Tema.tombol("Hapus Rasa Terpilih", Tema.MERAH);
        btnTambah.addActionListener(e -> tambahRasa());
        btnHapus.addActionListener(e -> hapusRasa());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.setOpaque(false);
        form.add(new JLabel("Nama rasa"));  form.add(txtRasa);
        form.add(new JLabel("Keterangan")); form.add(txtKet);
        form.add(btnTambah);                form.add(btnHapus);

        Tema.Kartu k = new Tema.Kartu();
        k.setLayout(new BorderLayout(0, 10));
        k.add(new JLabel("<html><b>Varian Rasa</b></html>"), BorderLayout.NORTH);
        k.add(new JScrollPane(tblRasa), BorderLayout.CENTER);
        k.add(form, BorderLayout.SOUTH);
        return k;
    }

    // =====================================================
    //  TAB 4: LOGO APLIKASI
    // =====================================================
    Tema.Kartu buatKartuLogo() {
        lblLogo.setOpaque(true);
        lblLogo.setBackground(Color.WHITE);
        lblLogo.setForeground(Tema.ABU);
        lblLogo.setBorder(BorderFactory.createLineBorder(Tema.GARIS));
        lblLogo.setPreferredSize(new Dimension(0, 210));

        JLabel petunjuk = new JLabel("<html>Logo tampil di halaman login dan jadi ikon aplikasi. "
                + "Pakai gambar landscape (lebar) supaya hasilnya paling bagus. "
                + "Perubahan terlihat di halaman login berikutnya (setelah logout).</html>");
        petunjuk.setForeground(Tema.ABU);

        JButton btnPilih = new JButton("Pilih Gambar...");
        btnPilih.setFocusPainted(false);
        btnPilih.addActionListener(e -> pilihLogo());
        JButton btnSimpan = Tema.tombol("Simpan Logo", Tema.KUNING);
        btnSimpan.addActionListener(e -> simpanLogo());
        JButton btnBawaan = new JButton("Kembalikan Bawaan");
        btnBawaan.setFocusPainted(false);
        btnBawaan.addActionListener(e -> kembalikanLogoBawaan());

        JPanel tombol = new JPanel(new GridLayout(1, 3, 8, 0));
        tombol.setOpaque(false);
        tombol.add(btnPilih);
        tombol.add(btnSimpan);
        tombol.add(btnBawaan);

        JPanel bawah = new JPanel(new BorderLayout(0, 10));
        bawah.setOpaque(false);
        bawah.add(petunjuk, BorderLayout.NORTH);
        bawah.add(tombol, BorderLayout.SOUTH);

        Tema.Kartu k = new Tema.Kartu();
        k.setLayout(new BorderLayout(0, 12));
        k.add(new JLabel("<html><b>Logo Aplikasi</b></html>"), BorderLayout.NORTH);
        JPanel tengah = new JPanel(new BorderLayout(0, 12));
        tengah.setOpaque(false);
        tengah.add(lblLogo, BorderLayout.NORTH);
        tengah.add(bawah, BorderLayout.CENTER);
        k.add(tengah, BorderLayout.CENTER);
        return k;
    }

    private void pilihLogo() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih logo aplikasi");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Gambar (JPG, PNG, GIF, WebP)", "jpg", "jpeg", "png", "gif", "webp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            BufferedImage image = ImageIO.read(chooser.getSelectedFile());
            if (image == null) throw new IOException("File bukan gambar yang didukung.");
            logoBaru = LogoToko.keBytes(image);
            tampilkanLogo(ImageIO.read(new ByteArrayInputStream(logoBaru)));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal membaca gambar: " + ex.getMessage());
        }
    }

    private void simpanLogo() {
        if (logoBaru == null) {
            JOptionPane.showMessageDialog(this, "Pilih gambar dulu dengan tombol \"Pilih Gambar...\".");
            return;
        }
        try {
            LogoToko.simpan(logoBaru);
            logoBaru = null;
            JOptionPane.showMessageDialog(this, "Logo tersimpan. Akan tampil di halaman login berikutnya.");
        } catch (SQLException ex) {
            Db.error(ex);
        }
    }

    private void kembalikanLogoBawaan() {
        int ok = JOptionPane.showConfirmDialog(this, "Kembalikan logo ke bawaan?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            LogoToko.hapus();
            logoBaru = null;
            tampilkanLogo(LogoToko.muat());
        } catch (SQLException ex) {
            Db.error(ex);
        }
    }

    /** Menampilkan pratinjau logo di dalam kotak, proporsi tetap. */
    private void tampilkanLogo(BufferedImage image) {
        if (image == null) {
            lblLogo.setIcon(null);
            lblLogo.setText("Logo tidak tersedia");
            return;
        }
        double s = Math.min(440.0 / image.getWidth(), 190.0 / image.getHeight());
        int w = Math.max(1, (int) Math.round(image.getWidth() * s));
        int h = Math.max(1, (int) Math.round(image.getHeight() * s));
        lblLogo.setText("");
        lblLogo.setIcon(new ImageIcon(LogoToko.skala(image, w, h)));
    }

    public void segarkan() {
        txtInfoNama.setText(Pengaturan.get("tokoNama", Pengaturan.get("namaToko", "Tahu Walik")));
        txtInfoAlamat.setText(Pengaturan.get("tokoAlamat", Pengaturan.get("alamat", "")));
        txtInfoTelp.setText(Pengaturan.get("tokoTelp", ""));
        txtToko.setText(Pengaturan.get("namaToko", "Tahu Walik"));
        txtAlamat.setText(Pengaturan.get("alamat", ""));
        txtFooter.setText(Pengaturan.get("footer", "Terima kasih!"));
        cmbKertas.setSelectedIndex(Pengaturan.kertasMm() == 80 ? 0 : 1);
        cmbUkuran.setSelectedIndex(Pengaturan.ukuran());
        cmbPrinter.removeAllItems();
        cmbPrinter.addItem("(tanya saat cetak)");
        for (String nama : Struk.daftarPrinter()) cmbPrinter.addItem(nama);
        cmbPrinter.setSelectedItem(Pengaturan.get("printer", ""));
        if (cmbPrinter.getSelectedIndex() < 0) cmbPrinter.setSelectedIndex(0);
        chkOtomatis.setSelected("1".equals(Pengaturan.get("otomatis", "0")));
        perbaruiPratinjau();
        muatRasa();
        muatMenu();
        muatKasir();
        logoBaru = null;
        tampilkanLogo(LogoToko.muat());
    }

    void muatRasa() {
        tblRasa.setModel(Db.kueri(
                "SELECT id_rasa, nama_rasa, COALESCE(keterangan,'') FROM varian_rasa ORDER BY id_rasa",
                new String[]{"No", "Rasa", "Keterangan"}));
        Tema.kolomNomorUrut(tblRasa, 0);
    }

    private JPanel buatTabKasir() {
        Tema.gayaTabel(tblKasir);
        tblKasir.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        Tema.Kartu kartuTabel = new Tema.Kartu();
        kartuTabel.setLayout(new BorderLayout(0, 8));
        JLabel petunjuk = new JLabel("Akun baru langsung aktif. Isi PIN, UID RFID, atau keduanya.");
        petunjuk.setForeground(Tema.ABU);
        kartuTabel.add(petunjuk, BorderLayout.NORTH);
        kartuTabel.add(new JScrollPane(tblKasir), BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 5));
        form.setOpaque(false);
        form.add(new JLabel("Nama kasir"));
        form.add(txtNamaKasir);
        form.add(new JLabel("Peran"));
        form.add(cmbRoleKasir);
        form.add(new JLabel("UID kartu RFID (opsional)"));
        form.add(txtUidKartu);
        form.add(new JLabel("PIN baru (opsional, minimal 4 angka)"));
        form.add(txtPinKasir);
        form.add(new JLabel("Ulangi PIN"));
        form.add(txtKonfirmasiPinKasir);

        JLabel keamanan = new JLabel("PIN disimpan dalam bentuk hash.");
        keamanan.setForeground(Tema.ABU);
        JButton btnTambah = Tema.tombol("Tambah Akun", Tema.BIRU);
        btnTambah.addActionListener(e -> tambahKasir());
        JButton btnBersihkan = new JButton("Kosongkan Form");
        btnBersihkan.addActionListener(e -> kosongkanFormKasir());

        JPanel bawah = new JPanel(new GridLayout(0, 1, 0, 7));
        bawah.setOpaque(false);
        bawah.add(keamanan);
        bawah.add(btnTambah);
        bawah.add(btnBersihkan);

        Tema.Kartu kartuForm = new Tema.Kartu();
        kartuForm.setLayout(new BorderLayout(0, 10));
        kartuForm.setPreferredSize(new Dimension(330, 0));
        kartuForm.add(new JLabel("<html><b>Akun Baru</b></html>"), BorderLayout.NORTH);
        kartuForm.add(form, BorderLayout.CENTER);
        kartuForm.add(bawah, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(14, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
        panel.add(kartuTabel, BorderLayout.CENTER);
        panel.add(kartuForm, BorderLayout.EAST);
        return panel;
    }

    private void muatKasir() {
        tblKasir.setModel(Db.kueri(
                "SELECT id_kasir, nama_kasir, role, status, "
              + "CASE WHEN pin_hash IS NOT NULL AND uid_kartu IS NOT NULL THEN 'PIN + RFID' "
              + "WHEN pin_hash IS NOT NULL THEN 'PIN' WHEN uid_kartu IS NOT NULL THEN 'RFID' "
              + "ELSE 'Belum ada metode login' END "
              + "FROM kasir ORDER BY id_kasir",
                new String[]{"No", "Nama", "Peran", "Status", "Login dengan"}));
        Tema.kolomNomorUrut(tblKasir, 0);
    }

    private void tambahKasir() {
        String nama = txtNamaKasir.getText().trim();
        String uid = txtUidKartu.getText().trim();
        char[] pin = txtPinKasir.getPassword();
        char[] konfirmasi = txtKonfirmasiPinKasir.getPassword();
        try {
            if (nama.isEmpty()) throw new IllegalArgumentException("Nama kasir wajib diisi.");
            if (nama.length() > 50) throw new IllegalArgumentException("Nama kasir maksimal 50 karakter.");
            if (uid.length() > 30) throw new IllegalArgumentException("UID RFID maksimal 30 karakter.");
            if (uid.isEmpty() && pin.length == 0) {
                throw new IllegalArgumentException("Isi PIN atau UID RFID agar akun bisa digunakan untuk login.");
            }
            if (pin.length > 0) {
                if (pin.length < 4 || !hanyaAngka(pin)) {
                    throw new IllegalArgumentException("PIN harus minimal 4 angka.");
                }
                if (!java.util.Arrays.equals(pin, konfirmasi)) {
                    throw new IllegalArgumentException("PIN dan konfirmasi tidak sama.");
                }
            }

            String hashPin = pin.length == 0 ? null : PinUtil.hash(pin);
            String role = cmbRoleKasir.getSelectedIndex() == 1 ? "OWNER" : "KARYAWAN";
            try (Connection c = Koneksi.get()) {
                if (namaSudahDipakai(c, nama)) {
                    throw new IllegalArgumentException("Nama kasir tersebut sudah digunakan.");
                }
                if (!uid.isEmpty() && uidSudahDipakai(c, uid)) {
                    throw new IllegalArgumentException("UID kartu tersebut sudah terdaftar.");
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO kasir (nama_kasir, uid_kartu, status, role, pin_hash) VALUES (?,?, 'aktif', ?,?)")) {
                    ps.setString(1, nama);
                    if (uid.isEmpty()) ps.setNull(2, Types.VARCHAR); else ps.setString(2, uid);
                    ps.setString(3, role);
                    if (hashPin == null) ps.setNull(4, Types.VARCHAR); else ps.setString(4, hashPin);
                    ps.executeUpdate();
                }
            }
            kosongkanFormKasir();
            muatKasir();
            JOptionPane.showMessageDialog(this, "Akun " + nama + " berhasil ditambahkan.");
        } catch (IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Periksa Data Akun", JOptionPane.WARNING_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal menambahkan akun: " + e.getMessage(),
                    "Database", JOptionPane.ERROR_MESSAGE);
        } finally {
            java.util.Arrays.fill(pin, '\0');
            java.util.Arrays.fill(konfirmasi, '\0');
        }
    }

    private boolean namaSudahDipakai(Connection c, String nama) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM kasir WHERE LOWER(TRIM(nama_kasir))=LOWER(TRIM(?))")) {
            ps.setString(1, nama);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }

    private boolean uidSudahDipakai(Connection c, String uid) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM kasir WHERE LOWER(TRIM(uid_kartu))=LOWER(TRIM(?))")) {
            ps.setString(1, uid);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }

    private boolean hanyaAngka(char[] teks) {
        for (char c : teks) if (!Character.isDigit(c)) return false;
        return true;
    }

    private void kosongkanFormKasir() {
        txtNamaKasir.setText("");
        txtUidKartu.setText("");
        txtPinKasir.setText("");
        txtKonfirmasiPinKasir.setText("");
        cmbRoleKasir.setSelectedIndex(0);
    }

    void tambahRasa() {
        String nama = txtRasa.getText().trim();
        if (nama.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nama rasa belum diisi");
            return;
        }
        try (Connection c = Koneksi.get()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO varian_rasa (nama_rasa, keterangan) VALUES (?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nama);
                    String ket = txtKet.getText().trim();
                    ps.setString(2, ket.isEmpty() ? null : ket);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getInt(1); }
                }
                // rasa baru otomatis berlaku untuk semua menu
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO menu_varian (id_menu, id_rasa) SELECT id_menu, ? FROM menu")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
            txtRasa.setText("");
            txtKet.setText("");
            muatRasa();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Gagal menambah rasa: " + e.getMessage());
        }
    }

    void hapusRasa() {
        int r = tblRasa.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Pilih rasa di tabel dulu");
            return;
        }
        int id = Integer.parseInt(tblRasa.getValueAt(r, 0).toString());
        int ok = JOptionPane.showConfirmDialog(this, "Hapus rasa \"" + tblRasa.getValueAt(r, 1) + "\"?",
                "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        try (Connection c = Koneksi.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM menu_varian WHERE id_rasa=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM varian_rasa WHERE id_rasa=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
            muatRasa();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Rasa ini sudah pernah dipakai di transaksi, jadi tidak bisa dihapus.");
        }
    }
}
