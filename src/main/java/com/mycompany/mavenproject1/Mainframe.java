package com.mycompany.mavenproject1;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class Mainframe extends JFrame {

    CardLayout kartu = new CardLayout();
    JPanel isi = new JPanel(kartu);

    DashboardPanel dashboard = new DashboardPanel();
    TransaksiPanel transaksi = new TransaksiPanel();
    SettingPanel setting = new SettingPanel();
    SettingPanel kelolaMenu = new SettingPanel(true);
    LaporanPanel laporan = new LaporanPanel();

    List<Tema.NavTombol> navTombol = new ArrayList<>();

    StringBuilder rfidBuffer = new StringBuilder();
    long lastKeyTime = 0;
    KeyEventDispatcher rfidDispatcher;

    public Mainframe() {
        setTitle("CHIKAS - Kasir");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1200, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        isi.add(dashboard, "dashboard");
        isi.add(transaksi, "transaksi");
        isi.add(kelolaMenu, "kelola-menu");
        isi.add(setting, "setting");
        isi.add(laporan, "laporan");

        add(buatSidebar(), BorderLayout.WEST);
        add(isi, BorderLayout.CENTER);

        pasangListenerRFID();

        buka("OWNER".equalsIgnoreCase(Sesi.roleKasir) ? "dashboard" : "transaksi", 0);
    }
    
void pasangListenerRFID() {
        rfidDispatcher = new KeyEventDispatcher() {
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                // Menggunakan KEY_PRESSED agar tombol Enter selalu terdeteksi dengan pasti
                if (e.getID() == KeyEvent.KEY_PRESSED) {
                    long waktuSekarang = System.currentTimeMillis();
                    
                    // Batas waktu diperbesar jadi 500ms agar alat yang agak lambat tetap terbaca
                    if (waktuSekarang - lastKeyTime > 500) { 
                        rfidBuffer.setLength(0);
                    }
                    lastKeyTime = waktuSekarang;

                    // Deteksi tombol Enter (kode tombol 10 atau VK_ENTER)
                    if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        if (rfidBuffer.length() >= 5) {
                            String uid = rfidBuffer.toString();
                            rfidBuffer.setLength(0); // Kosongkan memori ketikan
                            prosesTapKartu(uid); // Jalankan fungsi logout
                            return true; // Cegah tombol Enter menekan menu lain
                        }
                        rfidBuffer.setLength(0);
                    } else {
                        // Kumpulkan angka yang diketik alat
                        char c = e.getKeyChar();
                        if (Character.isDigit(c)) {
                            rfidBuffer.append(c);
                        }
                    }
                }
                return false;
            }
        };
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(rfidDispatcher);
    }

    void prosesTapKartu(String uid) {
        // Mencegah double tap dalam waktu kurang dari 2 detik (2000 milidetik)
        if (System.currentTimeMillis() - Sesi.waktuTerakhirTap < 2000) {
            return;
        }

        String sql = "SELECT id_kasir FROM kasir WHERE uid_kartu = ? AND status = 'aktif'";
        try (Connection c = Koneksi.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, uid);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Sesi.waktuTerakhirTap = System.currentTimeMillis(); 
                    
                    // Memberikan jeda sangat kecil (100ms) agar ketikan alat benar-benar selesai
                    // sebelum pindah kembali ke layar Login.
                    SwingUtilities.invokeLater(() -> {
                        try { Thread.sleep(100); } catch (Exception ex) {}
                        logoutOtomatis();
                    });
                }
            }
        } catch (Exception e) {
            Db.error(e);
        }
    }

