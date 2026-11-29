-- Menyimpan satu atau beberapa rasa untuk setiap detail transaksi.
CREATE TABLE IF NOT EXISTS transaksi_detail_varian (
    id_detail INT NOT NULL,
    id_rasa INT NOT NULL,
    PRIMARY KEY (id_detail, id_rasa),
    KEY idx_detail_varian_rasa (id_rasa),
    CONSTRAINT fk_detail_varian_detail
        FOREIGN KEY (id_detail) REFERENCES transaksi_detail (id_detail) ON DELETE CASCADE,
    CONSTRAINT fk_detail_varian_rasa
        FOREIGN KEY (id_rasa) REFERENCES varian_rasa (id_rasa)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
