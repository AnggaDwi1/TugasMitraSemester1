-- Pembaruan struktur database untuk kode aplikasi terbaru.
-- Jalankan setelah mengimpor dump database dasar dan memilih database aplikasi.
-- Skrip ini aman untuk kolom yang sudah ada: kolom tersebut dilewati.

-- Stok porsi lama. Nilai yang sudah ada tidak diubah.
SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'menu' AND column_name = 'stok') = 0,
    'ALTER TABLE menu ADD COLUMN stok INT NOT NULL DEFAULT 0 AFTER status',
    'SELECT ''Kolom menu.stok sudah ada; dilewati'''
);
PREPARE update_stmt FROM @ddl;
EXECUTE update_stmt;
DEALLOCATE PREPARE update_stmt;

-- Jenis persediaan untuk tiap menu.
SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'menu' AND column_name = 'jenis_stok') = 0,
    'ALTER TABLE menu ADD COLUMN jenis_stok ENUM(''PORSI'', ''TAHU_WALIK'') NOT NULL DEFAULT ''PORSI'' AFTER stok',
    'SELECT ''Kolom menu.jenis_stok sudah ada; dilewati'''
);
PREPARE update_stmt FROM @ddl;
EXECUTE update_stmt;
DEALLOCATE PREPARE update_stmt;

-- Banyaknya biji tahu walik dalam satu porsi/paket menu.
SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'menu' AND column_name = 'isi_per_porsi') = 0,
    'ALTER TABLE menu ADD COLUMN isi_per_porsi INT NOT NULL DEFAULT 1 AFTER jenis_stok',
    'SELECT ''Kolom menu.isi_per_porsi sudah ada; dilewati'''
);
PREPARE update_stmt FROM @ddl;
EXECUTE update_stmt;
DEALLOCATE PREPARE update_stmt;

-- Jumlah biji yang terpakai pada tiap baris transaksi, sebagai catatan tetap
-- meskipun jumlah biji per porsi menu berubah di kemudian hari.
SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'transaksi_detail' AND column_name = 'jumlah_biji') = 0,
    'ALTER TABLE transaksi_detail ADD COLUMN jumlah_biji INT NOT NULL DEFAULT 0 AFTER jumlah',
    'SELECT ''Kolom transaksi_detail.jumlah_biji sudah ada; dilewati'''
);
PREPARE update_stmt FROM @ddl;
EXECUTE update_stmt;
DEALLOCATE PREPARE update_stmt;

-- Penanda menu yang sudah dihapus dari daftar aplikasi.
SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'menu' AND column_name = 'dihapus') = 0,
    'ALTER TABLE menu ADD COLUMN dihapus TINYINT(1) NOT NULL DEFAULT 0',
    'SELECT ''Kolom menu.dihapus sudah ada; dilewati'''
);
PREPARE update_stmt FROM @ddl;
EXECUTE update_stmt;
DEALLOCATE PREPARE update_stmt;

-- Stok tahu walik adalah persediaan bersama dalam satuan biji.
CREATE TABLE IF NOT EXISTS stok_tahu_walik (
    id TINYINT NOT NULL PRIMARY KEY,
    jumlah_biji INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_stok_tahu_walik_nonneg CHECK (jumlah_biji >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT IGNORE INTO stok_tahu_walik (id, jumlah_biji) VALUES (1, 0);

-- Tambahkan metode Midtrans tanpa menghapus metode pembayaran lama.
ALTER TABLE pembayaran
    MODIFY COLUMN metode ENUM('cash', 'qris', 'transfer', 'ewallet', 'midtrans') DEFAULT 'cash';

CREATE TABLE IF NOT EXISTS midtrans_payment (
    id_midtrans_payment INT NOT NULL AUTO_INCREMENT,
    id_transaksi INT NOT NULL,
    order_id VARCHAR(64) NOT NULL,
    snap_token VARCHAR(255) DEFAULT NULL,
    redirect_url TEXT DEFAULT NULL,
    transaction_status VARCHAR(32) NOT NULL DEFAULT 'pending',
    payment_type VARCHAR(32) DEFAULT NULL,
    fraud_status VARCHAR(32) DEFAULT NULL,
    waktu_dibuat DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    waktu_diperbarui DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_midtrans_payment),
    UNIQUE KEY uq_midtrans_order_id (order_id),
    UNIQUE KEY uq_midtrans_id_transaksi (id_transaksi),
    CONSTRAINT fk_midtrans_transaksi FOREIGN KEY (id_transaksi)
        REFERENCES transaksi (id_transaksi) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