void logoutOtomatis() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(rfidDispatcher);
        
        // --- MENCATAT JAM KELUAR (LOGOUT) ---
        if (Sesi.idLog > 0) {
            String sqlLog = "UPDATE log_kasir SET waktu_logout = CURRENT_TIMESTAMP WHERE id_log = ?";
            try (Connection c = Koneksi.get(); PreparedStatement ps = c.prepareStatement(sqlLog)) {
                ps.setInt(1, Sesi.idLog);
                ps.executeUpdate();
            } catch (Exception e) {
                Db.error(e);
            }
        }
        // ------------------------------------
        
        Sesi.idKasir = 0;
        Sesi.namaKasir = "";
        Sesi.roleKasir = "KARYAWAN";
        Sesi.idLog = 0;
        
        // KUNCI PENTING: Reset timer tepat saat logout selesai diproses
        Sesi.waktuTerakhirTap = System.currentTimeMillis();
        
        new LoginFrame().setVisible(true);
        this.dispose();
    }

    String inisial(String nama) {
        String[] p = nama.trim().split("\\s+");
        if (p.length == 0 || p[0].isEmpty()) return "?";
        String s = p[0].substring(0, 1);
        if (p.length > 1 && !p[1].isEmpty()) s += p[1].substring(0, 1);
        return s.toUpperCase();
    }

    /** Label kecil huruf kapital di atas kelompok menu, misalnya "MENU UTAMA". */
    JLabel labelBagian(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(Tema.renggang(new Font("SansSerif", Font.BOLD, 10), 0.16f));
        l.setForeground(Tema.ABU);
        l.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        return l;
    }

    /** Logo untuk sidebar: sudut membulat, proporsi tetap, muat dalam kotak lebarMaks x tinggiMaks. Null kalau logo gagal dimuat. */
    JComponent buatLogoSidebar(int lebarMaks, int tinggiMaks) {
        java.awt.image.BufferedImage asli = LogoToko.muat();
        if (asli == null) return null;

        double skala = Math.min((double) lebarMaks / asli.getWidth(), (double) tinggiMaks / asli.getHeight());
        int lebar = Math.max(1, (int) Math.round(asli.getWidth() * skala));
        int tinggi = Math.max(1, (int) Math.round(asli.getHeight() * skala));
        java.awt.image.BufferedImage gambar = LogoToko.skala(asli, lebar * 2, tinggi * 2);

        JComponent c = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                // gambar di tengah kotak, proporsi asli dijaga
                double s = Math.min((double) getWidth() / gambar.getWidth(), (double) getHeight() / gambar.getHeight());
                int w = Math.max(1, (int) Math.round(gambar.getWidth() * s));
                int h = Math.max(1, (int) Math.round(gambar.getHeight() * s));
                int x = (getWidth() - w) / 2, y = (getHeight() - h) / 2;
                g2.setClip(new java.awt.geom.RoundRectangle2D.Float(x, y, w, h, 18, 18));
                g2.drawImage(gambar, x, y, w, h, null);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(lebar, tinggi));
        return c;
    }

    JPanel buatSidebar() {
        // ----- merek: logo aplikasi (bisa diganti di Setting > Logo Aplikasi) -----
        JPanel merek = new JPanel(new BorderLayout());
        merek.setOpaque(false);
        merek.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        JComponent logo = buatLogoSidebar(216, 100);
        if (logo != null) {
            merek.add(logo, BorderLayout.CENTER);
        } else {
            JLabel cadangan = new JLabel("CHIKAS");
            cadangan.setFont(Tema.renggang(new Font("SansSerif", Font.BOLD, 22), 0.15f));
            cadangan.setForeground(Tema.COKELAT);
            merek.add(cadangan, BorderLayout.CENTER);
        }

        // ----- menu navigasi -----
        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 6));
        nav.setOpaque(false);
        String[] nama = {"Dashboard", "Kelola Menu", "Transaksi", "Laporan", "Setting"};
        String[] kunci = {"dashboard", "kelola-menu", "transaksi", "laporan", "setting"};
        String[] ikon = {"dashboard", "menu", "transaksi", "laporan", "setting"};
        for (int i = 0; i < nama.length; i++) {
            if (!"OWNER".equalsIgnoreCase(Sesi.roleKasir) && !"transaksi".equals(kunci[i])) continue;
            final int idx = i;
            Tema.NavTombol b = new Tema.NavTombol(nama[i], ikon[i]);
            b.addActionListener(e -> buka(kunci[idx], navTombol.indexOf(b)));
            navTombol.add(b);
            nav.add(b);
        }
        JPanel navList = new JPanel(new BorderLayout());
        navList.setOpaque(false);
        navList.add(nav, BorderLayout.NORTH);

        JPanel navWrap = new JPanel(new BorderLayout(0, 10));
        navWrap.setOpaque(false);
        navWrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS),
                BorderFactory.createEmptyBorder(18, 0, 0, 0)));
        navWrap.add(labelBagian("MENU UTAMA"), BorderLayout.NORTH);
        navWrap.add(navList, BorderLayout.CENTER);

        JPanel atas = new JPanel(new BorderLayout(0, 18));
        atas.setOpaque(false);
        atas.add(merek, BorderLayout.NORTH);
        atas.add(navWrap, BorderLayout.CENTER);

        // ----- profil kasir -----
        boolean owner = "OWNER".equalsIgnoreCase(Sesi.roleKasir);
        JLabel lblNama = new JLabel(Sesi.namaKasir);
        lblNama.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblNama.setForeground(Tema.COKELAT);
        lblNama.setAlignmentX(Component.LEFT_ALIGNMENT);

        Tema.Chip peran = owner
                ? new Tema.Chip("Owner", Tema.KUNING, Tema.COKELAT)
                : new Tema.Chip("Karyawan", new Color(0xDDF3EA), Tema.HIJAU);
        JPanel peranWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        peranWrap.setOpaque(false);
        peranWrap.add(peran);
        peranWrap.setAlignmentX(Component.LEFT_ALIGNMENT);
        peranWrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, peranWrap.getPreferredSize().height));

        JPanel teksProfil = new JPanel();
        teksProfil.setLayout(new BoxLayout(teksProfil, BoxLayout.Y_AXIS));
        teksProfil.setOpaque(false);
        teksProfil.add(Box.createVerticalGlue());
        teksProfil.add(lblNama);
        teksProfil.add(Box.createVerticalStrut(4));
        teksProfil.add(peranWrap);
        teksProfil.add(Box.createVerticalGlue());

        Tema.Kartu profil = new Tema.Kartu().warna(Tema.CREAM);
        profil.setLayout(new BorderLayout(12, 0));
        profil.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        profil.add(Tema.avatarCincin(inisial(Sesi.namaKasir), 44, Tema.KUNING, Tema.COKELAT), BorderLayout.WEST);
        profil.add(teksProfil, BorderLayout.CENTER);

        // ----- logout -----
        Tema.TombolKeluar btnLogout = new Tema.TombolKeluar("Logout");
        btnLogout.addActionListener(e -> logoutManual());

        JPanel bawah = new JPanel(new BorderLayout(0, 8));
        bawah.setOpaque(false);
        bawah.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.GARIS),
                BorderFactory.createEmptyBorder(14, 0, 0, 0)));
        bawah.add(profil, BorderLayout.NORTH);
        bawah.add(btnLogout, BorderLayout.SOUTH);

        // ----- bingkai sidebar: putih ke cream tipis -----
        JPanel wrap = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, Color.WHITE, 0, getHeight(), new Color(0xFFF9EC)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        wrap.setPreferredSize(new Dimension(248, 0));
        wrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Tema.GARIS),
                BorderFactory.createEmptyBorder(22, 14, 18, 14)));
        wrap.add(atas, BorderLayout.NORTH);
        wrap.add(bawah, BorderLayout.SOUTH);
        return wrap;
    }

    void logoutManual() {
        int konfirmasi = JOptionPane.showConfirmDialog(this, "Yakin ingin logout?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (konfirmasi == JOptionPane.YES_OPTION) {
            Sesi.waktuTerakhirTap = System.currentTimeMillis();
            logoutOtomatis();
        }
    }

    void buka(String nama, int aktif) {
        if (!"OWNER".equalsIgnoreCase(Sesi.roleKasir) && !"transaksi".equals(nama)) return;
        switch (nama) {
            case "dashboard": dashboard.segarkan(); break;
            case "kelola-menu": kelolaMenu.segarkan(); break;
            case "transaksi": transaksi.segarkan(); break;
            case "setting": setting.segarkan(); break;
            case "laporan": laporan.segarkan(); break;
        }
        kartu.show(isi, nama);
        for (int i = 0; i < navTombol.size(); i++) {
            navTombol.get(i).setAktif(i == aktif);
        }
    }
}
