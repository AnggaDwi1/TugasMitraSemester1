package com.mycompany.mavenproject1;

import com.luciad.imageio.webp.WebPWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Mengubah gambar menu ke WebP terkompresi dengan ukuran yang sesuai untuk kartu menu. */
final class GambarMenu {
    private static final int BATAS_SISI = 1200;
    private static final float KUALITAS = 0.84f;
    private static final Path ROOT_ASSET = Paths.get("assets", "menu");

    private static final class GambarLama {
        final int id;
        final byte[] data;
        GambarLama(int id, byte[] data) { this.id = id; this.data = data; }
    }

    private GambarMenu() { }

    static String simpanAsset(byte[] data) throws IOException {
        if (data == null || data.length == 0) return null;
        Path folder = rootAssetAbsolut();
        Files.createDirectories(folder);
        String nama = UUID.randomUUID().toString().replace("-", "") + ".webp";
        Files.write(folder.resolve(nama), data);
        return ROOT_ASSET.resolve(nama).toString().replace('\\', '/');
    }

    static byte[] bacaAsset(String pathRelatif) throws IOException {
        if (pathRelatif == null || pathRelatif.trim().isEmpty()) return null;
        Path root = rootAssetAbsolut();
        Path file = Paths.get(System.getProperty("user.dir"), pathRelatif).toAbsolutePath().normalize();
        if (!file.startsWith(root)) throw new IOException("Lokasi gambar menu tidak valid.");
        return Files.exists(file) ? Files.readAllBytes(file) : null;
    }

    static void hapusAsset(String pathRelatif) {
        if (pathRelatif == null || pathRelatif.trim().isEmpty()) return;
        try {
            Path root = rootAssetAbsolut();
            Path file = Paths.get(System.getProperty("user.dir"), pathRelatif).toAbsolutePath().normalize();
            if (file.startsWith(root)) Files.deleteIfExists(file);
        } catch (IOException ignored) { }
    }

    private static Path rootAssetAbsolut() {
        return Paths.get(System.getProperty("user.dir")).resolve(ROOT_ASSET).toAbsolutePath().normalize();
    }

    /** Salin gambar lama dari MEDIUMBLOB sebelum mengganti kolomnya menjadi alamat file. */
    static void migrasikanDatabase() throws SQLException, IOException {
        try (Connection c = Koneksi.get()) {
            String tipe = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT DATA_TYPE FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='menu' AND COLUMN_NAME='gambar'");
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) tipe = rs.getString(1);
            }
            if (tipe == null) {
                try (Statement s = c.createStatement()) {
                    s.executeUpdate("ALTER TABLE menu ADD COLUMN gambar VARCHAR(500) NULL");
                }
                return;
            }
            if (!tipe.toLowerCase(java.util.Locale.ROOT).contains("blob")) return;

            boolean adaKolomSementara;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='menu' AND COLUMN_NAME='gambar_path'");
                 ResultSet rs = ps.executeQuery()) {
                adaKolomSementara = rs.next() && rs.getInt(1) > 0;
            }
            if (!adaKolomSementara) {
                try (Statement s = c.createStatement()) {
                    s.executeUpdate("ALTER TABLE menu ADD COLUMN gambar_path VARCHAR(500) NULL");
                }
            }

            List<GambarLama> gambarLama = new ArrayList<>();
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(
                    "SELECT id_menu, gambar FROM menu WHERE gambar IS NOT NULL")) {
                while (rs.next()) gambarLama.add(new GambarLama(rs.getInt(1), rs.getBytes(2)));
            }
            Path folder = rootAssetAbsolut();
            Files.createDirectories(folder);
            try (PreparedStatement ps = c.prepareStatement("UPDATE menu SET gambar_path=? WHERE id_menu=?")) {
                for (GambarLama gambar : gambarLama) {
                    if (gambar.data == null || gambar.data.length == 0) continue;
                    String relatif = ROOT_ASSET.resolve("menu_" + gambar.id + ".webp").toString().replace('\\', '/');
                    Files.write(folder.resolve("menu_" + gambar.id + ".webp"), gambar.data);
                    ps.setString(1, relatif);
                    ps.setInt(2, gambar.id);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (Statement s = c.createStatement()) {
                s.executeUpdate("ALTER TABLE menu DROP COLUMN gambar, CHANGE COLUMN gambar_path gambar VARCHAR(500) NULL");
            }
        }
    }

    static byte[] keWebp(BufferedImage sumber) throws IOException {
        if (sumber == null) throw new IOException("Gambar tidak dapat dibaca.");

        double skala = Math.min(1.0, (double) BATAS_SISI / Math.max(sumber.getWidth(), sumber.getHeight()));
        int lebar = Math.max(1, (int) Math.round(sumber.getWidth() * skala));
        int tinggi = Math.max(1, (int) Math.round(sumber.getHeight() * skala));
        int tipe = sumber.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
        BufferedImage hasil = new BufferedImage(lebar, tinggi, tipe);
        Graphics2D g = hasil.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(sumber, 0, 0, lebar, tinggi, null);
        g.dispose();

        Iterator<ImageWriter> writers = ImageIO.getImageWritersByMIMEType("image/webp");
        if (!writers.hasNext()) throw new IOException("Konverter WebP belum tersedia. Muat ulang dependensi Maven.");
        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            writer.setOutput(output);
            WebPWriteParam param = new WebPWriteParam(writer.getLocale());
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionType(param.getCompressionTypes()[WebPWriteParam.LOSSY_COMPRESSION]);
            param.setCompressionQuality(KUALITAS);
            writer.write(null, new IIOImage(hasil, null, null), param);
            output.flush();
            return bytes.toByteArray();
        } finally {
            writer.dispose();
        }
    }
}
